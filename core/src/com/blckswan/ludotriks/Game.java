package com.blckswan.ludotriks;
import java.util.*;
public final class Game {
    public static final String[][] MAP={
        {"#######","#.....#","#.#.#.#","#.....#","#.###.#","#.....#","#######"},
        {"#######","#.....#","#.##..#","#.....#","#..##.#","#.....#","#######"},
        {"#######","#.....#","#.#.#.#","#.....#","#.#.#.#","#.....#","#######"}};
    public static final String[] LEVEL={"DUNGEON","ARCANA","PARADOX"}, TEAM={"CRIMSON","AZURE"};
    public static final class Pos {
        public final int z,x,y;
        public Pos(int z,int x,int y){this.z=z;this.x=x;this.y=y;}
        @Override public boolean equals(Object o){if(!(o instanceof Pos))return false;Pos q=(Pos)o;return z==q.z&&x==q.x&&y==q.y;}
        @Override public int hashCode(){return z*49+y*7+x;}
        @Override public String toString(){return (z+1)+":"+(char)('A'+x)+y;}
    }
    public static Pos p(int z,int x,int y){return new Pos(z,x,y);}
    public static final Pos[] HOME={p(0,1,1),p(0,5,5)},EXIT={p(2,1,1),p(2,5,5)},SEAL={p(0,3,3),p(1,3,3),p(2,3,3)};
    public static final Pos[][] GATES={{p(0,5,1),p(1,1,5)},{p(1,5,1),p(2,1,5)},{p(2,5,1),p(0,1,5)}};
    public static final int[][] DIR={{1,0},{0,1},{-1,0},{0,-1}};
    public static boolean open(Pos p){return p!=null&&p.z>=0&&p.z<3&&p.x>=0&&p.x<7&&p.y>=0&&p.y<7&&MAP[p.z][p.y].charAt(p.x)=='.';}
    public static Pos gate(Pos p){for(Pos[] pair:GATES){if(pair[0].equals(p))return pair[1];if(pair[1].equals(p))return pair[0];}return null;}
    public static final class Runner {public Pos pos;public int seals;public boolean escaped;}
    public static final class Side {public int mana=2,heat;public final Runner[] r={new Runner(),new Runner(),new Runner()};public int escaped(){int n=0;for(Runner u:r)if(u.escaped)n++;return n;}}
    public enum Kind {STEP,PORTAL,BLINK,DEPLOY,FORGE,LOAD,END}
    public static final class Action {
        public final Kind kind;public final int unit;public final Pos to;
        public Action(Kind k,int u,Pos p){kind=k;unit=u;to=p;}
        @Override public boolean equals(Object o){if(!(o instanceof Action))return false;Action a=(Action)o;return kind==a.kind&&unit==a.unit&&Objects.equals(to,a.to);}
        @Override public int hashCode(){return Objects.hash(kind,unit,to);}
        @Override public String toString(){return kind+(unit>=0?" #"+(unit+1):"")+(to!=null?" > "+to:"");}
    }
    public static final class Occupant {public final int team,unit;Occupant(int t,int u){team=t;unit=u;}}
    public final Side[] sides={new Side(),new Side()};
    private final Random rng;
    public final Deque<String> log=new ArrayDeque<>();
    public int turn,round=1,ap,roll,active=-1,winner=-1;
    public boolean loaded,audit;
    public Game(long seed){rng=new Random(seed);for(int i=0;i<2;i++)sides[i].r[0].pos=HOME[i];begin();}
    void note(String s){log.addFirst(s);while(log.size()>20)log.removeLast();}
    void begin(){Side s=sides[turn];roll=rng.nextInt(6)+1;audit=s.heat>=3;if(audit)s.heat=0;ap=audit?Math.min(2,roll):roll;s.mana=Math.min(4,s.mana+1);active=-1;loaded=false;note(TEAM[turn]+" rolled "+roll+(audit?" / AUDIT: max 2 AP":""));}
    public Occupant occupant(Pos p){if(p==null)return null;for(int t=0;t<2;t++)for(int i=0;i<3;i++)if(p.equals(sides[t].r[i].pos))return new Occupant(t,i);return null;}
    boolean land(Pos p){Occupant o=occupant(p);return open(p)&&!p.equals(HOME[1-turn])&&(o==null||o.team!=turn);}
    public List<Action> legal(){List<Action> a=new ArrayList<>();if(winner>=0)return a;a.add(new Action(Kind.END,-1,null));if(ap<=0)return a;Side s=sides[turn];
        if(!loaded&&!audit&&s.mana>=1)a.add(new Action(Kind.LOAD,-1,null));
        for(int i=0;i<3;i++){if(active>=0&&active!=i)continue;Runner u=s.r[i];if(u.escaped)continue;
            if(u.pos==null){if(land(HOME[turn]))a.add(new Action(Kind.DEPLOY,i,HOME[turn]));continue;}
            for(int[] d:DIR){Pos q=p(u.pos.z,u.pos.x+d[0],u.pos.y+d[1]);if(land(q))a.add(new Action(Kind.STEP,i,q));}
            Pos g=gate(u.pos);if(g!=null&&land(g))a.add(new Action(Kind.PORTAL,i,g));
            if(s.mana>=2){for(int[] d:DIR){Pos q=p(u.pos.z,u.pos.x+2*d[0],u.pos.y+2*d[1]);if(land(q))a.add(new Action(Kind.BLINK,i,q));}
                if(Integer.bitCount(u.seals)==2)a.add(new Action(Kind.FORGE,i,null));}
        }return a;
    }
    public void apply(Action a){if(!legal().contains(a))throw new IllegalArgumentException("Illegal action: "+a);Side s=sides[turn];
        if(a.kind==Kind.END){if(turn==1)round++;turn=1-turn;begin();return;}
        if(a.kind==Kind.LOAD){s.mana--;s.heat+=2;loaded=true;ap+=2;note("LOADED DICE: +2 AP / +2 heat");return;}
        Runner u=s.r[a.unit];active=a.unit;ap--;
        if(a.kind==Kind.FORGE){s.mana-=2;s.heat+=2;u.seals=7;note("FORGERY: third seal counterfeited");}
        else{if(a.kind==Kind.BLINK){s.mana-=2;s.heat++;note("BLINK: geometry is optional");}
            Occupant hit=occupant(a.to);if(hit!=null){Runner v=sides[hit.team].r[hit.unit];v.pos=null;v.seals=0;ap=0;note("BUMP: enemy sent to reserve / seals lost");}
            u.pos=a.to;if(a.kind==Kind.PORTAL)note("PORTAL: "+LEVEL[u.pos.z]);if(u.pos.equals(SEAL[u.pos.z])&&(u.seals&(1<<u.pos.z))==0){u.seals|=1<<u.pos.z;s.mana=Math.min(4,s.mana+1);note("SEAL "+(u.pos.z+1)+" acquired");}
        }
        if(u.seals==7&&EXIT[turn].equals(u.pos)){u.pos=null;u.escaped=true;ap=0;note(TEAM[turn]+" runner "+(a.unit+1)+" ESCAPED");if(s.escaped()>=2){winner=turn;note(TEAM[turn]+" WINS");}}
    }
    static int mask(Pos v,int m){return v.equals(SEAL[v.z])?m|1<<v.z:m;}
    static int distance(Pos start,int seals,int team){if(start==null)return 100;ArrayDeque<int[]> q=new ArrayDeque<>();boolean[][] seen=new boolean[147][8];q.add(new int[]{start.hashCode(),mask(start,seals),0});while(!q.isEmpty()){int[] n=q.remove();int k=n[0],m=n[1];if(seen[k][m])continue;seen[k][m]=true;Pos v=p(k/49,k%7,k%49/7);if(m==7&&v.equals(EXIT[team]))return n[2];
        for(int[] d:DIR){Pos w=p(v.z,v.x+d[0],v.y+d[1]);if(open(w)&&!w.equals(HOME[1-team]))q.add(new int[]{w.hashCode(),mask(w,m),n[2]+1});}
        Pos w=gate(v);if(w!=null)q.add(new int[]{w.hashCode(),mask(w,m),n[2]+1});}return 100;}
    public Action bot(){List<Action> a=legal();if(a.isEmpty())return null;Action best=a.get(0);double score=0;Side s=sides[turn];
        for(Action v:a){if(v.kind==Kind.END)continue;if(v.kind==Kind.LOAD){if(ap<=2&&s.heat==0&&score<0.4){score=.4;best=v;}continue;}
            Runner u=s.r[v.unit];int before=u.pos==null?distance(HOME[turn],0,turn)+2:distance(u.pos,u.seals,turn);int after=v.kind==Kind.FORGE?distance(u.pos,7,turn):distance(v.to,mask(v.to,u.seals),turn);
            Occupant target=occupant(v.to);
            double val=before-after+(v.kind==Kind.DEPLOY?-1.65:0)-(v.kind==Kind.BLINK?.45:0)-(v.kind==Kind.FORGE?.3:0);
            if(v.kind!=Kind.DEPLOY)val+=.12*Integer.bitCount(u.seals);
            if(target!=null&&target.team!=turn)val+=2+.4*Integer.bitCount(sides[target.team].r[target.unit].seals);
            if(after==0)val+=6; // finish a runner rather than waste a winning move
            if(v.to!=null&&ap==1&&target==null&&after>0){
                for(Runner enemy:sides[1-turn].r)if(enemy.pos!=null&&enemy.pos.z==v.to.z&&Math.abs(enemy.pos.x-v.to.x)+Math.abs(enemy.pos.y-v.to.y)==1)val-=.5;
            }
            if(val>score){score=val;best=v;}
        }return best;}
}
