package com.blckswan.ludotriks;
import java.util.*;
/** Independent, deterministic training scenarios using the real rules engine. */
public final class Tutorial {
    public static final String[] TITLE={"Walk","Collect a seal","Use a portal","Blink through a wall","Rig the dice","Face an audit","Capture a runner","Forge a seal","Escape and win"};
    public static final String[] INSTRUCTION={
        "Tap the starred green tile. Its number is the movement cost.",
        "Tap the gold diamond. A seal is collected when you walk onto it.",
        "You are standing on a portal. Tap Portal to jump to floor 2.",
        "Tap Blink, then the starred purple tile beyond the wall. Costs 2 mana and adds 1 heat.",
        "Only 1 move left? Tap Rig dice +2. Spend 1 mana and gain 2 heat.",
        "You have 3 heat. Tap End turn. Your next turn is audited: at most 2 moves, no rigging.",
        "Tap the blue enemy. Landing on it sends it back to reserve and ends your moves.",
        "You already have two seals. Tap Forge to counterfeit the missing one. Costs 2 mana, adds 2 heat.",
        "One runner escaped already. Tap your red EXIT to escape the second runner and win."
    };
    public static final String[] SUCCESS={
        "You moved two squares for two action points.",
        "One of three seals acquired. New seals also refill one mana.",
        "Portals cost one action point and link different floors in both directions.",
        "You jumped over a wall. Heat is the price of bending the rules.",
        "You gained two moves. Rigging is allowed only once per turn.",
        "The audit reset your heat, capped your AP and disabled rigging this turn.",
        "The enemy lost all its seals and returned to reserve.",
        "Three seals! Forgery is powerful, but heat can trigger an audit.",
        "Two escaped runners win the match. You now know the essential rules."
    };
    public static final int COUNT=TITLE.length;
    public static Game setup(int n){
        if(n<0||n>=COUNT)throw new IllegalArgumentException("lesson");
        Game g=new Game(42+n);g.turn=0;g.ap=4;g.roll=4;g.active=-1;g.sides[0].mana=4;g.sides[0].heat=0;
        Game.Runner u=g.sides[0].r[0];Game.Runner enemy=g.sides[1].r[0];enemy.pos=null;
        switch(n){
            case 0:u.pos=Game.p(0,1,1);g.ap=g.roll=2;break;
            case 1:u.pos=Game.p(0,1,3);g.ap=g.roll=2;break;
            case 2:u.pos=Game.GATES[0][0];u.seals=1;break;
            case 3:u.pos=Game.p(0,1,2);break;
            case 4:u.pos=Game.p(0,1,1);g.ap=g.roll=1;break;
            case 5:u.pos=Game.p(0,1,1);g.sides[0].heat=3;break;
            case 6:u.pos=Game.p(0,2,3);enemy.pos=Game.p(0,3,3);enemy.seals=3;break;
            case 7:u.pos=Game.p(2,2,1);u.seals=3;break;
            case 8:u.pos=Game.p(2,2,1);u.seals=7;g.sides[0].r[1].escaped=true;break;
        }
        g.log.clear();g.note("TRAINING / "+TITLE[n]);return g;
    }
    public static Game.Pos target(int n){
        switch(n){case 0:return Game.p(0,3,1);case 1:return Game.SEAL[0];case 2:return Game.GATES[0][1];case 3:return Game.p(0,3,2);case 6:return Game.p(0,3,3);case 8:return Game.EXIT[0];default:return null;}
    }
    public static boolean allow(int n,Game.Action a){
        switch(n){
            case 0:case 1:case 6:case 8:return a.kind==Game.Kind.STEP&&a.unit==0;
            case 2:return a.kind==Game.Kind.PORTAL&&a.unit==0&&target(n).equals(a.to);
            case 3:return a.kind==Game.Kind.BLINK&&a.unit==0&&target(n).equals(a.to);
            case 4:return a.kind==Game.Kind.LOAD;
            case 5:return a.kind==Game.Kind.END;
            case 7:return a.kind==Game.Kind.FORGE&&a.unit==0;
            default:return false;
        }
    }
    public static boolean allowRoute(int n,Game.Pos p){return (n==0||n==1||n==6||n==8)&&target(n).equals(p);}
    public static boolean done(int n,Game g){
        Game.Runner u=g.sides[0].r[0];
        switch(n){
            case 0:return target(n).equals(u.pos)&&g.ap==0;
            case 1:return target(n).equals(u.pos)&&(u.seals&1)!=0;
            case 2:return target(n).equals(u.pos);
            case 3:return target(n).equals(u.pos)&&g.sides[0].heat==1;
            case 4:return g.loaded&&g.ap==3&&g.sides[0].heat==2;
            case 5:return g.turn==0&&g.audit&&g.ap<=2&&g.sides[0].heat==0;
            case 6:return g.sides[1].r[0].pos==null&&g.sides[1].r[0].seals==0&&g.ap==0;
            case 7:return u.seals==7&&g.sides[0].heat==2;
            case 8:return g.winner==0;
            default:return false;
        }
    }
    public static void finishAuditTurn(Game g){
        if(g.turn==1)g.apply(new Game.Action(Game.Kind.END,-1,null));
    }
}
