package com.zydargg.animedicecombat;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.graphics.*;
import android.view.*;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import java.util.Random;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(Color.rgb(12,18,35));getWindow().setNavigationBarColor(Color.rgb(12,18,35));setContentView(new Game());}
    class Game extends View {
        final int W=360,H=640;
        final Handler handler=new Handler();
        final Random random=new Random();
        final Paint p=new Paint();
        final float[][] platforms={{0,530,360,18},{28,440,112,12},{151,355,100,12},{38,270,104,12},{172,190,104,12},{258,130,92,12}};
        final float[][] coinStart={{80,412},{188,327},{91,242},{218,162},{306,101},{35,494},{244,404},{154,300}};
        boolean[] coins=new boolean[8];
        float px=20,py=496,vx=0,vy=0;
        boolean left,right,jumpHeld,onGround=false;
        int collected=0,mode=0,die=0;
        long last=0,rollAt=0;
        float dieSpin=0;
        volatile boolean musicRunning=true;
        AudioTrack musicTrack;
        Thread musicThread;
        String message="¡Juntá las 8 monedas y encontrá al mago!";
        float scale=1,ox=0,oy=0;
        Game(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);setFocusable(true);startMusic();}
        void startMusic(){
            final int rate=22050;
            final float[] notes={523.25f,659.25f,783.99f,659.25f,587.33f,698.46f,880.00f,698.46f,523.25f,659.25f,783.99f,1046.50f,880.00f,783.99f,659.25f,587.33f};
            final int noteSamples=(int)(rate*0.48f);
            final short[] melody=new short[noteSamples*notes.length];
            int at=0;
            for(float freq:notes){
                for(int i=0;i<noteSamples;i++){
                    double t=i/(double)rate;
                    double envelope=Math.exp(-4.2*t)*Math.min(1.0,t/0.012);
                    double wave=Math.sin(2*Math.PI*freq*t)+0.27*Math.sin(2*Math.PI*freq*2.01*t)+0.10*Math.sin(2*Math.PI*freq*3.9*t);
                    melody[at++]=(short)(Math.max(-1,Math.min(1,wave*envelope*0.04))*32767);
                }
            }
            int min=AudioTrack.getMinBufferSize(rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
            musicTrack=new AudioTrack(AudioManager.STREAM_MUSIC,rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(min,8192),AudioTrack.MODE_STREAM);
            musicThread=new Thread(()->{
                try{
                    musicTrack.play();
                    while(musicRunning) musicTrack.write(melody,0,melody.length);
                }catch(Exception ignored){}
            },"bell-melody");
            musicThread.start();
        }
        @Override protected void onDetachedFromWindow(){
            musicRunning=false;
            try{if(musicTrack!=null){musicTrack.pause();musicTrack.flush();musicTrack.release();}}catch(Exception ignored){}
            super.onDetachedFromWindow();
        }
        void reset(){px=20;py=496;vx=vy=0;collected=0;coins=new boolean[8];mode=0;die=0;message="¡Juntá las 8 monedas y encontrá al mago!";last=0;invalidate();}
        void color(int c){p.setColor(c);p.setStyle(Paint.Style.FILL);p.setStrokeWidth(1);p.setTypeface(Typeface.create("monospace",Typeface.BOLD));}
        void rect(Canvas c,float x,float y,float w,float h,int col){color(col);c.drawRect(x,y,x+w,y+h,p);}
        void text(Canvas c,String s,float x,float y,int size,int col){color(col);p.setTextSize(size);p.setTextAlign(Paint.Align.LEFT);c.drawText(s,x,y,p);}
        void centered(Canvas c,String s,float x,float y,int size,int col){color(col);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}
        @Override protected void onDraw(Canvas real){
            super.onDraw(real);float sx=getWidth()/(float)W,sy=getHeight()/(float)H;scale=Math.min(sx,sy);ox=(getWidth()-W*scale)/2;oy=(getHeight()-H*scale)/2;
            real.drawColor(Color.rgb(8,13,27));real.save();real.translate(ox,oy);real.scale(scale,scale);
            long now=System.currentTimeMillis();if(last==0)last=now;float dt=Math.min(.035f,(now-last)/1000f);last=now;
            if(mode==0||mode==2||mode==3)update(dt);
            drawWorld(real);
            if(mode==1||mode==2)drawEnd(real);
            real.restore();if(mode==0||mode==2||mode==3)postInvalidateDelayed(16);
        }
        void update(float dt){
            float speed=left?-175:right?175:0;vx=speed;
            if(jumpHeld&&onGround){vy=-465;onGround=false;}
            float previousBottom=py+30;vy+=1120*dt;px+=vx*dt;px=Math.max(2,Math.min(336,px));py+=vy*dt;onGround=false;
            if(vy>=0){for(float[] a:platforms){float platformLeft=a[0],platformTop=a[1],platformRight=a[2];float playerLeft=px,playerRight=px+22,currentBottom=py+30;if(playerRight>platformLeft&&playerLeft<platformRight&&previousBottom<=platformTop+8&&currentBottom>=platformTop&&currentBottom<=platformTop+24){py=platformTop-30;vy=0;onGround=true;}}}
            if(py>550){px=20;py=496;vy=0;message="¡Cuidado! Volvé a intentarlo.";}
            for(int i=0;i<coins.length;i++)if(!coins[i]){float dx=px+10-coinStart[i][0],dy=py+13-coinStart[i][1];if(dx*dx+dy*dy<24*24){coins[i]=true;collected++;message="¡Moneda! "+collected+"/8";}}
            if(px+22>286&&px<330&&py<116&&py+30>72){if(collected>=8){mode=3;rollAt=System.currentTimeMillis();die=1+random.nextInt(6);dieSpin=0;}else message="Te faltan "+(8-collected)+" monedas.";}
        }
        void drawWorld(Canvas c){
            // twilight sky and distant pixel mountains
            rect(c,0,0,W,H,0xFF101A32);for(int i=0;i<28;i++){float x=(i*47+13)%360,y=(i*83+19)%330;rect(c,x,y,2,2,0xFF9AA9C8);}
            rect(c,18,56,2,2,0xFFFFE6A0);rect(c,35,86,2,2,0xFFFFE6A0);rect(c,332,46,3,3,0xFFFFE6A0);
            rect(c,0,505,360,135,0xFF192B39);rect(c,0,530,360,110,0xFF263B45);
            for(int i=0;i<12;i++){rect(c,i*33,548+(i%3)*18,17,3,0xFF304C51);rect(c,i*33+8,580+(i%2)*15,8,3,0xFF172D38);}
            // platforms with thick dark pixel outlines
            for(int i=0;i<platforms.length;i++){float[] a=platforms[i];rect(c,a[0]-3,a[1]-3,a[2]-a[0]+6,a[3]+6,0xFF101725);rect(c,a[0],a[1],a[2]-a[0],a[3],0xFF8B5D48);rect(c,a[0],a[1],a[2]-a[0],4,0xFF76B66A);for(float x=a[0]+8;x<a[2]-5;x+=19)rect(c,x,a[1]+6,7,3,0xFFB47B50);}
            // magical gate and wizard perch
            rect(c,270,82,72,48,0xFF11172B);rect(c,275,87,62,43,0xFF49336D);rect(c,282,93,48,37,0xFF7352A0);rect(c,288,99,36,31,0xFF172039);
            // wizard sprite
            rect(c,296,57,18,5,0xFF080D1B);rect(c,291,61,28,5,0xFF17132C);rect(c,299,49,13,12,0xFF17132C);rect(c,301,51,9,8,0xFFE9B98E);rect(c,298,49,14,4,0xFF34245C);rect(c,294,45,20,5,0xFF6B4CA0);rect(c,302,37,5,8,0xFF6B4CA0);rect(c,305,33,5,6,0xFFFFD76A);rect(c,296,65,20,18,0xFF46317A);rect(c,291,68,7,17,0xFF2D2356);rect(c,314,67,7,18,0xFF2D2356);rect(c,300,70,4,3,0xFFFFD76A);rect(c,309,70,4,3,0xFFFFD76A);rect(c,319,62,4,24,0xFF8D6CC2);rect(c,316,58,10,7,0xFFFFD76A);
            // coin counter + title strip
            rect(c,10,10,340,34,0xFF080F20);rect(c,12,12,336,30,0xFF26324B);text(c,"MONEDAS",22,32,13,0xFFFFE7A3);text(c,collected+"/8",104,32,16,0xFFFFD65C);text(c,"LLEGÁ AL MAGO",188,32,12,0xFFD7DDF0);
            // coins
            for(int i=0;i<coins.length;i++)if(!coins[i]){float x=coinStart[i][0],y=coinStart[i][1];rect(c,x-6,y-8,12,17,0xFF6B431E);rect(c,x-4,y-9,8,17,0xFFFFD34F);rect(c,x-2,y-6,3,11,0xFFFFF0A0);rect(c,x+3,y-4,2,7,0xFFDB8A2F);}
            // player shadow and pixel adventurer
            rect(c,px+2,py+29,20,4,0x66060B14);
            rect(c,px+5,py,12,5,0xFF101522);rect(c,px+3,py+4,16,11,0xFF245B72);rect(c,px+5,py+5,12,8,0xFF38A2A0);rect(c,px+5,py+7,3,2,0xFF101522);rect(c,px+13,py+7,3,2,0xFF101522);rect(c,px+7,py+15,8,7,0xFFB86E4B);rect(c,px+3,py+20,16,7,0xFF27334C);rect(c,px+2,py+26,8,4,0xFF111827);rect(c,px+13,py+26,8,4,0xFF111827);rect(c,px,py+12,4,10,0xFF38A2A0);rect(c,px+18,py+12,4,10,0xFF38A2A0);
            // controls panel
            rect(c,10,574,340,56,0xFF080F20);rect(c,13,577,334,50,0xFF26324B);
            button(c,22,584,72,38,"◀");button(c,103,584,72,38,"▶");button(c,258,580,78,44,"SALTAR");
            if(mode==3){rect(c,0,0,360,640,0xCC080D1C);centered(c,"EL MAGO LANZA EL DADO...",180,240,18,0xFFFFE7A3);drawDie(c,180,330,dieSpin);}
        }
        void button(Canvas c,float x,float y,float w,float h,String label){rect(c,x,y+4,w,h,0xFF090F1D);rect(c,x,y,w,h,0xFF526C91);rect(c,x+3,y+3,w-6,h-7,0xFF344A6B);centered(c,label,x+w/2,y+h/2+6,label.length()>3?12:25,0xFFF7F1E4);}
        void drawDie(Canvas c,float cx,float cy,float rot){c.save();c.rotate((float)Math.sin(rot)*22,cx,cy);rect(c,cx-34,cy-34,68,68,0xFF080B13);rect(c,cx-30,cy-30,60,60,0xFFFFF2D8);int[][] dots={{1,0,0,0,1,0,0},{0,0,0,0,0,0,0},{0,0,1,0,0,0,0},{0,0,0,1,0,0,0},{0,0,0,0,1,0,0},{0,0,0,0,0,0,0},{0,0,0,0,0,0,0}};int[][] pos={{0,0},{-13,-13},{13,13},{13,-13},{-13,13},{-13,0},{13,0}};int[][] map={{0},{1,4},{1,0,4},{1,2,3,4},{1,2,3,4,0},{1,2,3,4,5,6}};for(int i:map[die-1])rect(c,cx+pos[i][0]-4,cy+pos[i][1]-4,8,8,0xFF202B43);c.restore();}
        void drawEnd(Canvas c){rect(c,0,0,360,640,0xDD080D1C);if(mode==1){centered(c,"¡GANASTE!",180,240,32,0xFFFFD45C);centered(c,"El mago te deja pasar.",180,273,15,0xFFF4EBD8);}else if(mode==2){centered(c,"¡EL MAGO TE REINICIA!",180,238,23,0xFFFF9B83);centered(c,"Salió "+die+". La aventura vuelve al inicio.",180,270,13,0xFFF4EBD8);}centered(c,"RESULTADO DEL DADO",180,322,13,0xFFBFC9E0);drawDie(c,180,380,0);centered(c,""+die,180,386,25,0xFF202B43);button(c,95,465,170,48,"JUGAR OTRA VEZ");}
        @Override public boolean onTouchEvent(android.view.MotionEvent e){float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;int a=e.getActionMasked();if(mode==1||mode==2){if(a==MotionEvent.ACTION_UP){if(y>450)reset();}return true;}if(mode==3)return true;
            if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_MOVE){left=y>570&&x<98;right=y>570&&x>=98&&x<190;jumpHeld=y>570&&x>240;return true;}
            if(a==MotionEvent.ACTION_UP){left=right=jumpHeld=false;if(y>570&&x>240&&onGround){vy=-465;onGround=false;}return true;}return true;}
    }
}