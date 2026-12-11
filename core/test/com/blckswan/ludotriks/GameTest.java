package com.blckswan.ludotriks;
public final class GameTest {
    static int checks;
    static void check(boolean v,String msg){if(!v)throw new AssertionError(msg);checks++;}
    static Game.Action a(Game.Kind k,int i,Game.Pos p){return new Game.Action(k,i,p);}
    static void end(Game g){g.apply(a(Game.Kind.END,-1,null));}
    public static void main(String[] args){
        for(Game.Pos p:Game.HOME)check(Game.open(p),"home open");
        for(Game.Pos p:Game.EXIT)check(Game.open(p),"exit open");
        for(Game.Pos p:Game.SEAL)check(Game.open(p),"seal open");
        for(Game.Pos[] p:Game.GATES){check(Game.open(p[0])&&Game.open(p[1]),"gate open");check(Game.gate(p[0]).equals(p[1])&&Game.gate(p[1]).equals(p[0]),"bidirectional");}
        for(int t=0;t<2;t++)check(Game.distance(Game.HOME[t],0,t)<100,"complete route");
        Game g=new Game(42);int original=g.ap;g.apply(a(Game.Kind.LOAD,-1,null));check(g.ap==original+2&&g.sides[0].heat==2,"loaded dice");
        check(!g.legal().contains(a(Game.Kind.LOAD,-1,null)),"cannot load twice");
        end(g);end(g);g.apply(a(Game.Kind.LOAD,-1,null));end(g);end(g);check(g.audit&&g.ap<=2&&!g.legal().contains(a(Game.Kind.LOAD,-1,null)),"audit");
        try{g.apply(a(Game.Kind.STEP,0,Game.p(2,3,3)));throw new AssertionError("illegal move accepted");}catch(IllegalArgumentException expected){checks++;}
        g=new Game(2);g.ap=6;g.sides[0].r[0].pos=Game.GATES[0][0];g.apply(a(Game.Kind.PORTAL,0,Game.GATES[0][1]));check(g.sides[0].r[0].pos.equals(Game.GATES[0][1])&&g.ap==5,"portal");
        g=new Game(3);g.ap=6;g.sides[0].r[0].pos=Game.p(0,1,2);g.apply(a(Game.Kind.BLINK,0,Game.p(0,3,2)));check(g.sides[0].r[0].pos.equals(Game.p(0,3,2))&&g.sides[0].heat==1&&g.sides[0].mana==1,"blink through wall");
        g=new Game(4);g.ap=6;g.sides[0].r[0].seals=3;g.apply(a(Game.Kind.FORGE,0,null));check(g.sides[0].r[0].seals==7&&g.sides[0].heat==2,"forgery");
        g=new Game(5);g.ap=6;g.sides[0].r[0].pos=Game.p(0,2,3);g.sides[1].r[0].pos=Game.p(0,3,3);g.sides[1].r[0].seals=3;g.apply(a(Game.Kind.STEP,0,Game.p(0,3,3)));check(g.ap==0&&g.sides[1].r[0].pos==null&&g.sides[1].r[0].seals==0&&g.sides[0].r[0].seals==1,"capture and seal");
        g=new Game(6);g.ap=6;g.sides[0].r[1].escaped=true;g.sides[0].r[0].seals=7;g.sides[0].r[0].pos=Game.p(2,2,1);g.apply(a(Game.Kind.STEP,0,Game.EXIT[0]));check(g.winner==0&&g.legal().isEmpty(),"second escape wins");
        g=new Game(42);g.ap=4;
        java.util.Map<Game.Pos,java.util.List<Game.Action>> routes=Routes.reachable(g,0);
        check(routes.containsKey(Game.p(0,3,3)),"four-step route to first seal");
        check(routes.get(Game.p(0,3,3)).size()==4,"exact AP cost");
        check(!routes.containsKey(Game.p(0,2,2)),"wall cannot be targeted");
        for(Game.Action move:routes.get(Game.p(0,3,3)))g.apply(move);
        check(g.ap==0&&g.sides[0].r[0].seals==1,"tap-to-walk collects seal and spends AP");
        g=new Game(42);g.ap=6;g.sides[0].r[0].pos=Game.p(0,1,1);g.sides[1].r[0].pos=Game.p(0,2,1);
        g.sides[0].r[1].pos=Game.p(0,1,2);
        routes=Routes.reachable(g,0);
        check(routes.containsKey(Game.p(0,2,1)),"capture destination");
        check(!routes.containsKey(Game.p(0,3,1)),"no path through capture");
        check(!routes.containsKey(Game.p(0,1,2)),"no path through friendly runner");
        g=new Game(42);g.ap=6;g.sides[0].r[0].pos=Game.p(2,2,1);g.sides[0].r[0].seals=7;
        g.sides[0].r[1].pos=Game.p(2,3,1);
        routes=Routes.reachable(g,0);
        check(routes.containsKey(Game.EXIT[0]),"escape destination");
        check(!routes.containsKey(Game.p(2,1,2)),"no walking beyond escape");
        g=new Game(42);g.sides[0].r[0].escaped=true;g.sides[0].r[0].pos=null;
        check(Routes.nextUnit(g)==1,"select next runner after escape");
        check(Routes.reachable(g,1).containsKey(Game.HOME[0]),"reserve deploy");
        int routeChecks=0;
        for(int seed=0;seed<8;seed++){g=new Game(seed);for(int i=0;i<500&&g.winner<0;i++){
            for(int u=0;u<3;u++)for(java.util.List<Game.Action> route:Routes.reachable(g,u).values()){
                check(route.size()<=g.ap&&!route.isEmpty(),"route budget");check(g.legal().contains(route.get(0)),"route begins legally");routeChecks++;
            }
            g.apply(g.bot());
        }}
        System.out.println("Checked "+routeChecks+" reachable destinations across simulated positions");
        for(int lesson=0;lesson<Tutorial.COUNT;lesson++){
            g=Tutorial.setup(lesson);
            check(!Tutorial.done(lesson,g),"lesson not already complete "+lesson);
            if(lesson==0||lesson==1||lesson==6||lesson==8){
                java.util.List<Game.Action> route=Routes.reachable(g,0).get(Tutorial.target(lesson));
                check(route!=null&&Tutorial.allowRoute(lesson,Tutorial.target(lesson)),"lesson route "+lesson);
                for(Game.Action move:route){check(Tutorial.allow(lesson,move)&&g.legal().contains(move),"legal guided route");g.apply(move);}
            }else{
                Game.Action move=null;for(Game.Action candidate:g.legal())if(Tutorial.allow(lesson,candidate)){move=candidate;break;}
                check(move!=null,"lesson has legal action "+lesson);g.apply(move);
                if(lesson==5)Tutorial.finishAuditTurn(g);
            }
            check(Tutorial.done(lesson,g),"lesson completed "+lesson);
            System.out.println("Tutorial PASS "+(lesson+1)+": "+Tutorial.TITLE[lesson]);
        }
        int wins=0;for(int seed=0;seed<8;seed++){g=new Game(seed);for(int i=0;i<2000&&g.winner<0;i++){Game.Action move=g.bot();check(move!=null&&g.legal().contains(move),"AI legal");g.apply(move);check(g.ap>=0&&g.sides[0].mana>=0&&g.sides[1].mana>=0,"resource invariant");}if(g.winner>=0)wins++;}
        System.out.println("PASS: "+checks+" assertions; AI completed "+wins+"/8 games (balance diagnostic)");
    }
}
