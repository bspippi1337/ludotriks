package com.blckswan.ludotriks;
import android.app.*;
import android.os.*;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public final class MainActivity extends Activity {
    static final int BG=0xff090d17,PANEL=0xff151c2c,INK=0xffeff4ff,MUTED=0xffa4b0c7,GOLD=0xffffcb70,TEAL=0xff47e4d3,VIOLET=0xffbc93ff;
    static final int[] COLOR={0xffff5878,0xff55bfff};
    Game game; int selected,level,angle,lesson=-1; boolean solo=true,magic=false,busy=false,eye=false,guide=true;
    final Handler handler=new Handler(Looper.getMainLooper());
    LinearLayout root,units,levels; TextView hud,objective,feed; Arena arena;
    Button end,portal,load,forge,blink,view,deploy,help;
    Map<Game.Pos,List<Game.Action>> destinations=Collections.emptyMap(); Game.Pos suggestion;
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(dp(3),dp(2),dp(3),dp(2));return t;}
    Button button(String s,Runnable f){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(INK);b.setTextSize(12);b.setMinHeight(0);b.setMinimumHeight(0);b.setPadding(dp(3),0,dp(3),0);b.setBackgroundTintList(ColorStateList.valueOf(0xff29354c));b.setOnClickListener(v->f.run());return b;}
    void flex(LinearLayout row,Button b){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(46),1);p.setMargins(dp(2),0,dp(2),0);row.addView(b,p);}
    LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}
    LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);game=new Game(System.nanoTime());layout();if(!getPreferences(0).getBoolean("trainingSeen",false))startLesson(0);else refresh();}
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);layout();refresh();}
    void layout(){
        boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        root=landscape?row():col();root.setPadding(dp(8),dp(4),dp(8),dp(4));root.setBackgroundColor(BG);setContentView(root);
        LinearLayout panel=col(); LinearLayout board=col();
        if(landscape){root.addView(board,new LinearLayout.LayoutParams(0,-1,1.1f));ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(panel);root.addView(scroll,new LinearLayout.LayoutParams(0,-1,1));}
        else{root.addView(panel,new LinearLayout.LayoutParams(-1,-2));root.addView(board,new LinearLayout.LayoutParams(-1,0,1));}
        LinearLayout head=row();panel.addView(head);TextView title=text("LUDOTRIKS",23,INK);title.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));head.addView(title,new LinearLayout.LayoutParams(0,dp(44),1));Button menu=button("Menu",()->menu());head.addView(menu,new LinearLayout.LayoutParams(dp(66),dp(44)));
        hud=text("",14,INK);panel.addView(hud);
        objective=text("",13,GOLD);objective.setMinLines(2);panel.addView(objective);
        units=row();panel.addView(units);
        levels=row();board.addView(levels);
        arena=new Arena();board.addView(arena,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bottom=col();if(landscape)panel.addView(bottom);else root.addView(bottom);
        LinearLayout r=row();bottom.addView(r);
        deploy=button("Deploy",()->{if(!human())return;Game.Action a=new Game.Action(Game.Kind.DEPLOY,selected,Game.HOME[game.turn]);perform(a);});flex(r,deploy);
        portal=button("Portal",()->{Game.Action a=Routes.portal(game,selected);if(a!=null)perform(a);});flex(r,portal);
        blink=button("Blink",()->{if(human()){magic=!magic;follow();refresh();}});flex(r,blink);
        r=row();bottom.addView(r);load=button("Rig dice",()->perform(new Game.Action(Game.Kind.LOAD,-1,null)));flex(r,load);
        forge=button("Forge seal",()->perform(new Game.Action(Game.Kind.FORGE,selected,null)));flex(r,forge);
        end=button("End turn",()->perform(new Game.Action(Game.Kind.END,-1,null)));flex(r,end);
        r=row();bottom.addView(r);view=button("3D view",()->{eye=!eye;refresh();});flex(r,view);
        help=button("Hint",()->{guide=!guide;refresh();});flex(r,help);
        Button left=button("Look ◀",()->{eye=true;angle=(angle+3)%4;refresh();});flex(r,left);Button right=button("Look ▶",()->{eye=true;angle=(angle+1)%4;refresh();});flex(r,right);
        feed=text("",11,MUTED);feed.setMaxLines(2);bottom.addView(feed);
    }
    void menu(){new AlertDialog.Builder(this).setTitle("LUDOTRIKS / 02").setItems(new String[]{"Continue","New solo game","New local 2-player game","Interactive training","How to play"},(d,n)->{if(n==1||n==2){new AlertDialog.Builder(this).setMessage("Start a new match? Current progress will be lost.").setPositiveButton("New match",(a,b)->{solo=n==1;reset();}).setNegativeButton("Cancel",null).show();}else if(n==3){new AlertDialog.Builder(this).setTitle("Training").setMessage("Nine interactive lessons using the actual game rules. Training replaces the current match.").setPositiveButton("Start",(a,b)->startLesson(0)).setNegativeButton("Cancel",null).show();}else if(n==4)rules();}).show();}
    void reset(){if(lesson>=0)getPreferences(0).edit().putBoolean("trainingSeen",true).apply();lesson=-1;handler.removeCallbacksAndMessages(null);busy=false;game=new Game(System.nanoTime());selected=0;level=0;angle=0;magic=false;guide=true;refresh();}
    void startLesson(int n){
        handler.removeCallbacksAndMessages(null);lesson=n;busy=false;solo=true;selected=0;angle=0;magic=false;eye=false;guide=true;
        game=Tutorial.setup(n);follow();refresh();
    }
    boolean allowed(Game.Action a){return game.legal().contains(a)&&(lesson<0||Tutorial.allow(lesson,a));}
    void finishLesson(){
        if(lesson<0||busy||!Tutorial.done(lesson,game))return;
        final int n=lesson;busy=true;refresh();
        AlertDialog.Builder d=new AlertDialog.Builder(this).setTitle("Lesson "+(n+1)+" complete!").setMessage(Tutorial.SUCCESS[n]);
        if(n+1<Tutorial.COUNT)d.setPositiveButton("Next lesson",(a,b)->startLesson(n+1));
        else {getPreferences(0).edit().putBoolean("trainingSeen",true).apply();d.setPositiveButton("Play a real match",(a,b)->reset());}
        d.setNegativeButton("Replay lesson",(a,b)->startLesson(n)).setNeutralButton("Exit training",(a,b)->{getPreferences(0).edit().putBoolean("trainingSeen",true).apply();reset();}).setCancelable(false).show();
    }
    void rules(){new AlertDialog.Builder(this).setTitle("How to play").setMessage("1. Tap a numbered runner, then a numbered green tile. The number is its movement cost. Your die gives that many moves (AP). You can only use one runner each turn.\n\n2. Walk onto a gold diamond to collect its seal. Stand on a portal and tap Portal to jump floors. Collect all 3 seals, then reach your own EXIT on floor 3. Escape two runners to win.\n\n3. Blink jumps two squares, even through walls: 2 mana and 1 heat. Rig dice adds 2 AP: 1 mana and 2 heat. Forge the missing seal after collecting two: 2 mana and 2 heat. At 3 heat your next turn is limited to 2 AP, no rigging. Mana refills 1 per turn and seal, up to 4.\n\n4. Land on an opponent to send them back to base and end your moves. Your turn also ends when you escape or spend all AP. Tap End turn whenever you want. The star suggests a route; it never plays for you.").setPositiveButton("Play",null).show();}
    boolean human(){return game.winner<0&&(!solo||game.turn==0)&&!busy;}
    void follow(){Game.Runner u=game.sides[game.turn].r[selected];level=u.pos!=null?u.pos.z:0;}
    void choose(int k){if(human()&&(lesson<0||k==0)&&(game.active<0||game.active==k)&&!game.sides[game.turn].r[k].escaped){selected=k;magic=false;follow();refresh();}}
    void applyMove(Game.Action a){
        int t=game.turn;Game.Pos old=game.sides[t].r[selected].pos;game.apply(a);
        if(a.to!=null&&old!=null&&a.to.z==old.z){int dx=a.to.x-old.x,dy=a.to.y-old.y;for(int i=0;i<4;i++)if(Integer.signum(dx)==Game.DIR[i][0]&&Integer.signum(dy)==Game.DIR[i][1])angle=i;}
        if(t!=game.turn){selected=Routes.nextUnit(game);angle=0;}else if(game.active>=0)selected=game.active;magic=false;follow();
    }
    void perform(Game.Action a){if(!human()||!allowed(a))return;int before=game.turn;applyMove(a);refresh();afterMove(before);}
    void walk(List<Game.Action> moves){if(!human()||moves==null||moves.isEmpty()||(lesson>=0&&!Tutorial.allowRoute(lesson,moves.get(moves.size()-1).to)))return;busy=true;magic=false;int before=game.turn;Iterator<Game.Action> it=moves.iterator();handler.post(new Runnable(){public void run(){if(game.turn!=before||game.winner>=0||!it.hasNext()){busy=false;refresh();afterMove(before);return;}Game.Action a=it.next();if(!allowed(a)){busy=false;refresh();afterMove(before);return;}applyMove(a);refresh();if(it.hasNext()&&game.ap>0&&game.winner<0)handler.postDelayed(this,125);else{busy=false;refresh();afterMove(before);}}});}
    void afterMove(int before){if(lesson>=0){if(lesson==5&&game.turn==1){Tutorial.finishAuditTurn(game);selected=0;follow();}refresh();finishLesson();return;}if(game.winner>=0){new AlertDialog.Builder(this).setTitle(Game.TEAM[game.winner]+" wins!").setMessage("Two runners escaped all three dimensions.").setPositiveButton("Rematch",(d,n)->reset()).setNegativeButton("View board",null).show();return;}
        if(solo&&game.turn==1){startBot();return;}
        if(game.turn==before&&game.ap==0){busy=true;refresh();handler.postDelayed(()->{if(game.winner<0&&game.turn==before&&game.ap==0){applyMove(new Game.Action(Game.Kind.END,-1,null));busy=false;refresh();if(solo&&game.turn==1)startBot();}else{busy=false;refresh();}},550);}
    }
    void startBot(){busy=true;refresh();handler.postDelayed(new Runnable(){public void run(){if(game.winner>=0||game.turn!=1||!solo){busy=false;refresh();return;}Game.Action a=game.bot();if(a==null){busy=false;refresh();return;}if(a.unit>=0)selected=a.unit;applyMove(a);refresh();if(game.turn==1&&game.winner<0)handler.postDelayed(this,220);else{busy=false;selected=Routes.nextUnit(game);follow();refresh();if(game.winner>=0)afterMove(1);}}},350);}
    String seals(int m){StringBuilder b=new StringBuilder();for(int i=0;i<3;i++){if(i>0)b.append(" ");b.append((m&(1<<i))!=0?"◆":"◇");}return b.toString();}
    void style(Button b,boolean enabled,int color){b.setEnabled(enabled);b.setBackgroundTintList(ColorStateList.valueOf(enabled?color:0xff202636));b.setTextColor(enabled?INK:0xff778196);}
    void refresh(){
        Game.Side s=game.sides[game.turn];Game.Runner u=s.r[selected];boolean can=human();List<Game.Action> legal=game.legal();
        destinations=Routes.reachable(game,selected);
        if(lesson>=0){Map<Game.Pos,List<Game.Action>> filtered=new LinkedHashMap<>();for(Map.Entry<Game.Pos,List<Game.Action>> e:destinations.entrySet())if(Tutorial.allowRoute(lesson,e.getKey()))filtered.put(e.getKey(),e.getValue());destinations=filtered;}
        suggestion=lesson>=0?Tutorial.target(lesson):guide&&can&&!magic?Routes.hint(game,selected):null;
        hud.setText(game.winner>=0?Game.TEAM[game.winner]+" WINS":(solo?(game.turn==0?"YOUR TURN":"AI TURN"):Game.TEAM[game.turn]+" TURN")+"   ·   DIE "+game.roll+"   ·   "+game.ap+" MOVES\nMana "+s.mana+"/4   Heat "+s.heat+"/3   Escaped "+game.sides[0].escaped()+":"+game.sides[1].escaped()+(game.audit?"   AUDIT":""));
        if(lesson>=0)hud.setText("TRAINING "+(lesson+1)+"/"+Tutorial.COUNT+" · "+Tutorial.TITLE[lesson]+"\nMoves "+game.ap+"  Mana "+s.mana+"/4  Heat "+s.heat+"/3"+(game.audit?"  AUDIT":""));hud.setTextColor(COLOR[game.winner>=0?game.winner:game.turn]);
        String hint;
        if(game.winner>=0)hint="Match over. Open Menu to play again.";
        else if(!can)hint=game.ap==0?"Turn complete…":solo&&game.turn==1?"Opponent is moving…":"Moving…";
        else if(u.escaped)hint="Choose another runner.";
        else if(u.pos==null)hint=destinations.isEmpty()?"Base blocked. Choose a runner on the board.":"Tap Deploy to bring this runner onto the board.";
        else if(magic)hint="Tap a purple tile to blink through walls (2 mana).";
        else if(Routes.portal(game,selected)!=null&&suggestion==null)hint="Tap Portal to jump to the next dimension.";
        else if(u.seals==7)hint="All seals collected! Reach your colored EXIT on floor 3.";
        else if((u.seals&(1<<u.pos.z))==0)hint="Collect this floor’s gold diamond. Tap a green tile.";
        else hint="Seal collected here. Find a portal to a missing floor.";
        if(lesson>=0)hint=Tutorial.done(lesson,game)?"Lesson complete!":Tutorial.INSTRUCTION[lesson];objective.setText(hint+"\nRunner "+(selected+1)+"   "+seals(u.seals)+(game.active>=0?"  ·  Locked this turn":""));
        units.removeAllViews();for(int i=0;i<3;i++){final int k=i;Game.Runner v=s.r[i];Button b=button((i==selected?"● ":"")+(i+1)+" "+(v.escaped?"OUT":v.pos==null?"BASE":seals(v.seals)),()->choose(k));style(b,can&&(lesson<0||i==0)&&(game.active<0||game.active==i)&&!v.escaped,i==selected?0xff45516c:0xff29354c);flex(units,b);}
        levels.removeAllViews();for(int i=0;i<3;i++){final int k=i;Button b=button((level==i?"● ":"")+(i+1)+" "+Game.LEVEL[i],()->{level=k;refresh();});style(b,lesson<0,level==i?0xff365a61:0xff29354c);flex(levels,b);}
        Game.Action p=Routes.portal(game,selected);portal.setText(p==null?"Portal":"Portal → "+(p.to.z+1));style(portal,can&&p!=null&&allowed(p),0xff17665f);
        style(deploy,can&&allowed(new Game.Action(Game.Kind.DEPLOY,selected,Game.HOME[game.turn])),0xff365a61);
        boolean bl=false;for(Game.Action a:legal)if(a.unit==selected&&a.kind==Game.Kind.BLINK&&allowed(a))bl=true;
        blink.setText(magic?"Cancel blink":"Blink · 2M");style(blink,can&&bl,magic?0xff885bcc:0xff4e3976);
        style(load,can&&allowed(new Game.Action(Game.Kind.LOAD,-1,null)),0xff65472c);load.setText("Rig dice +2");
        style(forge,can&&allowed(new Game.Action(Game.Kind.FORGE,selected,null)),0xff65472c);forge.setText("Forge · 2M");
        style(end,can&&allowed(new Game.Action(Game.Kind.END,-1,null)),0xff405c91);end.setText("End turn");
        view.setText(eye?"Map view":"3D view");help.setText(guide?"Hint on":"Hint off");
        feed.setText(game.log.isEmpty()?"":game.log.peekFirst());arena.invalidate();
    }
    final class Arena extends View {
        final Paint paint=new Paint(3);float ox,oy,cell;Arena(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);setContentDescription("Tactical map. Green numbered tiles are reachable. Select a tile to move.");}
        void fill(Canvas c,int color,float l,float t,float r,float b){paint.setStyle(Paint.Style.FILL);paint.setColor(color);c.drawRect(l,t,r,b,paint);}
        void label(Canvas c,String s,float x,float y,float size,int color){paint.setColor(color);paint.setTypeface(Typeface.MONOSPACE);paint.setTextSize(size);paint.setStyle(Paint.Style.FILL);c.drawText(s,x,y,paint);}
        void circle(Canvas c,float x,float y,float r,int color,boolean outline){paint.setColor(color);paint.setStyle(outline?Paint.Style.STROKE:Paint.Style.FILL);paint.setStrokeWidth(dp(2));c.drawCircle(x,y,r,paint);paint.setStyle(Paint.Style.FILL);}
        void center(Canvas c,String s,float x,float y,float size,int color){paint.setTypeface(Typeface.MONOSPACE);paint.setTextSize(size);label(c,s,x-paint.measureText(s)/2,y,size,color);}
        @Override protected void onDraw(Canvas c){super.onDraw(c);if(game==null)return;float w=getWidth(),h=getHeight(),top=eye?h*.32f:0;fill(c,PANEL,0,0,w,h);if(eye){c.save();c.clipRect(0,0,w,top);raycast(c,w,top);c.restore();}
            cell=Math.min((h-top-dp(25))/7f,(w-dp(8))/7f);if(cell<=0)return;ox=(w-cell*7)/2;oy=top+(h-top-cell*7)/2;
            center(c,Game.LEVEL[level]+"  /  "+(level+1)+" OF 3",w/2,oy-dp(5),dp(10),MUTED);
            List<Game.Action> legal=game.legal();Game.Runner runner=game.sides[game.turn].r[selected];
            for(int y=0;y<7;y++)for(int x=0;x<7;x++){Game.Pos p=Game.p(level,x,y);float l=ox+x*cell,t=oy+y*cell,cx=l+cell/2,cy=t+cell/2;boolean walk=Game.open(p);
                fill(c,walk?((x+y)%2==0?0xff26354a:0xff1d2a3d):0xff41485e,l+1,t+1,l+cell-1,t+cell-1);
                if(!walk){fill(c,0xff626c82,l+2,t+2,l+cell-2,t+cell*.16f);continue;}
                List<Game.Action> route=destinations.get(p);boolean reachable=human()&&!magic&&route!=null;boolean jump=false;
                if(human()&&magic)for(Game.Action a:legal)if(a.unit==selected&&a.kind==Game.Kind.BLINK&&p.equals(a.to)&&allowed(a))jump=true;
                if(reachable||jump){fill(c,jump?0xff51377b:0xff195d54,l+2,t+2,l+cell-2,t+cell-2);circle(c,cx,cy,cell*.43f,jump?VIOLET:TEAL,true);}
                Game.Pos g=Game.gate(p);if(g!=null){circle(c,cx,cy,cell*.32f,TEAL,true);center(c,"↗"+(g.z+1),cx,cy+cell*.11f,cell*.28f,TEAL);}
                if(p.equals(Game.SEAL[level])){paint.setColor((runner.seals&(1<<level))==0?GOLD:0xff8a8061);Path d=new Path();d.moveTo(cx,cy-cell*.23f);d.lineTo(cx+cell*.23f,cy);d.lineTo(cx,cy+cell*.23f);d.lineTo(cx-cell*.23f,cy);d.close();c.drawPath(d,paint);}
                for(int k=0;k<2;k++)if(p.equals(Game.HOME[k])||p.equals(Game.EXIT[k])){center(c,p.equals(Game.EXIT[k])?"EXIT":"BASE",cx,t+cell*.22f,cell*.22f,COLOR[k]);}
                Game.Occupant o=game.occupant(p);if(o!=null){circle(c,cx,cy,cell*.27f,COLOR[o.team],false);center(c,""+(o.unit+1),cx,cy+cell*.11f,cell*.34f,BG);if(o.team==game.turn&&o.unit==selected)circle(c,cx,cy,cell*.38f,INK,true);}
                if(reachable||jump){circle(c,l+cell*.78f,t+cell*.77f,cell*.15f,BG,false);center(c,jump?"1":""+route.size(),l+cell*.78f,t+cell*.83f,cell*.21f,INK);}
                if(p.equals(suggestion)&&(reachable||jump))center(c,"★",l+cell*.21f,t+cell*.29f,cell*.27f,GOLD);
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

        @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_UP)return true;performClick();if(!human()||cell<=0)return true;int x=(int)Math.floor((e.getX()-ox)/cell),y=(int)Math.floor((e.getY()-oy)/cell);if(x<0||x>=7||y<0||y>=7)return true;Game.Pos p=Game.p(level,x,y);
            if(magic){for(Game.Action a:game.legal())if(a.unit==selected&&a.kind==Game.Kind.BLINK&&p.equals(a.to)){perform(a);return true;}return true;}
            Game.Occupant o=game.occupant(p);if(o!=null&&o.team==game.turn){if(o.unit==selected){Game.Action gate=Routes.portal(game,selected);if(gate!=null&&allowed(gate)){perform(gate);return true;}}choose(o.unit);return true;}
            List<Game.Action> route=destinations.get(p);if(route!=null){walk(route);return true;}Game.Action gate=Routes.portal(game,selected);if(gate!=null&&p.equals(gate.to))perform(gate);return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }
}
