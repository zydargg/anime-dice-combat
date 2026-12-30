package com.zydargg.animedicecombat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import java.util.Random;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(9,14,29));
        getWindow().setNavigationBarColor(Color.rgb(9,14,29));
        setContentView(new Game());
    }

    class Game extends View {
        final int W=360,H=640;
        final Random rng=new Random();
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final float[][] platforms={{0,530,360,18},{28,440,112,12},{151,355,100,12},{38,270,104,12},{172,190,104,12},{258,130,92,12}};
        final float[][] coinStart={{80,412},{188,327},{91,242},{218,162},{306,101},{35,494},{244,404},{154,300}};
        boolean[] coins=new boolean[8];
        float px=8,py=500,vx=0,vy=0;
        boolean left,right,jumpHeld,onGround=false;
        int collected=0,mode=0,die=1;
        long last=0,rollAt=0,resetAt=0;
        float dieSpin=0;
        String message="¡Juntá las 8 monedas!";
        float scale=1,ox=0,oy=0;

        Game(){super(MainActivity.this);setLayerType(View.LAYER_TYPE_SOFTWARE,null);setFocusable(true);}

        void reset(){
            px=8;py=500;vx=vy=0;left=right=jumpHeld=false;onGround=false;
            collected=0;coins=new boolean[8];mode=0;die=1;dieSpin=0;
            message="¡Juntá las 8 monedas y abrí el portal!";last=System.currentTimeMillis();
            invalidate();
        }
        void color(int c){p.setColor(c);p.setStyle(Paint.Style.FILL);p.setStrokeWidth(1);}
        void rect(Canvas c,float x,float y,float w,float h,int col){color(col);c.drawRect(x,y,x+w,y+h,p);}
        void round(Canvas c,float x,float y,float w,float h,float r,int col){color(col);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
        void text(Canvas c,String s,float x,float y,int size,int col){color(col);p.setTypeface(Typeface.create("monospace",Typeface.BOLD));p.setTextSize(size);p.setTextAlign(Paint.Align.LEFT);c.drawText(s,x,y,p);}
        void centered(Canvas c,String s,float x,float y,int size,int col){color(col);p.setTypeface(Typeface.create("monospace",Typeface.BOLD));p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}

        @Override protected void onDraw(Canvas real){
            super.onDraw(real);
            float sx=getWidth()/(float)W,sy=getHeight()/(float)H;
            scale=Math.min(sx,sy);ox=(getWidth()-W*scale)/2;oy=(getHeight()-H*scale)/2;
            real.drawColor(Color.rgb(7,11,24));
            real.save();real.translate(ox,oy);real.scale(scale,scale);
            long now=System.currentTimeMillis();
            if(last==0)last=now;
            float dt=Math.min(.025f,Math.max(0,(now-last)/1000f));last=now;
            if(mode==0)update(dt);
            if(mode==4){
                dieSpin+=(float)(dt*11);
                if(now-rollAt>1550){mode=die>=4?1:2;if(mode==2)resetAt=now+2700;}
            }
            if(mode==2&&now>resetAt)reset();
            drawWorld(real);
            if(mode==3)drawChallenge(real);
            if(mode==4)drawRolling(real);
            if(mode==1||mode==2)drawEnd(real);
            real.restore();
            if(mode==0||mode==2||mode==4)postInvalidateDelayed(16);
        }

        void update(float dt){
            vx=left?-190:right?190:0;
            
            float previousBottom=py+30;
            vy+=1150*dt;px+=vx*dt;px=Math.max(1,Math.min(337,px));py+=vy*dt;
            onGround=false;
            if(vy>=0){
                for(float[] a:platforms){
                    float l=a[0],top=a[1],r=a[0]+a[2];
                    if(px+22>l+1&&px<r-1&&previousBottom<=top+1&&py+30>=top){
                        py=top-30;vy=0;onGround=true;
                    }
                }
            }
            if(py>555){px=8;py=500;vy=0;message="¡Ups! Volviste al suelo.";}
            for(int i=0;i<coins.length;i++)if(!coins[i]){
                float dx=px+11-coinStart[i][0],dy=py+15-coinStart[i][1];
                if(dx*dx+dy*dy<27*27){coins[i]=true;collected++;message="¡Moneda! "+collected+"/8";}
            }
            if(px+22>280&&px<338&&py<132&&py+30>75){
                if(collected==8){mode=3;left=right=jumpHeld=false;message="¡El portal está abierto!";}
                else message="Te faltan "+(8-collected)+" monedas.";
            }
        }

        void drawWorld(Canvas c){
            // Night-sky gradient made from broad pixel bands.
            rect(c,0,0,360,640,0xFF111B38);
            rect(c,0,0,360,175,0xFF18264A);
            rect(c,0,175,360,170,0xFF243453);
            rect(c,0,345,360,160,0xFF26384A);
            // Stars and distant constellations.
            for(int i=0;i<46;i++){
                int x=(i*71+19)%360,y=(i*43+23)%345;
                rect(c,x,y,(i%5==0)?3:2,(i%5==0)?3:2,(i%3==0)?0xFFFFE8A2:0xFFB9D2E8);
            }
            rect(c,278,55,18,18,0xFFFFE9AE);rect(c,282,51,18,18,0xFF18264A);
            // Layered mountain silhouettes.
            rect(c,0,355,360,150,0xFF1A2B42);
            for(int i=0;i<6;i++){
                float x=i*72-15;
                rect(c,x,360-(i%3)*22,44,145,0xFF20334B);
                rect(c,x+12,347-(i%3)*22,22,18,0xFF304762);
                rect(c,x+20,340-(i%3)*22,8,9,0xFFB5C4D4);
            }
            // Forest silhouettes and ground.
            rect(c,0,470,360,170,0xFF142A32);
            for(int i=0;i<12;i++){
                int x=i*32-5;
                rect(c,x+10,470,7,45,0xFF263A35);
                rect(c,x,450,27,28,0xFF1C403B);
                rect(c,x+5,438,18,18,0xFF285044);
            }
            rect(c,0,515,360,125,0xFF263B3D);
            rect(c,0,530,360,110,0xFF354B43);
            for(int i=0;i<18;i++){
                int x=(i*47+9)%360,y=548+(i%4)*19;
                rect(c,x,y,12,3,0xFF52634B);rect(c,x+5,y+8,5,3,0xFF243B3B);
            }
            // Platforms: every brown platform is solid, outlined, and clearly visible.
            for(float[] a:platforms){
                rect(c,a[0]-4,a[1]-4,a[2]+8,a[3]+8,0xFF101827);
                rect(c,a[0],a[1],a[2],a[3],0xFF87553F);
                rect(c,a[0],a[1],a[2],4,0xFF8ED17A);
                rect(c,a[0],a[1]+4,a[2],2,0xFFB87A50);
                for(float x=a[0]+8;x<a[0]+a[2]-5;x+=18){
                    rect(c,x,a[1]+7,7,2,0xFFB77B55);
                    rect(c,x+3,a[1]+9,3,2,0xFF69432F);
                }
            }
            // Portal changes appearance only after all eight coins are collected.
            if(collected<8){
                rect(c,268,82,76,51,0xFF0A1020);rect(c,274,87,64,43,0xFF4B3C70);
                rect(c,280,93,52,37,0xFF302A55);rect(c,286,99,40,31,0xFF111B35);
                rect(c,291,103,30,23,0xFF19243F);
                rect(c,268,79,5,55,0xFF9A7A55);rect(c,339,79,5,55,0xFF9A7A55);
            }else{
                rect(c,268,82,76,51,0xFF101827);rect(c,274,87,64,43,0xFF4D9D9A);
                rect(c,280,93,52,37,0xFF70D9B2);rect(c,286,99,40,31,0xFFB6F5D4);
                rect(c,294,105,24,25,0xFFECF8C9);
                for(int i=0;i<7;i++)rect(c,278+i*8,76-(i%2)*5,3,5,0xFFB9F6D7);
            }
            drawWizard(c);
            // HUD panel.
            rect(c,9,9,342,37,0xFF080F20);rect(c,12,12,336,31,0xFF263651);
            text(c,"MONEDAS",22,33,13,0xFFFFE6A1);text(c,collected+"/8",108,34,17,0xFFFFD45C);
            text(c,collected==8?"PORTAL ABIERTO":"BUSCÁ LAS MONEDAS",174,32,10,collected==8?0xFF9DF0C7:0xFFD9E3F0);
            // Coins with shadow, rim, inset and sparkle.
            for(int i=0;i<coins.length;i++)if(!coins[i]){
                float x=coinStart[i][0],y=coinStart[i][1];
                rect(c,x-7,y-9,14,19,0xFF563516);rect(c,x-5,y-10,10,19,0xFFFFC94E);
                rect(c,x-3,y-8,6,15,0xFFFFE88A);rect(c,x-1,y-6,2,11,0xFFFFF6C6);
                rect(c,x+4,y-5,2,9,0xFFD9872E);rect(c,x-2,y-13,3,3,0xFFFFF4B0);
            }
            drawHero(c,px,py);
            // Touch controls.
            rect(c,8,572,344,60,0xFF080F20);rect(c,11,575,338,54,0xFF253650);
            button(c,19,582,76,40,"◀");button(c,105,582,76,40,"▶");button(c,250,579,94,46,"SALTAR");
            if(mode==0&&collected<8)centered(c,message,180,560,10,0xFFFFE5A0);
        }

        void drawHero(Canvas c,float x,float y){
            rect(c,x+2,y+29,21,4,0x66050A12);
            // Backpack and hood.
            rect(c,x+2,y+7,5,16,0xFF7C493A);rect(c,x+1,y+10,4,10,0xFFD38A50);
            rect(c,x+4,y+1,15,8,0xFF172238);rect(c,x+3,y+5,17,11,0xFF276D79);
            rect(c,x+5,y+5,13,8,0xFF3FA7A0);rect(c,x+7,y+7,3,3,0xFF101827);
            rect(c,x+14,y+7,3,3,0xFF101827);rect(c,x+8,y+12,7,3,0xFFE7B58B);
            rect(c,x+5,y+15,13,7,0xFFB96E4C);rect(c,x+3,y+20,17,8,0xFF28334D);
            rect(c,x+2,y+26,8,4,0xFF111827);rect(c,x+13,y+26,9,4,0xFF111827);
            rect(c,x,y+12,4,10,0xFF3FA7A0);rect(c,x+19,y+12,4,10,0xFF3FA7A0);
            rect(c,x+5,y+22,4,2,0xFFFFD36A);
        }

        void drawWizard(Canvas c){
            // Staff and glowing crystal.
            rect(c,325,50,4,85,0xFF5B3C2B);rect(c,323,48,8,5,0xFFB98750);
            rect(c,320,42,13,12,0xFF6D5AB1);rect(c,323,39,7,4,0xFFB9F6E4);
            rect(c,293,60,27,9,0xFF17172C);
            // Broad pointed hat.
            rect(c,290,55,31,7,0xFF382B67);rect(c,294,48,23,8,0xFF55418E);
            rect(c,299,40,14,10,0xFF6D58AD);rect(c,304,33,5,10,0xFF806BC4);
            rect(c,302,30,9,5,0xFFFFD36A);rect(c,307,24,3,7,0xFFB9F6E4);
            // Face, beard, robe and sleeves.
            rect(c,298,61,17,15,0xFFE8B98E);rect(c,300,66,4,3,0xFF1C2033);
            rect(c,309,66,4,3,0xFF1C2033);rect(c,304,70,5,2,0xFF9B594A);
            rect(c,301,74,12,8,0xFFE5E1D7);
            rect(c,294,78,26,31,0xFF49377E);rect(c,290,83,8,20,0xFF34275F);
            rect(c,316,82,8,21,0xFF34275F);rect(c,298,84,18,21,0xFF6952A5);
            rect(c,303,88,8,17,0xFF32285D);rect(c,298,106,8,5,0xFFB58A69);
            rect(c,312,106,8,5,0xFFB58A69);rect(c,301,92,4,4,0xFFFFD36A);
            rect(c,312,92,4,4,0xFFFFD36A);rect(c,296,110,24,4,0xFF241E48);
        }

        void button(Canvas c,float x,float y,float w,float h,String label){
            rect(c,x,y+4,w,h,0xFF090F1D);rect(c,x,y,w,h,0xFF637EA2);
            rect(c,x+3,y+3,w-6,h-7,0xFF344B6C);
            centered(c,label,x+w/2,y+h/2+6,label.length()>3?12:25,0xFFF7F1E4);
        }
        void drawDie(Canvas c,float cx,float cy,float rot){
            c.save();c.rotate((float)Math.sin(rot)*18,cx,cy);
            rect(c,cx-37,cy-35,74,74,0xFF080B13);rect(c,cx-32,cy-32,64,64,0xFFFFF2D8);
            rect(c,cx-27,cy-27,54,54,0xFFFFFCF0);
            int[][] pos={{-15,-15},{15,-15},{-15,15},{15,15},{0,0},{-15,0},{15,0}};
            int[][] map={{4},{0,3},{0,4,3},{0,1,2,3},{0,1,2,3,4},{0,1,2,3,5,6}};
            for(int i:map[die-1]){int x=(int)cx+pos[i][0],y=(int)cy+pos[i][1];rect(c,x-4,y-4,8,8,0xFF202B43);}
            c.restore();
        }

        void drawChallenge(Canvas c){
            rect(c,0,0,360,640,0xE6081020);
            round(c,28,170,304,285,12,0xFF263651);
            centered(c,"EL DUELO FINAL",180,213,20,0xFFFFD76A);
            centered(c,"El mago acepta tu desafío.",180,245,12,0xFFE4EAF3);
            drawDie(c,180,320,0);
            centered(c,"Tirá el dado para decidir",180,385,12,0xFFB9D8E4);
            button(c,88,410,184,48,"TIRAR DADO");
        }
        void drawRolling(Canvas c){
            rect(c,0,0,360,640,0xE6081020);
            centered(c,"¡EL MAGO TAMBIÉN JUEGA!",180,225,16,0xFFFFD76A);
            centered(c,"El destino está en tus manos...",180,253,11,0xFFE4EAF3);
            drawDie(c,180,345,dieSpin);
            centered(c,"...",180,414,20,0xFFB9D8E4);
        }
        void drawEnd(Canvas c){
            rect(c,0,0,360,640,0xE6081020);
            round(c,25,180,310,280,12,0xFF263651);
            if(mode==1){
                centered(c,"¡GANASTE!",180,232,30,0xFFFFD45C);
                centered(c,"El mago abre el portal.",180,265,13,0xFFB9F6D7);
                centered(c,"¡Las monedas son tuyas!",180,289,11,0xFFE4EAF3);
            }else{
                centered(c,"¡TE GANÓ EL MAGO!",180,232,22,0xFFFF9B83);
                centered(c,"Salió "+die+".",180,265,15,0xFFE4EAF3);
                centered(c,"El nivel se reiniciará...",180,290,11,0xFFFFD6A0);
            }
            drawDie(c,180,355,0);
            if(mode==1)button(c,90,414,180,48,"JUGAR DE NUEVO");
        }

        @Override public boolean onTouchEvent(MotionEvent e){
            float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;
            int a=e.getActionMasked();
            if(mode==3){
                if(a==MotionEvent.ACTION_UP&&y>=400&&y<=475&&x>=75&&x<=285){
                    die=1+rng.nextInt(6);dieSpin=0;rollAt=System.currentTimeMillis();mode=4;invalidate();
                }
                return true;
            }
            if(mode==1){if(a==MotionEvent.ACTION_UP){reset();}return true;}
            if(mode==2)return true;
            if(mode==4)return true;
            if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_MOVE){
                left=y>570&&x<100;right=y>570&&x>=100&&x<195;
                jumpHeld=false;
                if(a==MotionEvent.ACTION_DOWN&&y>570&&x>=235&&onGround){vy=-570;onGround=false;}
                return true;
            }
            if(a==MotionEvent.ACTION_UP){
                left=right=jumpHeld=false;
                if(y>570&&x>=235&&onGround){vy=-570;onGround=false;}
                return true;
            }
            return true;
        }
    }
}