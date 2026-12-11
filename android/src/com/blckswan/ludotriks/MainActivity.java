package com.blckswan.ludotriks;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.content.res.ColorStateList;
import java.util.*;

public final class MainActivity extends Activity {
    static final int BG=0xff090d17,PANEL=0xff151c2c,INK=0xffeff4ff,MUTED=0xffa4b0c7,GOLD=0xffffcb70,TEAL=0xff47e4d3,VIOLET=0xffbc93ff;
    static final int[] COLOR={0xffff5878,0xff55bfff};
    Game game; int selected,level,angle; boolean solo=true,magic=false,busy=false;
    final Handler handler=new Handler(Looper.getMainLooper());
    LinearLayout root,actions,units,levels,toolbar; TextView hud,feed; Arena arena; Button end;
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(4),dp(4),dp(4),dp(4));return t;}
    Button button(String s,Runnable f){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(INK);b.setTextSize(12);b.setMinHeight(dp(44));b.setMinimumHeight(dp(44));b.setPadding(dp(7),0,dp(7),0);b.setBackgroundTintList(ColorStateList.valueOf(0xff29354c));b.setOnClickListener(v->f.run());return b;}
    void flex(LinearLayout row,Button b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(46),1);p.setMargins(dp(2),dp(2),dp(2),dp(2));row.addView(b,p);}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(12),dp(8),dp(12),dp(20));scroll.addView(root);setContentView(scroll);
        TextView title=text("LUDOTRIKS  /  01",27,INK);title.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));root.addView(title);
        root.addView(text("T H E  I L L E G A L  D I M E N S I O N",10,GOLD));
        toolbar=row();root.addView(toolbar);flex(toolbar,button("NEW",()->reset()));flex(toolbar,button("SOLO / 2P",()->mode()));flex(toolbar,button("RULES",()->rules()));
        hud=text("",15,INK);root.addView(hud);
        units=row();root.addView(units);levels=row();root.addView(levels);
        arena=new Arena();root.addView(arena,new LinearLayout.LayoutParams(-1,dp(390)));
        LinearLayout controls=row();root.addView(controls);flex(controls,button("↶ LOOK",()->{angle=(angle+3)%4;arena.invalidate();}));flex(controls,button("LOOK ↷",()->{angle=(angle+1)%4;arena.invalidate();}));flex(controls,button("FOLLOW",()->{follow();refresh();}));
        actions=new LinearLayout(this);actions.setOrientation(LinearLayout.VERTICAL);root.addView(actions);
        end=button("END TURN",()->perform(new Game.Action(Game.Kind.END,-1,null)));root.addView(end);
        feed=text("",12,MUTED);feed.setTypeface(Typeface.MONOSPACE);root.addView(feed);
        reset();
    }
    void reset(){handler.removeCallbacksAndMessages(null);busy=false;game=new Game(System.nanoTime());selected=0;level=0;angle=0;magic=false;refresh();}
    void mode(){new AlertDialog.Builder(this).setTitle("Choose your opponent").setItems(new String[]{"Solo vs tactical AI","Local two players"},(d,n)->{solo=n==0;reset();}).show();}
    void rules(){new AlertDialog.Builder(this).setTitle("The law of lawlessness").setMessage("Escape 2 of your 3 runners. Each must collect all three seals (gold diamonds) and reach your exit on floor 3.\n\nRoll 1–6 action points each turn; choose one runner and stick with it. One step, portal, deployment or forgery costs 1 AP. Tap highlighted squares or use action buttons.\n\nPortals are two-way and cost 1 AP. Blink exactly two squares, ignoring the intermediate wall: 2 mana, 1 heat. Forge the last seal after collecting two: 2 mana, 2 heat. Load dice once per turn: +2 AP, 1 mana, 2 heat. At 3+ heat the next turn is audited: max 2 AP, no loaded dice. Mana regenerates 1 per turn and per new seal (max 4).\n\nLand on an enemy to knock them into reserve and erase their seals; your turn's AP ends. Enemy home is protected. Escape also ends your AP. No friendly stacking. Deploy from reserve for 1 AP.").setPositiveButton("BREAK THE RULES",null).show();}
    boolean human(){return game.winner<0&&(!solo||game.turn==0)&&!busy;}
    void follow(){Game.Runner u=game.sides[game.turn].r[selected];if(u.pos!=null)level=u.pos.z;else level=0;}
    void perform(Game.Action a){if(!human()||!game.legal().contains(a))return;Game.Pos old=game.sides[game.turn].r[selected].pos;int t=game.turn;game.apply(a);if(a.to!=null&&old!=null&&a.to.z==old.z){int dx=a.to.x-old.x,dy=a.to.y-old.y;for(int i=0;i<4;i++)if(Integer.signum(dx)==Game.DIR[i][0]&&Integer.signum(dy)==Game.DIR[i][1])angle=i;}
        if(t!=game.turn){selected=0;angle=0;}if(game.active>=0)selected=game.active;magic=false;follow();refresh();if(solo&&game.turn==1&&game.winner<0)startBot();}
    void startBot(){busy=true;refresh();handler.postDelayed(new Runnable(){public void run(){if(game.winner>=0||game.turn!=1||!solo){busy=false;refresh();return;}Game.Action a=game.bot();if(a==null){busy=false;refresh();return;}game.apply(a);if(game.active>=0)selected=game.active;else selected=0;follow();refresh();if(game.turn==1&&game.winner<0)handler.postDelayed(this,280);else{busy=false;selected=0;follow();refresh();}}},450);}
    void refresh(){Game.Side s=game.sides[game.turn];hud.setText(game.winner>=0?Game.TEAM[game.winner]+" WINS  /  DIMENSION BREACHED":Game.TEAM[game.turn]+"   ·   ROUND "+game.round+"   ·   DIE "+game.roll+"   ·   AP "+game.ap+"\nMANA "+s.mana+"/4   ·   HEAT "+s.heat+(game.audit?"   ·   AUDIT":"")+"   ·   ESCAPED "+game.sides[0].escaped()+":"+game.sides[1].escaped()+(busy?"   ·   AI":""));hud.setTextColor(COLOR[game.winner>=0?game.winner:game.turn]);
        units.removeAllViews();for(int i=0;i<3;i++){final int k=i;Game.Runner u=s.r[i];Button b=button((selected==i?"▶ ":"")+"#"+(i+1)+" "+(u.escaped?"OUT":u.pos==null?"BASE":"◆"+Integer.bitCount(u.seals)),()->{if(human()&&(game.active<0||game.active==k)){selected=k;magic=false;follow();refresh();}});b.setEnabled(human()&&(game.active<0||game.active==i)&&!u.escaped);if(selected==i)b.setBackgroundTintList(ColorStateList.valueOf(0xff435475));flex(units,b);}
        levels.removeAllViews();for(int i=0;i<3;i++){final int k=i;Button b=button((level==i?"● ":"")+(i+1)+" "+Game.LEVEL[i],()->{level=k;arena.invalidate();refresh();});if(level==i)b.setBackgroundTintList(ColorStateList.valueOf(0xff364e58));flex(levels,b);}
        actions.removeAllViews();List<Game.Action> list=game.legal();LinearLayout tricks=row();actions.addView(tricks);
        Button load=button("LOAD +2 AP",()->perform(new Game.Action(Game.Kind.LOAD,-1,null)));load.setEnabled(human()&&list.contains(new Game.Action(Game.Kind.LOAD,-1,null)));flex(tricks,load);
        Button forge=button("FORGE SEAL",()->perform(new Game.Action(Game.Kind.FORGE,selected,null)));forge.setEnabled(human()&&list.contains(new Game.Action(Game.Kind.FORGE,selected,null)));flex(tricks,forge);
        Button blink=button(magic?"BLINK ON":"BLINK",()->{magic=!magic;arena.invalidate();refresh();});boolean canBlink=false;for(Game.Action a:list)if(a.kind==Game.Kind.BLINK&&a.unit==selected)canBlink=true;blink.setEnabled(human()&&canBlink);if(magic)blink.setBackgroundTintList(ColorStateList.valueOf(0xff634b91));flex(tricks,blink);
        LinearLayout r=null;int n=0;for(Game.Action a:list){if(a.unit!=selected||a.kind==Game.Kind.FORGE||a.kind==Game.Kind.BLINK&&!magic)continue;if(a.kind==Game.Kind.STEP&&magic)continue;if(n++%2==0){r=row();actions.addView(r);}Button b=button(a.kind+" "+a.to,()->perform(a));b.setEnabled(human());flex(r,b);}
        end.setEnabled(human());StringBuilder f=new StringBuilder("TRANSMISSION LOG\n");int count=0;for(String l:game.log){f.append("› ").append(l).append('\n');if(++count==5)break;}feed.setText(f);arena.invalidate();
    }
    final class Arena extends View {
        final Paint paint=new Paint(3);float ox,oy,cell;Arena(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void fill(Canvas c,int color,float l,float t,float r,float b){paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawRect(l,t,r,b,paint);}
        void label(Canvas c,String s,float x,float y,float size,int color){paint.setColor(color);paint.setTypeface(Typeface.MONOSPACE);paint.setTextSize(size);paint.setStyle(Paint.Style.FILL);c.drawText(s,x,y,paint);}
        void circle(Canvas c,float x,float y,float r,int color,boolean outline){paint.setColor(color);paint.setStyle(outline?Paint.Style.STROKE:Paint.Style.FILL);paint.setStrokeWidth(dp(2));c.drawCircle(x,y,r,paint);paint.setStyle(Paint.Style.FILL);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(game==null)return;float w=getWidth(),h=getHeight(),top=h*.35f;fill(c,PANEL,0,0,w,h);raycast(c,w,top);
            cell=Math.min((h-top-dp(24))/7f,(w-dp(20))/7f);ox=(w-cell*7)/2;oy=top+dp(20);
            label(c,"TACTICAL GRID / "+Game.LEVEL[level],dp(8),top+dp(14),dp(11),GOLD);
            List<Game.Action> allowed=game.legal();
            for(int y=0;y<7;y++)for(int x=0;x<7;x++){Game.Pos p=Game.p(level,x,y);float l=ox+x*cell,t=oy+y*cell,cx=l+cell/2,cy=t+cell/2;boolean walk=Game.open(p);fill(c,walk?((x+y)%2==0?0xff242e43:0xff1b2538):0xff41485e,l+1,t+1,l+cell-1,t+cell-1);
                if(!walk){fill(c,0xff626c82,l+2,t+2,l+cell-2,t+cell*.17f);continue;}
                if(Game.gate(p)!=null){circle(c,cx,cy,cell*.34f,TEAL,true);circle(c,cx,cy,cell*.23f,VIOLET,true);}
                if(p.equals(Game.SEAL[level])){paint.setColor(GOLD);Path d=new Path();d.moveTo(cx,cy-cell*.27f);d.lineTo(cx+cell*.27f,cy);d.lineTo(cx,cy+cell*.27f);d.lineTo(cx-cell*.27f,cy);d.close();c.drawPath(d,paint);}
                for(int k=0;k<2;k++){if(p.equals(Game.HOME[k])||p.equals(Game.EXIT[k]))label(c,p.equals(Game.EXIT[k])?"EXIT":"BASE",l+3,t+dp(11),cell*.21f,COLOR[k]);}
                for(Game.Action a:allowed)if(human()&&a.unit==selected&&p.equals(a.to)&&(magic?a.kind==Game.Kind.BLINK:a.kind!=Game.Kind.BLINK)){circle(c,cx,cy,cell*.42f,magic?VIOLET:TEAL,true);break;}
                Game.Occupant o=game.occupant(p);if(o!=null){circle(c,cx,cy,cell*.28f,COLOR[o.team],false);label(c,""+(o.unit+1),cx-cell*.12f,cy+cell*.13f,cell*.37f,BG);if(o.team==game.turn&&o.unit==selected)circle(c,cx,cy,cell*.37f,INK,true);}
            }
        }
        void raycast(Canvas c,float w,float h){Game.Runner u=game.sides[game.turn].r[selected];fill(c,0xff10182c,0,0,w,h/2);fill(c,0xff242035,0,h/2,w,h);
            if(u.pos==null){label(c,"RUNNER IN RESERVE / DEPLOY FIRST",dp(12),h/2,dp(11),GOLD);return;}
            double px=u.pos.x+.5,py=u.pos.y+.5,heading=angle*Math.PI/2;int slices=Math.max(80,(int)w/3);float sw=w/slices;
            for(int i=0;i<slices;i++){double a=heading+(i/(double)slices-.5)*Math.PI/2.5,dx=Math.cos(a),dy=Math.sin(a),d=.03;while(d<12&&Game.open(Game.p(u.pos.z,(int)Math.floor(px+dx*d),(int)Math.floor(py+dy*d))))d+=.035;
                double dist=Math.max(.14,d*Math.cos(a-heading));float tall=(float)Math.min(h*1.4,h*.73/dist);int shade=(int)Math.max(25,Math.min(220,220/(.6+dist)));int col=Color.rgb(shade/2,shade*3/4,shade);fill(c,col,i*sw,(h-tall)/2,(i+1)*sw+1,(h+tall)/2);}
            // Project visible board objects as billboard glyphs, occluded by maze.
            ArrayList<Game.Pos> sprites=new ArrayList<>();for(Game.Pos[] pair:Game.GATES)for(Game.Pos p:pair)if(p.z==u.pos.z)sprites.add(p);sprites.add(Game.SEAL[u.pos.z]);for(Game.Side s:game.sides)for(Game.Runner v:s.r)if(v!=u&&v.pos!=null&&v.pos.z==u.pos.z)sprites.add(v.pos);
            sprites.sort((a,b)->Double.compare(Math.hypot(b.x+.5-px,b.y+.5-py),Math.hypot(a.x+.5-px,a.y+.5-py)));
            for(Game.Pos p:sprites){double dx=p.x+.5-px,dy=p.y+.5-py,dist=Math.hypot(dx,dy);if(dist<.15)continue;double rel=Math.atan2(Math.sin(Math.atan2(dy,dx)-heading),Math.cos(Math.atan2(dy,dx)-heading));if(Math.abs(rel)>Math.PI/5)continue;boolean visible=true;for(double d=.1;d<dist;d+=.07)if(!Game.open(Game.p(p.z,(int)Math.floor(px+dx*d/dist),(int)Math.floor(py+dy*d/dist)))){visible=false;break;}if(!visible)continue;float x=(float)(w*(.5+rel/(Math.PI/2.5))),r=(float)Math.min(h*.27,h*.17/dist);Game.Occupant o=game.occupant(p);circle(c,x,h/2,r,o!=null?COLOR[o.team]:p.equals(Game.SEAL[p.z])?GOLD:TEAL,o==null);}
            fill(c,0x88000000,0,0,w,dp(21));label(c,"EYE / "+Game.LEVEL[u.pos.z]+" / "+new String[]{"E","S","W","N"}[angle],dp(7),dp(15),dp(11),INK);
            fill(c,INK,w/2-4,h/2,w/2+4,h/2+1);fill(c,INK,w/2,h/2-4,w/2+1,h/2+4);
        }
        @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_UP)return true;if(!human())return true;int x=(int)Math.floor((e.getX()-ox)/cell),y=(int)Math.floor((e.getY()-oy)/cell);if(x<0||x>=7||y<0||y>=7)return true;Game.Pos p=Game.p(level,x,y);Game.Occupant o=game.occupant(p);if(o!=null&&o.team==game.turn&&(game.active<0||game.active==o.unit)){selected=o.unit;magic=false;refresh();return true;}for(Game.Action a:game.legal())if(a.unit==selected&&p.equals(a.to)&&(magic?a.kind==Game.Kind.BLINK:a.kind!=Game.Kind.BLINK)){perform(a);break;}return true;}
    }
}
