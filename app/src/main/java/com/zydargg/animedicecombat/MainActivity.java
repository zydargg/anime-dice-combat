package com.zydargg.animedicecombat;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.*;
import android.view.*;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.media.SoundPool;
import android.media.AudioTrack;
import android.media.AudioFormat;
import android.content.res.AssetFileDescriptor;
import android.speech.tts.TextToSpeech;
import java.util.Locale;
import java.util.Random;
import java.util.HashMap;
import java.io.InputStream;

public class MainActivity extends Activity {
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.rgb(15,56,15));
        getWindow().setNavigationBarColor(Color.rgb(15,56,15));
        setContentView(new Game());
    }

    class Game extends View {
        final int W=360,H=640;
        final Random rng=new Random();
        final HashMap<String,Bitmap> sprites=new HashMap<>();
        Bitmap forestBackground,titleBackground,tileAtlas,detailsAtlas;
        SoundPool soundPool;
        int coinSound,jumpSound,winSound,loseSound,portalSound,ambientSound,ambientStream=0;
        AudioTrack introTrack;
        int questionPresses=0,questionLineIndex=0,jumpLineIndex=0;
        boolean fairyForm=false,redButtonLatched=false;
        boolean ambientReady=false,ambientRequested=false;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        float[][] platforms={{0,530,360,18},{0,465,175,14},{185,380,115,14},{25,295,130,14},{170,210,120,14},{255,130,105,14}};
        float[][] coinStart={{80,438},{235,353},{90,268},{215,183},{245,102},{35,494},{265,438},{140,268}};
        int level=1;
        boolean[] coins=new boolean[8];
        float px=48,py=494,vx=0,vy=0;
        boolean left,right,jumpHeld,onGround=false;
        int collected=0,mode=5,die=1;
        ToneGenerator tones;
        TextToSpeech voice;
        boolean voiceReady=false,questionPapayaNext=false,jumpJoderNext=false;
        long last=0,rollAt=0,resetAt=0;
        float dieSpin=0,anim=0;
        // Enemigos y proyectiles: el mago dispara a ambos lados cada dos segundos.
        final float[] vampX=new float[4],vampY=new float[4],vampV=new float[4];
        final boolean[] vampAlive=new boolean[4],vampVertical=new boolean[4];
        final float[] vampBaseY=new float[4];
        final float[] fireX=new float[8],fireY=new float[8],fireV=new float[8];
        final boolean[] fireActive=new boolean[8];
        long nextFireAt=0;
        final float[] burstX=new float[8],burstY=new float[8];
        final long[] burstAt=new long[8];
        String message="¡Juntá las 8 monedas!";
        float scale=1,ox=0,oy=0;

        Game(){super(MainActivity.this);setFocusable(true);loadSprites();
            try{tones=new ToneGenerator(AudioManager.STREAM_MUSIC,32);}catch(Exception ignored){}
            soundPool=new SoundPool.Builder().setMaxStreams(8).build();
            soundPool.setOnLoadCompleteListener((pool,id,status)->{if(status==0&&id==ambientSound){ambientReady=true;if(ambientRequested)startAmbient();}});
            coinSound=loadSound("coin.wav");jumpSound=loadSound("jump.wav");winSound=loadSound("win.wav");loseSound=loadSound("lose.wav");portalSound=loadSound("portal.wav");ambientSound=loadSound("forest_ambience.wav");
            voice=new TextToSpeech(MainActivity.this,status->{if(status==TextToSpeech.SUCCESS){voice.setLanguage(new Locale("es","ES"));voice.setSpeechRate(0.88f);voiceReady=true;}});
            startIntroMusic();startLevel(1);mode=5;
        }
        int loadSound(String name){try(AssetFileDescriptor fd=getAssets().openFd(name)){return soundPool.load(fd,1);}catch(Exception e){return 0;}}
        void playFx(int id){if(soundPool!=null&&id!=0)soundPool.play(id,0.68f,0.68f,2,0,1f);else if(tones!=null)tones.startTone(ToneGenerator.TONE_PROP_BEEP,100);}
        void startAmbient(){if(soundPool!=null&&ambientReady&&ambientStream==0)ambientStream=soundPool.play(ambientSound,0.12f,0.12f,1,-1,1f);}
        void startIntroMusic(){try{int rate=22050,n=rate*8;short[] pcm=new short[n];double[] notes={261.63,329.63,392.00,329.63,293.66,349.23,440.00,349.23};int noteLen=rate;for(int i=0;i<n;i++){int ni=(i/noteLen)%notes.length;double local=(i%noteLen)/(double)rate;double env=Math.min(1,local*7)*Math.min(1,(1-local)*7);double t=i/(double)rate;double wave=Math.sin(2*Math.PI*notes[ni]*t)+0.22*Math.sin(4*Math.PI*notes[ni]*t);pcm[i]=(short)(Math.max(-1,Math.min(1,wave*env*0.10))*32767);}introTrack=new AudioTrack(AudioManager.STREAM_MUSIC,rate,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,pcm.length*2,AudioTrack.MODE_STATIC);introTrack.write(pcm,0,pcm.length);introTrack.setLoopPoints(0,pcm.length,-1);introTrack.setVolume(0.16f);introTrack.play();}catch(Exception ignored){}}
        void stopIntroMusic(){try{if(introTrack!=null&&introTrack.getPlayState()==AudioTrack.PLAYSTATE_PLAYING)introTrack.pause();}catch(Exception ignored){}}

        void loadSprites(){
            try{forestBackground=BitmapFactory.decodeStream(getAssets().open("forest.png"));}catch(Exception ignored){}
            try{titleBackground=BitmapFactory.decodeStream(getAssets().open("title_art.png"));}catch(Exception ignored){titleBackground=forestBackground;}
            try{tileAtlas=BitmapFactory.decodeStream(getAssets().open("tiles.png"));}catch(Exception ignored){}
            try{detailsAtlas=BitmapFactory.decodeStream(getAssets().open("details.png"));}catch(Exception ignored){}
            String[] names={"hero_idle","hero_run","hero_jump","wizard","coin","portal","die","tree"};
            try(InputStream in=getAssets().open("sprites.png")){
                Bitmap sheet=BitmapFactory.decodeStream(in);
                if(sheet!=null){
                    for(int i=0;i<names.length;i++)
                        sprites.put(names[i],Bitmap.createBitmap(sheet,(i%4)*64,(i/4)*64,64,64));
                    sheet.recycle();
                }
            }catch(Exception ignored){}
        }
        void drawDetail(Canvas c,int index,float x,float y,float w,float h){
            if(detailsAtlas==null)return;int sx=(index%4)*128,sy=(index/4)*128;p.setColor(Color.WHITE);p.setAntiAlias(false);p.setFilterBitmap(false);c.drawBitmap(detailsAtlas,new Rect(sx,sy,sx+128,sy+128),new RectF(x,y,x+w,y+h),p);
        }
        void drawSprite(Canvas c,String name,float x,float y,float w,float h){
            Bitmap b=sprites.get(name);
            if(b==null)return;
            p.setColor(Color.WHITE);p.setAlpha(255);p.setStyle(Paint.Style.FILL);
            p.setAntiAlias(false);p.setFilterBitmap(false);
            c.drawBitmap(b,null,new RectF(x,y,x+w,y+h),p);
            p.setAntiAlias(true);
        }

        void startLevel(int n){
            level=n;
            if(level==1){platforms=new float[][]{{0,530,360,18},{0,465,175,14},{185,380,115,14},{25,295,130,14},{170,210,120,14},{255,130,105,14}};coinStart=new float[][]{{80,438},{235,353},{90,268},{215,183},{245,102},{35,494},{265,438},{140,268}};}
            else if(level==2){platforms=new float[][]{{0,530,360,18},{0,455,112,14},{135,390,100,14},{260,330,100,14},{180,260,90,14},{40,195,90,14},{225,130,135,14}};coinStart=new float[][]{{55,428},{185,363},{310,303},{215,233},{75,168},{235,103},{92,428},{160,363}};}
            else if(level==3){platforms=new float[][]{{0,530,360,18},{18,460,78,14},{130,405,72,14},{245,350,82,14},{125,292,76,14},{20,230,78,14},{150,170,76,14},{255,130,90,14}};coinStart=new float[][]{{54,433},{164,378},{282,323},{162,265},{58,203},{188,143},{245,103},{102,378}};}else if(level==4){platforms=new float[][]{{0,530,360,18},{12,458,66,14},{108,400,62,14},{212,342,62,14},{292,280,56,14},{205,218,62,14},{105,155,65,14},{8,105,78,14}};coinStart=new float[][]{{45,431},{138,373},{242,315},{320,253},{236,191},{135,128},{45,78},{155,373}};}
            else if(level==5){platforms=new float[][]{{0,530,360,18},{5,458,62,14},{90,402,58,14},{178,345,58,14},{265,288,60,14},{185,226,58,14},{90,164,58,14},{235,105,115,14}};coinStart=new float[][]{{35,431},{119,375},{207,318},{295,261},{214,199},{119,137},{275,78},{150,375}};}
            else if(level==6){platforms=new float[][]{{0,530,360,18},{15,463,54,14},{105,408,52,14},{195,350,54,14},{285,292,60,14},{210,230,54,14},{115,168,54,14},{15,108,70,14},{220,62,125,14}};coinStart=new float[][]{{42,436},{131,381},{221,323},{310,265},{238,203},{142,141},{50,81},{180,381}};}
            else{platforms=new float[][]{{0,530,360,18},{5,465,50,14},{78,410,50,14},{155,355,50,14},{232,300,50,14},{305,245,50,14},{235,185,52,14},{145,125,52,14},{45,70,75,14},{240,35,110,14}};coinStart=new float[][]{{30,438},{103,383},{180,328},{257,273},{330,218},{260,158},{170,98},{80,43}};}
            px=48;py=494;vx=vy=0;left=right=jumpHeld=false;onGround=true;collected=0;coins=new boolean[8];mode=0;die=1;dieSpin=0;redButtonLatched=false;for(int i=0;i<8;i++)burstAt[i]=0;
            for(int i=0;i<4;i++){vampAlive[i]=i<Math.min(level,4);vampX[i]=65+i*72;int pi=Math.min(1+i,platforms.length-1);vampY[i]=platforms[pi][1]-31;vampBaseY[i]=vampY[i];vampVertical[i]=level>=6&&(i==1||i==3);vampV[i]=(i%2==0?1:-1)*(62+i*13+(level-1)*7);}
            for(int i=0;i<8;i++)fireActive[i]=false;nextFireAt=System.currentTimeMillis()+2000;
            message="¡Juntá las 8 monedas y buscá el portal!";last=System.currentTimeMillis();invalidate();
        }
        void reset(){startLevel(level);}
        void speakCaray(){if(voiceReady){android.os.Bundle b=new android.os.Bundle();b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,0.85f);voice.speak("ay caray",TextToSpeech.QUEUE_FLUSH,b,"caray");}}
        void speakJumpLine(){if(voiceReady){String[] lines={"ay caray","joder hombre","Waaa demonio maldito","ay, me tire un pedorrito","al infinito y más allá","Estos vampiritos del orto","Fuego para todos imbéciles"};String line=lines[jumpLineIndex%lines.length];jumpLineIndex++;android.os.Bundle b=new android.os.Bundle();b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,0.88f);voice.speak(line,TextToSpeech.QUEUE_FLUSH,b,"jump_line");}}
        void speakQuestion(){if(voiceReady){String[] lines={"hoy fui al pelotero","dame la papaia","voy a destruir el universo","ay ay me picó un mosquito","Santos saltamontes","mi papá me pegaba con un fierro","Ayer me caí a un pozo","Perdí la casa apostando"};String line=lines[questionLineIndex%lines.length];questionLineIndex++;android.os.Bundle b=new android.os.Bundle();b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,0.9f);voice.speak(line,TextToSpeech.QUEUE_FLUSH,b,"question_voice");}}
        void activateQuestion(){speakQuestion();questionPresses++;if(questionPresses%3==0){fairyForm=!fairyForm;message=fairyForm?"¡Te convertiste en hadita!":"¡Volviste a ser el mago!";}}
        void color(int c){
            p.setColor(c);
            p.setStyle(Paint.Style.FILL);p.setStrokeWidth(1);p.setAntiAlias(false);
        }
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
            float dt=Math.min(.033f,Math.max(0,(now-last)/1000f));last=now;anim+=dt;
            if(mode==0)update(dt);
            if(mode==5){drawIntro(real);drawFairy(real,180,350);real.restore();postInvalidateDelayed(40);return;}
            if(mode==4){
                dieSpin+=(float)(dt*11);
                if(now-rollAt>1550){mode=die>=4?1:2;playFx(die>=4?winSound:loseSound);speakCaray();if(mode==2)resetAt=now+2700;}
            }
            if(mode==2&&now>resetAt)reset();
            drawWorld(real);
            if(mode==3)drawChallenge(real);
            if(mode==4)drawRolling(real);
            if(mode==1||mode==2)drawEnd(real);
            drawFairy(real,55,405);
            real.restore();
            if(mode==0||mode==2||mode==3||mode==4||mode==1)postInvalidateDelayed(16);
        }

        void update(float dt){
            vx=left?-190:right?190:0;
            
            float previousBottom=py+36;
            vy+=1150*dt;
            px+=vx*dt;
            px=Math.max(1,Math.min(332,px));
            py+=vy*dt;
            onGround=false;
            if(vy>=0){
                float nextBottom=py+36;
                float landingTop=Float.POSITIVE_INFINITY;
                for(float[] a:platforms){
                    float leftEdge=a[0],rightEdge=a[0]+a[2],top=a[1];
                    boolean overlaps=px+28>leftEdge+1&&px<rightEdge-1;
                    boolean crosses=previousBottom<=top+2&&nextBottom>=top;
                    if(overlaps&&crosses&&top<landingTop)landingTop=top;
                }
                if(landingTop<Float.POSITIVE_INFINITY){
                    py=landingTop-36;
                    vy=0;
                    onGround=true;
                }
            }
            long now=System.currentTimeMillis();
            if(now>=nextFireAt){
                for(int dir=-1;dir<=1;dir+=2){int slot=-1;for(int k=0;k<fireActive.length;k++)if(!fireActive[k]){slot=k;break;}if(slot>=0){fireActive[slot]=true;fireX[slot]=px+14;fireY[slot]=py+17;fireV[slot]=dir*270;}}
                nextFireAt=now+2000;
            }
            for(int i=0;i<fireActive.length;i++)if(fireActive[i]){fireX[i]+=fireV[i]*dt;if(fireX[i]<-18||fireX[i]>378){fireActive[i]=false;continue;}for(int v=0;v<4;v++)if(vampAlive[v]){float dx=fireX[i]-(vampX[v]+12),dy=fireY[i]-(vampY[v]+15);if(dx*dx+dy*dy<22*22){vampAlive[v]=false;fireActive[i]=false;playFx(winSound);break;}}}
            for(int i=0;i<4;i++)if(vampAlive[i]){vampX[i]+=vampV[i]*dt;if(vampX[i]<8){vampX[i]=8;vampV[i]=Math.abs(vampV[i]);}if(vampX[i]>340){vampX[i]=340;vampV[i]=-Math.abs(vampV[i]);}if(vampVertical[i])vampY[i]=vampBaseY[i]+(float)Math.sin(anim*2.2+i*1.7)*42;float dx=px+14-(vampX[i]+12),dy=py+18-(vampY[i]+15);if(dx*dx+dy*dy<25*25){playFx(loseSound);reset();return;}}
            if(py>555){
                px=8;py=494;vx=vy=0;onGround=true;
                message="¡Ups! Volviste al suelo.";
            }
            for(int i=0;i<coins.length;i++)if(!coins[i]){
                float dx=px+11-coinStart[i][0],dy=py+18-coinStart[i][1];
                if(dx*dx+dy*dy<27*27){coins[i]=true;collected++;playFx(coinSound);burstX[i]=coinStart[i][0];burstY[i]=coinStart[i][1];burstAt[i]=System.currentTimeMillis();message="¡Moneda! "+collected+"/8";}
            }
            // Meta: tocar físicamente al mago. La zona coincide con su cuerpo
            // y evita que el acceso dependa de un portal invisible o de un pixel exacto.
            float[] topPlatform=platforms[platforms.length-1];float portalX=Math.max(2,Math.min(291,topPlatform[0]+(topPlatform[2]-67)/2));float portalY=topPlatform[1]-99;boolean touchingPortal=px+28>portalX&&px<portalX+67&&py+36>portalY&&py<portalY+104;
            if(touchingPortal){if(collected==8){mode=3;left=right=jumpHeld=false;playFx(portalSound);message="¡Entraste al portal!";}else message="Te faltan "+(8-collected)+" monedas.";}
            boolean onRedButton=px+28>302&&px<330&&py+36>=510&&py+36<=538;
            if(onRedButton&&!redButtonLatched){redButtonLatched=true;activateQuestion();}if(!onRedButton)redButtonLatched=false;
        }

        void drawWorld(Canvas c){
            // Original painted forest backdrop, with the animated game layer drawn above it.
            if(forestBackground!=null){p.setColor(Color.WHITE);p.setAntiAlias(false);p.setFilterBitmap(false);c.drawBitmap(forestBackground,null,new Rect(0,0,360,640),p);}else rect(c,0,0,360,640,0xFF111B38);
            // Cada nivel recibe una paleta ambiental propia sin alterar los sprites ni la jugabilidad.
            if(level==2)rect(c,0,0,360,640,0x443B78B8);else if(level==3)rect(c,0,0,360,640,0x44D18A39);else if(level>=4)rect(c,0,0,360,640,0x554D347F);
            // The forest painting stays visible; layered foliage sprites add depth.
            if(detailsAtlas!=null){
                drawDetail(c,0,4,430,58,105);drawDetail(c,1,300,395,54,88);
                drawDetail(c,2,245,440,67,74);drawDetail(c,3,8,490,72,61);
                drawDetail(c,6,95,470,58,48);drawDetail(c,7,205,500,63,44);
                drawDetail(c,10,12,535,52,42);drawDetail(c,13,315,525,35,45);
                drawDetail(c,14,145,520,38,42);drawDetail(c,15,260,570,45,48);
            }
            for(int i=0;i<42;i++){
                int x=(i*67+13)%360,y=180+(i*47)%360;
                if(i%3==0)rect(c,x,y,2,2,0xBFEAD58A);
            }
            // Platforms: every brown platform is solid, outlined, and clearly visible.
            for(float[] a:platforms){
                rect(c,a[0]-4,a[1]-4,a[2]+8,a[3]+8,0xFF101827);
                rect(c,a[0],a[1],a[2],a[3],0xFF87553F);
                if(tileAtlas!=null){p.setColor(Color.WHITE);p.setAntiAlias(false);p.setFilterBitmap(false);c.drawBitmap(tileAtlas,new Rect(0,0,64,64),new Rect((int)a[0],(int)a[1],(int)(a[0]+a[2]),(int)(a[1]+a[3])),p);}
                rect(c,a[0],a[1],a[2],4,0xFF8ED17A);
                rect(c,a[0],a[1]+4,a[2],2,0xFFB87A50);
                for(float x=a[0]+8;x<a[0]+a[2]-5;x+=18){
                    rect(c,x,a[1]+7,7,2,0xFFB77B55);
                    rect(c,x+3,a[1]+9,3,2,0xFF69432F);
                }
            }
            // El maguito azul es el personaje jugable; el objetivo final es el portal.
            drawPortal(c);drawMagicEffects(c);drawVampires(c);drawFireballs(c);
            // HUD panel.
            rect(c,9,9,342,53,0xFF080F20);rect(c,12,12,336,47,0xFF263651);
            text(c,"NIVEL "+level,20,31,11,0xFF9CEBD5);text(c,"MONEDAS",112,31,11,0xFFFFE6A1);text(c,collected+"/8",205,31,14,0xFFFFD45C);
            centered(c,collected==8?"BUSCA EL PORTAL":"BUSCA LAS MONEDAS",180,51,11,collected==8?0xFF9DF0C7:0xFFD9E3F0);
            // PNG coin sprite with a squash animation that simulates spinning.
            for(int i=0;i<coins.length;i++)if(!coins[i]){
                float x=coinStart[i][0],y=coinStart[i][1]+(float)Math.sin(anim*3.2+i*1.7)*3;
                float w=5+Math.abs((float)Math.cos(anim*4.5+i))*13;
                if(sprites.containsKey("coin"))drawSprite(c,"coin",x-w/2,y-11,w,22);
                else {rect(c,x-7,y-9,14,18,0xFFFFB832);rect(c,x-3,y-6,6,12,0xFFFFE88A);}
            }
            drawCoinBursts(c);
            drawHero(c,px,py);
            // Botón rojo de piso que activa la misma acción del botón ?.
            round(c,300,516,31,13,3,0xFF681B1B);round(c,303,513,25,10,3,0xFFE53935);rect(c,309,515,13,2,0xFFFFB4A9);
            // Touch controls.
            rect(c,8,572,344,60,0xFF080F20);rect(c,11,575,338,54,0xFF253650);
            button(c,19,582,76,40,"◀");button(c,105,582,76,40,"▶");button(c,195,582,43,40,"?");button(c,250,579,94,46,"SALTAR");
            if(mode==0&&collected<8)centered(c,message,180,560,10,0xFFFFE5A0);
        }

        void drawHero(Canvas c,float x,float y){if(fairyForm)drawPlayerFairy(c,x,y);else drawPlayerWizard(c,x,y);}
        void drawPlayerWizard(Canvas c,float x,float y){float yy=y+(left||right?Math.abs((float)Math.sin(anim*13))*1.2f:0);rect(c,x+4,yy+25,8,10,0xFF173B65);rect(c,x+17,yy+25,8,10,0xFF173B65);rect(c,x+3,yy+13,23,17,0xFF24578B);rect(c,x+6,yy+15,17,13,0xFF397DB0);rect(c,x+13,yy+16,4,13,0xFFFFD36A);rect(c,x+7,yy+5,16,13,0xFFE8B98E);rect(c,x+9,yy+10,4,2,0xFF1C2033);rect(c,x+18,yy+10,4,2,0xFF1C2033);rect(c,x+6,yy+14,18,8,0xFFE5E1D7);rect(c,x+9,yy+18,13,5,0xFFBFC6D0);rect(c,x+4,yy+4,22,4,0xFF263B68);rect(c,x+8,yy-2,14,8,0xFF263B68);rect(c,x+11,yy-7,8,8,0xFF365A94);rect(c,x+13,yy-10,4,5,0xFFFFD36A);rect(c,x+1,yy+18,5,9,0xFF24578B);rect(c,x+23,yy+18,5,9,0xFF24578B);}
        void drawPlayerFairy(Canvas c,float x,float y){float yy=y+(float)Math.sin(anim*3)*.7f,flap=(float)Math.sin(anim*19)*4;round(c,x-1,yy+7-flap*.2f,11,12,5,0xBFEAFBFF);round(c,x+17,yy+7+flap*.2f,11,12,5,0xBFEAFBFF);rect(c,x+9,yy+3,10,10,0xFFFFD7A8);rect(c,x+8,yy+1,12,5,0xFFFFE8BD);rect(c,x+10,yy+6,2,2,0xFF26364A);rect(c,x+16,yy+6,2,2,0xFF26364A);rect(c,x+8,yy+13,13,13,0xFFBCEBD6);rect(c,x+6,yy+15,17,9,0xFF8ACDB5);rect(c,x+8,yy+25,6,9,0xFFFFD7A8);rect(c,x+17,yy+25,6,9,0xFFFFD7A8);for(int i=0;i<3;i++){float a=anim*2+i*2.1f;rect(c,x+14+(int)(Math.cos(a)*14),yy+16+(int)(Math.sin(a)*12),2,2,0xFFFFE7A5);}}
        void drawPortal(Canvas c){float[] top=platforms[platforms.length-1];float x=Math.max(2,Math.min(291,top[0]+(top[2]-67)/2));float y=top[1]-99;float pulse=(float)Math.sin(anim*3)*2;round(c,x-pulse,y-pulse,67+pulse*2,104+pulse*2,28,0xFF17233A);round(c,x+7,y+6,53,92,24,0xFF7A4BC2);round(c,x+13,y+12,41,80,20,0xFF172B4D);round(c,x+18,y+17,31,70,15,0xFF5BC6C0);round(c,x+23,y+22,21,60,11,0xFF17233A);for(int i=0;i<7;i++){float a=anim*1.5f+i*6.283f/7;float xx=x+34+(float)Math.cos(a)*35,yy=y+52+(float)Math.sin(a)*51;rect(c,xx,yy,3,3,0xFFFFE7A5);}}
        void drawWizard(Canvas c){
            if(sprites.containsKey("wizard")){
                drawSprite(c,"wizard",276,27,78,83);
                return;
            }
            int staffWave=(int)(Math.sin(anim*3)*2);
            rect(c,329+staffWave,42,5,94,0xFF4B3026);rect(c,327+staffWave,44,9,5,0xFFB98750);
            rect(c,322,34,18,16,0xFF563C91);rect(c,326,28,10,10,0xFFB9F6E4);
            rect(c,329,31,4,5,0xFFFFFFFF);
            rect(c,286,60,40,8,0xFF19152E);rect(c,292,52,30,10,0xFF33265E);
            rect(c,298,43,20,12,0xFF49367D);rect(c,303,34,12,13,0xFF604A9B);
            rect(c,306,27+(int)(Math.sin(anim*2)*1.5),7,12,0xFF806BC4);rect(c,304,24,11,5,0xFFFFD36A);
            rect(c,301,64,23,20,0xFFE8B98E);
            rect(c,304,71,5,3,0xFF1C2033);rect(c,316,71,5,3,0xFF1C2033);
            rect(c,311,75,4,3,0xFF9B594A);
            rect(c,299,80,28,13,0xFFE5E1D7);rect(c,303,88,20,8,0xFFBFC6D0);
            rect(c,294,91,38,36,0xFF183B65);rect(c,298,94,30,30,0xFF24578B);
            rect(c,288,96,10,26,0xFF142F50);rect(c,327,96,10,26,0xFF142F50);
            rect(c,304,98,18,26,0xFF397DB0);rect(c,311,100,5,22,0xFF1D426B);
            rect(c,299,124,12,8,0xFFB58A69);rect(c,318,124,12,8,0xFFB58A69);
            rect(c,306,100,5,5,0xFFFFD36A);rect(c,317,100,5,5,0xFFFFD36A);
            rect(c,300,129,31,5,0xFF241E48);rect(c,305,92,17,3,0xFFEEE8E0);
        }
        void drawMagicEffects(Canvas c){
            // Ambient fireflies drift through the forest.
            for(int i=0;i<10;i++){
                int x=(int)((i*43+anim*(7+i%3)*5)%360);
                int y=390+(int)(Math.sin(anim*1.8+i*2.4)*65)+(i%4)*22;
                if(i%3==0&&sprites.containsKey("tree"))rect(c,x,y,3,3,0xFFFFE9A2);
                else rect(c,x,y,2,2,0xFFB7E9A5);
            }
        }
        void drawVampires(Canvas c){
            for(int i=0;i<4;i++)if(vampAlive[i]){float x=vampX[i],y=vampY[i],flap=(float)Math.sin(anim*17+i)*4;round(c,x-5,y+5-flap,12,10,5,0xFF51416D);round(c,x+16,y+5+flap,12,10,5,0xFF51416D);rect(c,x+4,y+4,17,20,0xFF352342);rect(c,x+6,y,14,14,0xFFE0C5B8);rect(c,x+7,y+8,4,3,0xFFFF3D4F);rect(c,x+16,y+8,4,3,0xFFFF3D4F);rect(c,x+7,y+14,13,9,0xFF1E172B);rect(c,x+8,y+19,4,6,0xFFECE2D6);rect(c,x+16,y+19,4,6,0xFFECE2D6);rect(c,x+9,y+1,3,5,0xFFECE2D6);rect(c,x+17,y+1,3,5,0xFFECE2D6);}
        }
        void drawFireballs(Canvas c){
            for(int i=0;i<fireActive.length;i++)if(fireActive[i]){float x=fireX[i],y=fireY[i],f=(float)Math.sin(anim*24+i)*2; p.setColor(0xFFFF5A18);p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,8+f,p);p.setColor(0xFFFFC247);c.drawCircle(x,y,5,p);p.setColor(0xFFFFF0A0);c.drawCircle(x-fireV[i]*.018f,y-1,2.5f,p);rect(c,x-fireV[i]*.035f-3,y-2,5,4,0xFFFF7B24);}
        }
        void drawCoinBursts(Canvas c){
            long now=System.currentTimeMillis();
            for(int i=0;i<burstAt.length;i++)if(burstAt[i]>0&&now-burstAt[i]<500){
                float t=(now-burstAt[i])/500f;
                for(int k=0;k<8;k++){double a=k*Math.PI/4;float x=burstX[i]+(float)Math.cos(a)*t*25;float y=burstY[i]+(float)Math.sin(a)*t*25;rect(c,x,y,3,3,0xFFFFE78A);}
            }
        }
        void button(Canvas c,float x,float y,float w,float h,String label){
            rect(c,x,y+4,w,h,0xFF090F1D);rect(c,x,y,w,h,0xFF637EA2);
            rect(c,x+3,y+3,w-6,h-7,0xFF344B6C);
            centered(c,label,x+w/2,y+h/2+6,label.length()>3?12:25,0xFFF7F1E4);
        }
        void drawDie(Canvas c,float cx,float cy,float rot){
            int face=die;
            if(rot>0.01f)face=1+(((int)(rot*2.15f))%6);
            c.save();c.rotate(rot*180,cx,cy);
            float pulse=rot>0.01f?Math.abs((float)Math.sin(rot*3))*5:0;
            float size=72+pulse;
            round(c,cx-size/2+4,cy-size/2+7,size,size,11,0xFF080D18);
            round(c,cx-size/2,cy-size/2,size,size,10,0xFFB7B7A9);
            round(c,cx-size/2+3,cy-size/2+3,size-6,size-6,8,0xFFFFF5D9);
            rect(c,cx-size/2+8,cy-size/2+7,size-16,3,0xFFFFFFFF);
            rect(c,cx-size/2+7,cy-size/2+8,3,size-16,0xFFE1D9C5);
            float d=size*.22f,r=5.2f;
            float[][] spots={{-d,-d},{d,-d},{-d,d},{d,d},{0,0},{-d,0},{d,0}};
            int[][] layouts={{4},{0,3},{0,4,3},{0,1,2,3},{0,1,2,3,4},{0,1,2,3,5,6}};
            for(int idx:layouts[face-1]){float xx=cx+spots[idx][0],yy=cy+spots[idx][1];
                p.setColor(0xFF252D3A);p.setStyle(Paint.Style.FILL);p.setAntiAlias(false);
                c.drawCircle(xx+1,yy+1,r+1,p);p.setColor(0xFF343C49);c.drawCircle(xx,yy,r,p);
            }
            c.restore();
        }

        void drawFairy(Canvas c,float x,float y){
            float flap=(float)Math.sin(anim*19)*8;float yy=y+(float)Math.sin(anim*2.4f)*5;
            round(c,x-13,yy-9-flap*.35f,12,10,5,0xA9D9F4E8);round(c,x+2,yy-9+flap*.35f,12,10,5,0xA9D9F4E8);
            rect(c,x-3,yy-5,8,13,0xFFF4D9A2);rect(c,x-5,yy-11,12,9,0xFFBFE9C8);
            rect(c,x-2,yy-9,2,2,0xFF24352D);rect(c,x+3,yy-9,2,2,0xFF24352D);
            rect(c,x-1,yy+7,2,5,0xFF6D8B6B);rect(c,x+4,yy+7,2,5,0xFF6D8B6B);
            for(int i=0;i<3;i++){float a=anim*2+i*2.1f;rect(c,x+(int)(Math.cos(a)*15),yy+(int)(Math.sin(a)*12),2,2,0xFFFFE7A5);}
        }
        void drawIntro(Canvas c){
            if(titleBackground!=null){p.setColor(Color.WHITE);p.setAntiAlias(false);p.setFilterBitmap(false);c.drawBitmap(titleBackground,null,new Rect(0,0,360,640),p);rect(c,0,0,360,640,0x55203028);}else rect(c,0,0,360,640,0xFF203A35);rect(c,0,0,360,230,0xFF34594A);rect(c,0,230,360,410,0xFF263D35);
            for(int i=0;i<8;i++){int x=i*49-8;rect(c,x,215,8,170,0xFF493C2C);rect(c,x-18,185,44,42,0xFF315D45);rect(c,x-11,165,30,30,0xFF477453);rect(c,x-4,151,16,20,0xFF64845A);}
            rect(c,0,440,360,200,0xFF526348);for(int i=0;i<40;i++){int x=(i*83)%360,y=445+(i*29)%190;rect(c,x,y,5,3,0xFF71815A);}
            centered(c,"EL JUEGO LOCO EKISDE!",180,105,20,0xFFF3E8C9);
            centered(c,"✦ UNA AVENTURA DE MONEDAS ✦",180,139,10,0xFFC7D9B9);
            round(c,72,382,216,76,12,0xFF172820);button(c,82,374,196,64,"JUGAR");
            centered(c,"la conxa de la lora bienvenido",180,500,10,0xFFF2E5C9);
            centered(c,"que te diviertas hijole, caray",180,518,10,0xFFF2E5C9);
            centered(c,"TOCÁ JUGAR PARA COMENZAR",180,570,9,0xFFB8CBAF);
        }

        void drawChallenge(Canvas c){
            rect(c,0,0,360,640,0xE6081020);
            round(c,28,170,304,285,12,0xFF263651);
            centered(c,"EL DUELO FINAL",180,213,20,0xFFFFD76A);
            centered(c,"El mago acepta tu desafío.",180,245,12,0xFFE4EAF3);
            for(int i=0;i<12;i++){float a=anim+i*(float)Math.PI/6;int x=180+(int)(Math.cos(a)*112),y=320+(int)(Math.sin(a)*105);rect(c,x,y,3,3,0xFF9CEBD5);}
            drawDie(c,180,320,0);
            centered(c,"Tirá el dado para decidir",180,385,12,0xFFB9D8E4);
            button(c,88,410,184,48,"TIRAR DADO");
        }
        void drawRolling(Canvas c){
            rect(c,0,0,360,640,0xE6081020);
            centered(c,"¡EL MAGO TAMBIÉN JUEGA!",180,225,16,0xFFFFD76A);
            centered(c,"El destino está en tus manos...",180,253,11,0xFFE4EAF3);
            centered(c,"SUERTE, AVENTURERO",180,285,10,0xFFFFD878);
            drawDie(c,180,345,dieSpin);
            centered(c,"...",180,414,20,0xFFB9D8E4);
        }
        void drawEnd(Canvas c){
            rect(c,0,0,360,640,0xE6081020);
            round(c,25,180,310,280,12,0xFF263651);
            if(mode==1){
                centered(c,level<7?"¡NIVEL "+level+" SUPERADO!":"¡GANASTE!",180,232,level<3?20:30,0xFFFFD45C);
                centered(c,level<7?"El mago te deja pasar.":"¡Las monedas son tuyas!",180,265,13,0xFFB9F6D7);
                centered(c,level<7?"¡Siguiente desafío!":"¡Completaste los siete niveles!",180,289,11,0xFFE4EAF3);
            }else{
                centered(c,"¡TE GANÓ EL MAGO!",180,232,22,0xFFFF9B83);
                centered(c,"Salió "+die+".",180,265,15,0xFFE4EAF3);
                centered(c,"El nivel se reiniciará...",180,290,11,0xFFFFD6A0);
            }
            drawDie(c,180,355,0);
            if(mode==1)button(c,90,414,180,48,level<7?"NIVEL "+(level+1):"VOLVER AL NIVEL 1");
            if(mode==1)for(int i=0;i<18;i++){int x=(i*47+(int)(anim*22))%360,y=(i*31+(int)(anim*14))%560;rect(c,x,y,3,3,0xFFFFD878);}
        }

        @Override public boolean onTouchEvent(MotionEvent e){
            float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;
            int a=e.getActionMasked();
            if(mode==5){if(a==MotionEvent.ACTION_UP&&y>=360&&y<=470){stopIntroMusic();mode=0;last=System.currentTimeMillis();if(voiceReady)voice.speak("AY CARAY",TextToSpeech.QUEUE_FLUSH,null,"aycaray");ambientRequested=true;startAmbient();invalidate();}return true;}
            if(mode==3){
                if(a==MotionEvent.ACTION_UP&&y>=400&&y<=475&&x>=75&&x<=285){
                    die=1+rng.nextInt(6);dieSpin=0;rollAt=System.currentTimeMillis();mode=4;invalidate();
                }
                return true;
            }
            if(mode==1){if(a==MotionEvent.ACTION_UP){if(level<7)startLevel(level+1);else startLevel(1);}return true;}
            if(mode==2)return true;
            if(mode==4)return true;
            if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_MOVE){
                left=y>570&&x<100;right=y>570&&x>=100&&x<195;
                jumpHeld=false;
                if(a==MotionEvent.ACTION_DOWN&&y>570&&x>=245&&onGround){
                    vy=-570;onGround=false;playFx(jumpSound);speakJumpLine();
                }
                if(a==MotionEvent.ACTION_DOWN&&y>570&&x>=190&&x<245){
                    activateQuestion();return true;
                }
                return true;
            }
            if(a==MotionEvent.ACTION_UP){
                left=right=jumpHeld=false;
                return true;
            }
            return true;
        }
        @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();stopIntroMusic();if(introTrack!=null)introTrack.release();if(soundPool!=null)soundPool.release();if(voice!=null)voice.shutdown();if(tones!=null)tones.release();}
    }
}