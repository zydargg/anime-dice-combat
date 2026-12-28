package com.zydargg.animedicecombat;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.animation.ValueAnimator;
import android.speech.tts.TextToSpeech;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    int hp1=10,hp2=10,turn=0,mode=1;
    final Random random=new Random();
    LinearLayout root;
    TextView status,leftHp,rightHp,die;
    Button rollButton;
    Handler handler=new Handler();
    boolean waiting=false,finished=false;
    final int dark=Color.rgb(22,18,38), pink=Color.rgb(255,125,185);
    int hair1,hair2,outfit1,outfit2,skin1,skin2;
    AnimeFighterView fighter1View,fighter2View;
    TextToSpeech voice;

    public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(dark);
        getWindow().setNavigationBarColor(dark);
        voice=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS)voice.setLanguage(Locale.US);});
        menu();
    }
    GradientDrawable bg(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    TextView txt(String s,int size,int color){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size);
        t.setTextColor(color); t.setGravity(Gravity.CENTER); t.setPadding(5,7,5,7); return t;
    }
    Button btn(String s,int color){
        Button b=new Button(this); b.setText(s); b.setTextColor(Color.WHITE);
        b.setTextSize(16); b.setAllCaps(false); b.setBackground(bg(color,24)); return b;
    }
    void base(String title){
        root=new LinearLayout(this); root.setOrientation(1); root.setGravity(Gravity.CENTER);
        root.setPadding(14,12,14,12);
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,
            new int[]{Color.rgb(28,20,48),Color.rgb(78,35,75),Color.rgb(22,18,38)}));
        setContentView(root);
        root.addView(txt("🌸 "+title+" 🌸",24,Color.WHITE));
    }
    void menu(){
        base("ANIME DICE COMBAT");
        root.addView(txt("DOS DESTINOS. UN DADO. UNA BATALLA.",13,0xFFFFC9E4));
        root.addView(txt("Elegí cómo querés combatir",18,Color.WHITE));
        Button solo=btn("⚔  Un jugador vs CPU",0xFF9C477F);
        root.addView(solo,new LinearLayout.LayoutParams(-1,-2));
        solo.setOnClickListener(v->{mode=1;start();});
        Button duo=btn("⚔  Dos jugadores",0xFF315FA8);
        root.addView(duo,new LinearLayout.LayoutParams(-1,-2));
        duo.setOnClickListener(v->{mode=2;start();});
        root.addView(txt("10 HP por luchador · Daño aleatorio de 1 a 6",14,0xFFE8D8EA));
    }
    int randomColor(){return Color.rgb(70+random.nextInt(186),55+random.nextInt(180),80+random.nextInt(170));}
    void start(){
        hp1=hp2=10;turn=0;waiting=false;finished=false;
        hair1=randomColor();hair2=randomColor();
        outfit1=randomColor();outfit2=randomColor();
        skin1=0xFFFFD7BD;skin2=0xFFEFC09F;
        battle();
    }
    void battle(){
        base("ARENA DE COMBATE");
        root.addView(txt("✿       🌸       ✿       🌸       ✿",20,pink));
        LinearLayout row=new LinearLayout(this); row.setOrientation(0); row.setGravity(Gravity.CENTER);
        root.addView(row,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout a=new LinearLayout(this);a.setOrientation(1);a.setGravity(Gravity.CENTER);
        a.setPadding(4,6,4,6);a.setBackground(bg(0x554D2B59,20));
        LinearLayout b=new LinearLayout(this);b.setOrientation(1);b.setGravity(Gravity.CENTER);
        b.setPadding(4,6,4,6);b.setBackground(bg(0x554D2B59,20));
        row.addView(a,new LinearLayout.LayoutParams(0,-1,1));
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-1,1);bp.leftMargin=8;row.addView(b,bp);
        leftHp=txt("❤️ 10 / 10 HP",17,0xFFFFC0D9);a.addView(leftHp);
        fighter1View=new AnimeFighterView(this,hair1,outfit1,skin1,0);
        a.addView(fighter1View,new LinearLayout.LayoutParams(-1,0,1));
        rightHp=txt("❤️ 10 / 10 HP",17,0xFFFFC0D9);b.addView(rightHp);
        fighter2View=new AnimeFighterView(this,hair2,outfit2,skin2,1);
        b.addView(fighter2View,new LinearLayout.LayoutParams(-1,0,1));
        die=txt("🎲  ?",38,Color.WHITE);root.addView(die);
        status=txt("Tu turno: tirá el dado",16,Color.WHITE);root.addView(status);
        rollButton=btn("🎲  TIRAR EL DADO",0xFFB13F83);
        root.addView(rollButton,new LinearLayout.LayoutParams(-1,-2));
        rollButton.setOnClickListener(v->roll(false));
        Button back=btn("Volver al menú",0xFF51445F);
        root.addView(back,new LinearLayout.LayoutParams(-1,-2));
        back.setOnClickListener(v->{handler.removeCallbacksAndMessages(null);menu();});
        updateTurnButton();
    }
    void updateTurnButton(){
        if(rollButton==null)return;
        if(mode==1){
            rollButton.setBackground(bg(0xFFB13F83,24));
            rollButton.setText("🎲  TIRAR EL DADO");
        }else if(turn%2==0){
            rollButton.setBackground(bg(0xFF2676C8,24));
            rollButton.setText("🔵  JUGADOR 1 · TIRAR");
        }else{
            rollButton.setBackground(bg(0xFFE07832,24));
            rollButton.setText("🟠  JUGADOR 2 · TIRAR");
        }
    }
    void roll(boolean cpu){
        if(waiting||finished||hp1<=0||hp2<=0)return;
        waiting=true;rollButton.setEnabled(false);rollButton.setAlpha(0.65f);
        int n=1+random.nextInt(6);
        die.setText("🎲  "+n);
        die.setRotation(0);die.setScaleX(1f);die.setScaleY(1f);
        die.animate().rotationBy(720).scaleX(1.3f).scaleY(1.3f).setDuration(650)
            .withEndAction(()->die.animate().scaleX(1f).scaleY(1f).setDuration(180).start()).start();
        playRandomMidi();
        if(turn%2==0){
            hp2=Math.max(0,hp2-n);status.setText("¡Impacto! El pirata pierde "+n+" HP");
            if(fighter2View!=null)fighter2View.playHitAnimation();
        }else{
            hp1=Math.max(0,hp1-n);status.setText("¡Impacto! El ninja pierde "+n+" HP");
            if(fighter1View!=null)fighter1View.playHitAnimation();
        }
        shout();
        leftHp.setText("❤️ "+hp1+" / 10 HP");
        rightHp.setText("❤️ "+hp2+" / 10 HP");
        turn++;
        if(hp1==0||hp2==0){
            finished=true;
            String winner=hp1>0?"¡Jugador 1 gana!":"¡Jugador 2 gana!";
            if(mode==1)winner=hp1>0?"¡GANASTE!":"¡GANÓ LA CPU!";
            String message=winner+"\n\nLa batalla terminó.";
            handler.postDelayed(()->new AlertDialog.Builder(this).setTitle("🏆 VICTORIA")
                .setMessage(message).setCancelable(false)
                .setPositiveButton("Otra batalla",(d,w)->start())
                .setNegativeButton("Menú",(d,w)->menu()).show(),1600);
            return;
        }
        if(mode==1&&turn%2==1){
            rollButton.setText("🤖  TURNO DE LA CPU…");
            status.setText("La CPU está preparando su ataque…");
            handler.postDelayed(()->{waiting=false;roll(true);},1500);
        }else{
            status.setText(mode==1?"Tu turno: prepará el dado":"Turno del jugador "+(turn%2==0?"1":"2"));
            handler.postDelayed(()->{
                waiting=false;rollButton.setEnabled(true);rollButton.setAlpha(1f);updateTurnButton();
            },1500);
        }
    }
    void shout(){
        try{if(voice!=null)voice.speak("Aagh!",TextToSpeech.QUEUE_FLUSH,null,"hit-cry");}catch(Exception ignored){}
    }
    void playRandomMidi(){
        new Thread(()->{
            try{
                int sampleRate=22050;
                int[] notes={392,440,494,523,587,659,698,784,880};
                int count=3+random.nextInt(3), duration=105;
                short[] samples=new short[sampleRate*duration/1000];
                AudioTrack track=new AudioTrack(AudioManager.STREAM_MUSIC,sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,
                    samples.length*2,AudioTrack.MODE_STREAM);
                track.play();
                for(int j=0;j<count;j++){
                    double f=notes[random.nextInt(notes.length)];
                    for(int i=0;i<samples.length;i++){
                        double envelope=Math.min(1.0,i/180.0)*Math.min(1.0,(samples.length-i)/350.0);
                        samples[i]=(short)(Math.sin(2*Math.PI*f*i/sampleRate)*envelope*4500);
                    }
                    track.write(samples,0,samples.length);
                }
                track.stop();track.release();
            }catch(Exception ignored){}
        }).start();
    }
    class AnimeFighterView extends View{
        Paint p=new Paint(3);int hair,clothes,skin,variant;
        AnimeFighterView(Activity c,int h,int o,int s,int v){super(c);hair=h;clothes=o;skin=s;variant=v;}
        boolean beingHit=false;
        void playHitAnimation(){
            beingHit=true;invalidate();
            ValueAnimator shake=ValueAnimator.ofFloat(0f,1f);shake.setDuration(1500);
            shake.addUpdateListener(a->{float t=(Float)a.getAnimatedValue();
                setTranslationX((float)Math.sin(t*38*Math.PI)*(1-t)*13);
                setRotation((float)Math.sin(t*24*Math.PI)*(1-t)*7);
                invalidate();});
            shake.addListener(new android.animation.AnimatorListenerAdapter(){
                public void onAnimationEnd(android.animation.Animator a){setTranslationX(0);setRotation(0);beingHit=false;invalidate();}
            });shake.start();
        }
        void fill(Canvas c,int color,float l,float t,float r,float b,float radius){
            p.setColor(color);p.setStyle(Paint.Style.FILL);c.drawRoundRect(l,t,r,b,radius,radius,p);
        }
        protected void onDraw(Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight();c.save();c.scale(w/180f,h/260f);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x223A183D);c.drawCircle(90,236,68,p);
            // shoulders and torso
            fill(c,clothes,37,157,143,253,24);
            fill(c,Color.WHITE,77,159,103,220,5);
            // neck and face
            fill(c,skin,77,126,103,166,10);
            p.setColor(skin);c.drawOval(49,37,131,151,p);
            // ears
            c.drawCircle(49,101,10,p);c.drawCircle(131,101,10,p);
            // hair silhouette and fringe
            p.setColor(hair);Path hairPath=new Path();
            hairPath.moveTo(47,91);hairPath.cubicTo(36,20,55,7,91,10);
            hairPath.cubicTo(137,4,151,42,132,100);
            hairPath.lineTo(119,69);hairPath.lineTo(105,91);hairPath.lineTo(92,66);
            hairPath.lineTo(76,93);hairPath.lineTo(62,72);hairPath.close();c.drawPath(hairPath,p);
            // eyes
            p.setColor(Color.WHITE);c.drawOval(61,91,83,111,p);c.drawOval(97,91,119,111,p);
            p.setColor(0xFF29233C);c.drawOval(69,94,79,110,p);c.drawOval(101,94,111,110,p);
            p.setColor(Color.WHITE);c.drawCircle(73,98,3,p);c.drawCircle(105,98,3,p);
            p.setColor(0xFF9D526B);p.setStrokeWidth(2);c.drawLine(83,125,97,125,p);
            // bangs details
            p.setColor(hair);p.setStrokeWidth(7);p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(59,56,77,83,p);c.drawLine(91,48,91,78,p);c.drawLine(121,53,106,82,p);
            // Distinct ninja and pirate designs
            if(variant==0){
                fill(c,0xFF25243B,48,69,132,82,5);
                p.setColor(0xFFFFD66E);c.drawCircle(126,75,7,p);
                fill(c,0xFF25243B,55,116,125,145,8);
                p.setColor(0xFFB9D8FF);p.setStrokeWidth(3);c.drawLine(63,132,117,132,p);
            }else{
                fill(c,0xFFB52F49,49,68,131,83,6);
                p.setColor(0xFF30243B);Path hat=new Path();hat.moveTo(38,48);hat.quadTo(48,8,90,19);hat.quadTo(130,1,145,48);hat.quadTo(112,39,90,49);hat.quadTo(62,38,38,48);hat.close();c.drawPath(hat,p);
                p.setColor(0xFFFFD66E);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawArc(50,22,130,54,5,170,false,p);p.setStyle(Paint.Style.FILL);
                fill(c,0xFF24202D,94,88,121,113,8);
                p.setColor(0xFF24202D);p.setStrokeWidth(3);c.drawLine(92,94,120,94,p);
                p.setColor(0xFFFFD66E);c.drawCircle(90,185,9,p);
            }
            if(beingHit){p.setColor(0x55FF243F);c.drawOval(35,20,145,255,p);p.setColor(Color.WHITE);p.setTextSize(23);p.setTypeface(Typeface.create("sans-serif-black",Typeface.BOLD));c.drawText("AAGH!",54,28,p);}
            // belt and emblem
            fill(c,0xFF33243D,38,210,142,220,5);
            p.setColor(0xFFFFD66E);c.drawCircle(90,185,9,p);
            p.setColor(0xFFFFF0C8);c.drawCircle(90,185,4,p);
            c.restore();
        }
        Paint paintWhite(){Paint q=new Paint(3);q.setColor(Color.WHITE);return q;}
    }
}