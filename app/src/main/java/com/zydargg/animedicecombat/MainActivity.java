package com.zydargg.animedicecombat;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.*;
import android.animation.*;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    int hp1=10,hp2=10,turn=0,mode=1;
    final Random random=new Random();
    final Handler handler=new Handler();
    LinearLayout root;
    TextView status;
    Button rollButton;
    DiceView die;
    FighterView fighter1,fighter2;
    HeartBar hearts1,hearts2;
    TextToSpeech voice;
    boolean waiting=false,finished=false,ambient=true;
    final int BG=0xFF090D18, PANEL=0xFF111A2A, TEXT=0xFFE8EAF2, MUTED=0xFF8994A8;
    final Runnable bellLoop=new Runnable(){public void run(){if(ambient){playBell();handler.postDelayed(this,3400);}}};

    public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        voice=new TextToSpeech(this,s->{if(s==TextToSpeech.SUCCESS)voice.setLanguage(Locale.US);});
        menu();
    }
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;
    }
    TextView label(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setGravity(Gravity.CENTER);t.setPadding(4,4,4,4);return t;
    }
    Button button(String s){
        Button b=new Button(this);b.setText(s);b.setTextColor(0xFFF1F4FA);b.setTextSize(15);
        b.setAllCaps(false);b.setBackground(shape(0xFF26344B,18));return b;
    }
    void base(String title){
        root=new LinearLayout(this);root.setOrientation(1);root.setGravity(Gravity.CENTER);
        root.setPadding(12,8,12,10);root.setBackgroundColor(BG);setContentView(root);
        TextView heading=label(title,19,0xFFD6D9E5);heading.setTypeface(Typeface.create("sans-serif-condensed",Typeface.BOLD));
        root.addView(heading,new LinearLayout.LayoutParams(-1,42));
    }
    void menu(){
        ambient=false;handler.removeCallbacks(bellLoop);
        base("D I C E   C O M B A T");
        root.addView(label("DOS GUERREROS  /  UN DESTINO",13,MUTED));
        TextView emblem=label("⚔",70,0xFF657C9F);root.addView(emblem,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(label("Elegí tu combate",20,TEXT));
        Button solo=button("UN JUGADOR  ·  VS CPU");
        root.addView(solo,new LinearLayout.LayoutParams(-1,58));solo.setOnClickListener(v->{mode=1;start();});
        Button duo=button("DOS JUGADORES");
        LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,58);dp.topMargin=10;root.addView(duo,dp);
        duo.setOnClickListener(v->{mode=2;start();});
        root.addView(label("10 corazones  ·  Dado de seis caras",12,MUTED));
    }
    void start(){
        hp1=hp2=10;turn=0;waiting=false;finished=false;
        ambient=true;handler.removeCallbacks(bellLoop);handler.postDelayed(bellLoop,900);
        battle();
    }
    void battle(){
        base("ARENA  /  COMBATE");
        root.setBackground(new PixelArena());
        LinearLayout fighters=new LinearLayout(this);fighters.setOrientation(0);
        fighters.setGravity(Gravity.CENTER);root.addView(fighters,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout left=new LinearLayout(this);left.setOrientation(1);left.setGravity(Gravity.CENTER);
        LinearLayout right=new LinearLayout(this);right.setOrientation(1);right.setGravity(Gravity.CENTER);
        fighters.addView(left,new LinearLayout.LayoutParams(0,-1,1));
        fighters.addView(right,new LinearLayout.LayoutParams(0,-1,1));
        fighter1=new FighterView(this,0);fighter2=new FighterView(this,1);
        left.addView(label("SHINOBI",13,0xFF8CA7D1));
        left.addView(fighter1,new LinearLayout.LayoutParams(-1,0,1));
        hearts1=new HeartBar(this);left.addView(hearts1,new LinearLayout.LayoutParams(-1,34));
        right.addView(label("SAIYAN ERRANTE",13,0xFFE6A66F));
        right.addView(fighter2,new LinearLayout.LayoutParams(-1,0,1));
        hearts2=new HeartBar(this);right.addView(hearts2,new LinearLayout.LayoutParams(-1,34));
        die=new DiceView(this);LinearLayout.LayoutParams diceP=new LinearLayout.LayoutParams(-1,88);
        diceP.topMargin=3;root.addView(die,diceP);
        status=label("TU TURNO  ·  LANZÁ EL DADO",13,TEXT);root.addView(status,new LinearLayout.LayoutParams(-1,34));
        rollButton=button("LANZAR DADO");rollButton.setBackground(shape(0xFF344F76,18));
        root.addView(rollButton,new LinearLayout.LayoutParams(-1,54));rollButton.setOnClickListener(v->roll(false));
        Button back=button("SALIR DE LA ARENA");root.addView(back,new LinearLayout.LayoutParams(-1,42));
        back.setTextSize(12);back.setTextColor(MUTED);
        back.setOnClickListener(v->{handler.removeCallbacksAndMessages(null);ambient=false;menu();});
        refreshHearts();updateTurn();
    }
    void updateTurn(){
        if(rollButton==null)return;
        if(mode==1){rollButton.setText(turn%2==0?"LANZAR DADO":"CPU PREPARANDO ATAQUE");rollButton.setBackground(shape(0xFF344F76,18));}
        else if(turn%2==0){rollButton.setText("JUGADOR 1  ·  LANZAR");rollButton.setBackground(shape(0xFF285B83,18));}
        else{rollButton.setText("JUGADOR 2  ·  LANZAR");rollButton.setBackground(shape(0xFF85502F,18));}
    }
    void refreshHearts(){if(hearts1!=null)hearts1.setHp(hp1);if(hearts2!=null)hearts2.setHp(hp2);}
    void roll(boolean cpu){
        if(waiting||finished||hp1<=0||hp2<=0)return;
        waiting=true;if(rollButton!=null){rollButton.setEnabled(false);rollButton.setAlpha(.55f);}
        final int value=1+random.nextInt(6);
        die.setFace(0);die.setTranslationY(-330);die.setRotation(-18);die.setScaleX(.72f);die.setScaleY(.72f);
        die.animate().translationY(0).rotationBy(738).scaleX(1f).scaleY(1f).setDuration(720)
            .setInterpolator(new android.view.animation.BounceInterpolator()).withEndAction(()->die.setFace(value)).start();
        status.setText(cpu?"LA CPU LANZA...":"EL DADO ESTÁ EN EL AIRE...");
        handler.postDelayed(()->{
            if(turn%2==0){hp2=Math.max(0,hp2-value);status.setText("DADO: "+value+"  ·  -"+value+" HP");fighter2.hit();}
            else{hp1=Math.max(0,hp1-value);status.setText("DADO: "+value+"  ·  -"+value+" HP");fighter1.hit();}
            refreshHearts();shout();playHitTone();
            if(hp1==0||hp2==0){
                finished=true;
                String winner=hp1>0?(mode==1?"VICTORIA":"GANA JUGADOR 1"):(mode==1?"GANA LA CPU":"GANA JUGADOR 2");
                handler.postDelayed(()->new AlertDialog.Builder(this).setTitle(winner)
                    .setMessage("La arena tiene un nuevo campeón.")
                    .setCancelable(false).setPositiveButton("REVANCHA",(d,w)->start())
                    .setNegativeButton("MENÚ",(d,w)->menu()).show(),1300);
            }else{
                handler.postDelayed(()->{
                    turn++;waiting=false;updateTurn();
                    if(mode==1&&turn%2==1){status.setText("TURNO DE LA CPU");handler.postDelayed(()->roll(true),250);}
                    else{status.setText(mode==1?"TU TURNO":"TURNO DEL JUGADOR "+(turn%2==0?"1":"2"));
                        rollButton.setEnabled(true);rollButton.setAlpha(1f);}
                },1300);
            }
        },720);
    }
    void shout(){try{if(voice!=null)voice.speak("Aagh!",TextToSpeech.QUEUE_FLUSH,null,"hit-cry");}catch(Exception ignored){}}
    void playBell(){
        new Thread(()->{
            AudioTrack track=null;
            try{
                int rate=22050,len=rate*1;
                short[] pcm=new short[len];
                double f=523.25+random.nextInt(4)*65.4;
                for(int i=0;i<len;i++){
                    double t=(double)i/rate,env=Math.exp(-3.8*t)*(1-Math.exp(-65*t));
                    double bell=Math.sin(2*Math.PI*f*t)+.38*Math.sin(2*Math.PI*f*2.71*t)+.16*Math.sin(2*Math.PI*f*4.16*t);
                    pcm[i]=(short)(bell*env*2100);
                }
                track=new AudioTrack(AudioManager.STREAM_MUSIC,rate,AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,pcm.length*2,AudioTrack.MODE_STATIC);
                track.write(pcm,0,pcm.length);track.play();Thread.sleep(1050);
            }catch(Exception ignored){}finally{if(track!=null){try{track.release();}catch(Exception ignored){}}}
        }).start();
    }
    void playHitTone(){
        new Thread(()->{
            AudioTrack track=null;
            try{
                int rate=22050,len=rate/5;short[] pcm=new short[len];
                for(int i=0;i<len;i++){double t=(double)i/rate;pcm[i]=(short)(Math.sin(2*Math.PI*(150-90*t)*t)*Math.exp(-12*t)*4200);}
                track=new AudioTrack(AudioManager.STREAM_MUSIC,rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,len*2,AudioTrack.MODE_STATIC);
                track.write(pcm,0,len);track.play();Thread.sleep(240);
            }catch(Exception ignored){}finally{if(track!=null)track.release();}
        }).start();
    }
    @Override protected void onDestroy(){ambient=false;handler.removeCallbacksAndMessages(null);if(voice!=null){voice.stop();voice.shutdown();}super.onDestroy();}


    // Hand-built pixel-art stage: moon, pagoda, torii, lanterns, petals and tiled floor.
    class PixelArena extends android.graphics.drawable.Drawable {
        final Paint q=new Paint();
        void rect(Canvas c,int color,float l,float t,float r,float b){q.setColor(color);q.setStyle(Paint.Style.FILL);c.drawRect(l,t,r,b,q);}
        void poly(Canvas c,int color,float... a){Path p=new Path();p.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)p.lineTo(a[i],a[i+1]);p.close();q.setColor(color);c.drawPath(p,q);}
        @Override public void draw(Canvas c){
            android.graphics.Rect b=getBounds();float w=b.width(),h=b.height();c.save();c.scale(w/360f,h/760f);q.setAntiAlias(false);
            rect(c,0xFF090B19,0,0,360,760);
            rect(c,0xFF322B59,224,72,302,150);rect(c,0xFF75618C,238,60,292,166);
            rect(c,0xFFB8A5BD,248,76,280,142);rect(c,0xFF82739D,232,94,300,154);
            rect(c,0xFF1A1734,0,88,92,118);rect(c,0xFF241A43,22,70,112,101);
            rect(c,0xFF21183D,270,174,360,207);rect(c,0xFF2B1B48,302,150,360,184);
            poly(c,0xFF17162D,102,278,180,210,258,278,238,286,122,286);
            rect(c,0xFF17162D,128,278,232,380);
            poly(c,0xFF302044,94,286,180,250,266,286,251,295,109,295);
            rect(c,0xFF241A38,143,298,217,380);
            for(int y=315;y<370;y+=20)for(int x=151;x<210;x+=18)rect(c,0xFF72506A,x,y,x+8,y+9);
            rect(c,0xFF5B263E,38,340,47,490);rect(c,0xFF5B263E,93,340,102,490);
            rect(c,0xFF7B304A,25,328,110,342);rect(c,0xFF7B304A,31,316,104,327);
            rect(c,0xFF5B263E,252,364,260,490);rect(c,0xFF5B263E,318,364,326,490);
            rect(c,0xFF7B304A,241,352,337,366);rect(c,0xFF7B304A,249,340,329,351);
            rect(c,0xFF3D3049,12,470,52,540);rect(c,0xFFFFB65E,20,480,44,525);
            rect(c,0xFFFFE3A0,25,485,39,519);rect(c,0xFF3D3049,308,470,348,540);
            rect(c,0xFFFFB65E,316,480,340,525);rect(c,0xFFFFE3A0,321,485,335,519);
            int[][] petals={{12,90},{48,182},{86,128},{124,194},{285,110},{330,246},{22,268},{300,300},{160,88},{342,410},{68,410},{276,460}};
            for(int[] a:petals){rect(c,0xFF9B4F83,a[0],a[1],a[0]+7,a[1]+5);rect(c,0xFFE18AB8,a[0]+2,a[1]-3,a[0]+6,a[1]+2);}
            poly(c,0xFF17192B,0,520,360,520,360,760,0,760);
            for(int y=545;y<760;y+=28){rect(c,0xFF35304A,0,y,360,y+2);}
            for(int x=0;x<360;x+=45)rect(c,0xFF35304A,x,520,x+2,760);
            poly(c,0xFF28253C,0,585,360,585,360,602,0,602);
            rect(c,0xFF060913,0,516,360,523);
            c.restore();
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(android.graphics.ColorFilter f){}
        @Override public int getOpacity(){return android.graphics.PixelFormat.OPAQUE;}
    }
    class HeartBar extends View{
        Paint p=new Paint();int hp=10;
        HeartBar(Activity a){super(a);}
        void setHp(int n){hp=n;invalidate();}
        protected void onDraw(Canvas c){
            super.onDraw(c);float unit=Math.min(getWidth()/80f,2.5f),gap=unit*.9f;
            float total=10*(unit*7+gap)-gap,x=(getWidth()-total)/2f,y=(getHeight()-unit*5)/2f;
            int[][] pix={{0,1,1,0,1,1,0},{1,1,1,1,1,1,1},{1,1,1,1,1,1,1},{0,1,1,1,1,1,0},{0,0,1,1,1,0,0}};
            for(int k=0;k<10;k++)for(int r=0;r<5;r++)for(int col=0;col<7;col++)if(pix[r][col]==1){
                float px=x+k*(unit*7+gap)+col*unit, py=y+r*unit;
                p.setColor(0xFF05070C);
                c.drawRect(px-.55f,py-.55f,px+unit+.55f,py+unit+.55f,p);
                p.setColor(k<hp?0xFFFF536B:0xFF303A4B);
                c.drawRect(px+.35f,py+.35f,px+unit-.35f,py+unit-.35f,p);
                if(k<hp && r==1 && (col==1||col==5)){
                    p.setColor(0xFFFFA0A9);
                    c.drawRect(px+.7f,py+.7f,px+unit*.48f,py+unit*.48f,p);
                }
            }
        }
    }
    class DiceView extends View{
        Paint p=new Paint();int face=0;
        DiceView(Activity a){super(a);}
        void setFace(int n){face=n;invalidate();}
        protected void onDraw(Canvas c){
            super.onDraw(c);float s=Math.min(getHeight()-12,70),x=(getWidth()-s)/2,y=(getHeight()-s)/2;
            p.setColor(0xFF27364C);c.drawRoundRect(x+3,y+5,x+s+3,y+s+5,13,13,p);
            p.setColor(0xFFE5E8EF);c.drawRoundRect(x,y,x+s,y+s,13,13,p);
            p.setColor(0xFF172238);
            float a=s*.27f,b=s*.5f,d=s*.73f,r=s*.065f;
            if(face==0){c.drawCircle(b,b+y,r*1.1f,p);return;}
            if(face==1||face==3||face==5)c.drawCircle(x+b,y+b,r,p);
            if(face>=2){c.drawCircle(x+a,y+a,r,p);c.drawCircle(x+d,y+d,r,p);}
            if(face>=4){c.drawCircle(x+d,y+a,r,p);c.drawCircle(x+a,y+d,r,p);}
            if(face==6){c.drawCircle(x+a,y+b,r,p);c.drawCircle(x+d,y+b,r,p);}
        }
    }
    class FighterView extends View{
        Paint p=new Paint();int type;float hitX=0,hitAngle=0;boolean flashing=false;
        FighterView(Activity a,int t){super(a);type=t;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void hit(){
            flashing=true;ValueAnimator anim=ValueAnimator.ofFloat(0,1);anim.setDuration(1500);
            anim.addUpdateListener(v->{float t=(Float)v.getAnimatedValue();hitX=(float)Math.sin(t*40*Math.PI)*(1-t)*15;
                hitAngle=(float)Math.sin(t*25*Math.PI)*(1-t)*8;invalidate();});
            anim.addListener(new AnimatorListenerAdapter(){public void onAnimationEnd(Animator a){hitX=hitAngle=0;flashing=false;invalidate();}});
            anim.start();
        }
        void poly(Canvas c,int color,float... xy){
            Path path=new Path();path.moveTo(xy[0],xy[1]);for(int i=2;i<xy.length;i+=2)path.lineTo(xy[i],xy[i+1]);
            path.close();
            p.setStyle(Paint.Style.STROKE);p.setStrokeJoin(Paint.Join.MITER);p.setStrokeWidth(7);p.setColor(0xFF05070B);c.drawPath(path,p);
            p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawPath(path,p);
        }
        void line(Canvas c,int color,float sw,float... xy){
            p.setStrokeCap(Paint.Cap.SQUARE);p.setStrokeJoin(Paint.Join.MITER);
            p.setColor(0xFF05070B);p.setStrokeWidth(sw+7);c.drawLine(xy[0],xy[1],xy[2],xy[3],p);
            p.setColor(color);p.setStrokeWidth(sw);c.drawLine(xy[0],xy[1],xy[2],xy[3],p);
        }
        void oval(Canvas c,int color,float l,float t,float r,float b){
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(6);p.setColor(0xFF05070B);c.drawOval(l,t,r,b,p);
            p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawOval(l+2,t+2,r-2,b-2,p);
        }
        protected void onDraw(Canvas c){
            super.onDraw(c);p.setAntiAlias(false);p.setFilterBitmap(false);float sx=getWidth()/200f,sy=getHeight()/300f;
            c.save();c.translate(hitX,0);c.rotate(hitAngle,getWidth()/2f,getHeight()/2f);c.scale(sx,sy);
            // Pixel-art arena floor and chunky ground marks
            p.setColor(0xFF101A2A);p.setStyle(Paint.Style.FILL);
            c.drawRect(30,278,170,283,p);c.drawRect(45,284,155,288,p);
            p.setColor(0xFF26364D);c.drawRect(24,273,42,277,p);c.drawRect(158,273,176,277,p);
            p.setColor(0xFF05070B);c.drawRect(28,277,172,280,p);
            p.setStyle(Paint.Style.FILL);
            if(type==0)drawShinobi(c);else drawWarrior(c);
            if(flashing){p.setColor(0x66FF304D);c.drawCircle(100,143,108,p);
                p.setColor(Color.WHITE);p.setTextSize(19);p.setTypeface(Typeface.create("sans-serif-black",1));c.drawText("AAGH!",61,28,p);}
            c.restore();
        }
        void drawShinobi(Canvas c){
            // shadow, legs and wrapped boots
            oval(c,0x553E5B7B,34,267,168,289);
            line(c,0xFF151D2B,28,83,203,48,252);line(c,0xFF151D2B,28,119,202,155,250);
            line(c,0xFF354A68,17,48,252,28,266);line(c,0xFF354A68,17,155,250,176,264);
            // torso and armor
            poly(c,0xFF1C2B42,61,111,139,111,151,197,105,222,47,195);
            poly(c,0xFF344B6B,61,115,98,128,84,190,48,183);
            poly(c,0xFF182235,101,128,139,115,153,183,111,198);
            line(c,0xFF91A9C5,5,67,140,130,181);
            // arms in fighting guard
            line(c,0xFF172236,23,65,129,28,162);line(c,0xFF344A68,13,28,162,17,143);
            oval(c,0xFFB98268,5,132,29,154);
            line(c,0xFF172236,23,137,128,165,108);line(c,0xFF344A68,13,165,108,182,91);
            oval(c,0xFFB98268,171,78,193,101);
            // head, hair, mask and headband
            oval(c,0xFFB98268,69,42,133,113);
            poly(c,0xFF101827,61,69,56,37,74,43,86,16,98,38,118,10,120,45,145,32,134,82,123,68,108,81,95,59,80,82);
            poly(c,0xFF243A56,62,51,138,49,132,65,62,65);
            line(c,0xFF7DA2C8,4,64,59,137,55);
            poly(c,0xFF111A2A,68,78,133,78,126,100,99,109,74,99);
            line(c,0xFFE1E8F2,3,77,77,88,80);line(c,0xFFE1E8F2,3,112,80,124,76);
            // kunai held out to the side
            line(c,0xFFB9C7D9,4,184,90,199,56);poly(c,0xFF9EADC0,191,58,199,39,204,61);
            // sash
            line(c,0xFF8D3449,8,58,181,129,189);
        }
        void drawWarrior(Canvas c){
            oval(c,0x554B3427,34,267,168,289);
            // bent legs and boots
            line(c,0xFF6B3429,29,83,203,49,251);line(c,0xFF6B3429,29,119,202,158,250);
            line(c,0xFF263C58,18,49,251,27,266);line(c,0xFF263C58,18,158,250,178,265);
            // orange gi torso
            poly(c,0xFFB85B2C,61,111,139,111,151,197,104,220,47,195);
            poly(c,0xFFE18B45,61,114,99,126,84,191,48,184);
            poly(c,0xFF9D452B,101,126,139,115,153,184,111,198);
            poly(c,0xFF233D5B,62,174,140,175,144,190,57,192);
            line(c,0xFFF1D8B0,4,99,130,83,183);
            // arms, dark wrist wraps and fists
            line(c,0xFFB85B2C,22,65,128,28,162);line(c,0xFFEDAA68,12,28,162,16,144);
            oval(c,0xFFE9B58E,5,132,28,155);line(c,0xFF243A56,8,14,151,29,158);
            line(c,0xFFB85B2C,22,137,128,166,108);line(c,0xFFEDAA68,12,166,108,184,91);
            oval(c,0xFFE9B58E,174,77,196,101);line(c,0xFF243A56,8,167,102,184,91);
            // face and dramatic golden hair
            oval(c,0xFFE9B58E,69,42,133,113);
            poly(c,0xFFB97826,59,74,52,40,71,45,67,12,89,34,100,2,108,34,132,7,126,43,151,28,137,78,119,66,105,82,91,62,79,83);
            poly(c,0xFF55352C,65,80,136,80,127,101,101,108,74,99);
            line(c,0xFF392C2A,3,77,77,89,80);line(c,0xFF392C2A,3,112,80,124,76);
            // energy aura streaks
            line(c,0xFFD58B48,3,30,119,17,94);line(c,0xFFD58B48,3,171,133,191,111);
            // wrist and ankle details
            line(c,0xFF263C58,7,48,248,69,252);line(c,0xFF263C58,7,147,249,168,254);
        }
    }
}
