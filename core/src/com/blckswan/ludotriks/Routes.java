package com.blckswan.ludotriks;
import java.util.*;
/** Read-only route planner. All execution still passes through Game.apply. */
public final class Routes {
    private Routes(){}
    private static final class Node {
        final Game.Pos p; final int seals; final List<Game.Action> path;
        Node(Game.Pos p,int seals,List<Game.Action> path){this.p=p;this.seals=seals;this.path=path;}
    }
    public static Map<Game.Pos,List<Game.Action>> reachable(Game g,int unit){
        Map<Game.Pos,List<Game.Action>> result=new LinkedHashMap<>();
        if(unit<0||unit>=3||g.winner>=0||g.ap<=0||(g.active>=0&&g.active!=unit))return result;
        Game.Runner r=g.sides[g.turn].r[unit];if(r.escaped)return result;
        if(r.pos==null){Game.Action a=new Game.Action(Game.Kind.DEPLOY,unit,Game.HOME[g.turn]);if(g.legal().contains(a))result.put(a.to,Collections.singletonList(a));return result;}
        ArrayDeque<Node> q=new ArrayDeque<>();Set<Game.Pos> seen=new HashSet<>();seen.add(r.pos);
        q.add(new Node(r.pos,r.seals,Collections.emptyList()));
        while(!q.isEmpty()){
            Node n=q.remove();if(n.path.size()>=g.ap)continue;
            for(int[] d:Game.DIR){
                Game.Pos p=Game.p(n.p.z,n.p.x+d[0],n.p.y+d[1]);
                if(seen.contains(p)||!Game.open(p)||p.equals(Game.HOME[1-g.turn]))continue;
                Game.Occupant o=g.occupant(p);if(o!=null&&o.team==g.turn)continue;
                seen.add(p);List<Game.Action> path=new ArrayList<>(n.path);path.add(new Game.Action(Game.Kind.STEP,unit,p));
                result.put(p,Collections.unmodifiableList(path));int m=Game.mask(p,n.seals);
                // Capture or escape ends the turn; cannot plan through it.
                if(o==null&&!(m==7&&p.equals(Game.EXIT[g.turn])))q.add(new Node(p,m,path));
            }
        }
        return result;
    }
    public static Game.Action portal(Game g,int unit){for(Game.Action a:g.legal())if(a.unit==unit&&a.kind==Game.Kind.PORTAL)return a;return null;}
    public static int nextUnit(Game g){if(g.active>=0)return g.active;for(int i=0;i<3;i++)if(!g.sides[g.turn].r[i].escaped&&g.sides[g.turn].r[i].pos!=null)return i;for(int i=0;i<3;i++)if(!g.sides[g.turn].r[i].escaped)return i;return 0;}
    /** Suggest an ordinary reachable step that reduces the distance to victory. */
    public static Game.Pos hint(Game g,int unit){
        Game.Runner r=g.sides[g.turn].r[unit];if(r.pos==null)return reachable(g,unit).isEmpty()?null:Game.HOME[g.turn];
        int best=Game.distance(r.pos,r.seals,g.turn);Game.Pos dest=null;
        for(Map.Entry<Game.Pos,List<Game.Action>> e:reachable(g,unit).entrySet()){
            int m=r.seals;for(Game.Action a:e.getValue())m=Game.mask(a.to,m);
            int n=Game.distance(e.getKey(),m,g.turn);
            if(n<best){best=n;dest=e.getKey();}
        }return dest;
    }
}
