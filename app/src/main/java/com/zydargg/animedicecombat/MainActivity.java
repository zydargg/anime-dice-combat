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
import java.util.HashMap;
import java.util.ArrayDeque;
import android.os.Handler;
import android.speech.tts.UtteranceProgressListener;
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
        final HashMap<String,Bitmap> sprites=new HashMap<>();
        Bitmap forestBackground,titleBackground,tileAtlas,detailsAtlas;
        SoundPool soundPool;
        int coinSound,jumpSound,winSound,loseSound,portalSound,ambientSound,explosionSound,ambientStream=0;
        AudioTrack introTrack;
        int questionPresses=0,questionLineIndex=0,jumpLineIndex=0;
        boolean fairyForm=false,redButtonLatched=false;
        boolean ambientReady=false,ambientRequested=false;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        float[][] platforms={{0,530,360,18},{0,465,175,14},{185,380,115,14},{25,295,130,14},{170,210,120,14},{255,130,105,14}};
        float[] platformBaseX=new float[0],platformAmplitude=new float[0],platformBaseY=new float[0],platformAmplitudeY=new float[0];
        float[][] coinStart={{80,438},{235,353},{90,268},{215,183},{245,102},{35,494},{265,438},{140,268}};
        int level=1;
        boolean[] coins=new boolean[8];
        float px=48,py=494,vx=0,vy=0;
        boolean left,right,jumpHeld,onGround=false;
        int collected=0,mode=5;
        ToneGenerator tones;
        TextToSpeech voice;
        boolean voiceReady=false,questionPapayaNext=false,jumpJoderNext=false,voiceSpeaking=false;
        final ArrayDeque<VoiceLine> voiceQueue=new ArrayDeque<>();
        final Handler voiceHandler=new Handler(android.os.Looper.getMainLooper());
        final Runnable voiceIdle=new Runnable(){@Override public void run(){voiceQueue.clear();}};
        class VoiceLine{final String text;final float volume,pitch;VoiceLine(String t,float v,float pitch){text=t;volume=v;this.pitch=pitch;}}
        long last=0,transitionAt=0,endAt=0;
        float anim=0;
        boolean bossAlive=false;
        int bossHp=0;
        float bossX=270,bossY=472,bossV=-48;
        // Enemigos y proyectiles: el mago dispara a ambos lados cada dos segundos.
        final float[] vampX=new float[5],vampY=new float[5],vampV=new float[5];
        final boolean[] vampAlive=new boolean[5],vampVertical=new boolean[5];
        final float[] vampBaseY=new float[5];
        final float[] fireX=new float[8],fireY=new float[8],fireVX=new float[8],fireVY=new float[8];
        final boolean[] fireActive=new boolean[8];
        long nextFireAt=0;
        final float[] burstX=new float[8],burstY=new float[8];
        final long[] burstAt=new long[8];
        final float[] vampBurstX=new float[5],vampBurstY=new float[5];
        final long[] vampBurstAt=new long[5];
        float bossJumpHeight=0;long nextBossJumpAt=0,bossJumpStartedAt=0;
        String message="¡Juntá las 8 monedas!";
        float scale=1,ox=0,oy=0;

        Game(){super(MainActivity.this);setFocusable(true);loadSprites();
            try{tones=new ToneGenerator(AudioManager.STREAM_MUSIC,32);}catch(Exception ignored){}
            soundPool=new SoundPool.Builder().setMaxStreams(8).build();
            soundPool.setOnLoadCompleteListener((pool,id,status)->{if(status==0&&id==ambientSound){ambientReady=true;if(ambientRequested)startAmbient();}});
            coinSound=loadSound("coin.wav");jumpSound=loadSound("jump.wav");winSound=loadSound("win.wav");loseSound=loadSound("lose.wav");portalSound=loadSound("portal.wav");ambientSound=loadSound("forest_ambience.wav");explosionSound=loadSound("explosion.wav");
            voice=new TextToSpeech(MainActivity.this,status->{if(status==TextToSpeech.SUCCESS){voice.setLanguage(new Locale("es","ES"));voice.setSpeechRate(0.88f);voice.setOnUtteranceProgressListener(new UtteranceProgressListener(){@Override public void onStart(String id){} @Override public void onDone(String id){voiceHandler.post(()->{if("boss_death".equals(id))voice.setPitch(1.0f);voiceSpeaking=false;speakNextQueuedLine();});} @Override public void onError(String id){voiceHandler.post(()->{if("boss_death".equals(id))voice.setPitch(1.0f);voiceSpeaking=false;speakNextQueuedLine();});}});voiceReady=true;}});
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
            else if(level==7){platforms=new float[][]{{0,530,360,18},{10,465,58,14},{95,400,58,14},{185,335,58,14},{275,270,58,14},{200,205,65,14},{100,140,65,14},{10,82,92,14}};coinStart=new float[][]{{38,438},{124,373},{214,308},{304,243},{232,178},{132,113},{42,55},{170,373}};}
            else if(level==8){platforms=new float[][]{{0,530,360,18},{8,465,58,14},{95,395,62,14},{205,330,58,14},{285,265,62,14},{195,200,62,14},{85,135,62,14},{225,70,125,14}};coinStart=new float[][]{{36,438},{126,368},{236,303},{316,238},{226,173},{116,108},{286,43},{175,368}};}
            else if(level==9){platforms=new float[][]{{0,530,360,18},{20,465,62,14},{120,400,62,14},{230,335,62,14},{130,270,62,14},{20,205,62,14},{125,140,62,14},{245,75,105,14}};coinStart=new float[][]{{50,438},{150,373},{260,308},{160,243},{50,178},{155,113},{295,48},{190,373}};}
            else if(level==10){platforms=new float[][]{{0,530,360,18},{8,465,62,14},{95,405,62,14},{190,345,62,14},{275,285,62,14},{195,225,62,14},{105,165,62,14},{18,105,62,14},{145,48,75,14}};coinStart=new float[][]{{38,438},{126,378},{221,318},{306,258},{226,198},{136,138},{48,78},{182,21}};}else{platforms=new float[][]{{0,530,360,18},{12,462,50,14},{92,394,48,14},{170,326,48,14},{252,258,48,14},{180,190,48,14},{90,122,48,14},{235,54,110,14}};coinStart=new float[][]{{38,430},{116,362},{194,294},{276,226},{204,158},{114,90},{284,22},{160,362}};}
            bossAlive=level==10;bossHp=bossAlive?3:0;bossX=270;bossY=472;bossV=-48;bossJumpHeight=0;bossJumpStartedAt=0;nextBossJumpAt=System.currentTimeMillis()+3000;transitionAt=0;
            platformBaseX=new float[platforms.length];platformAmplitude=new float[platforms.length];platformBaseY=new float[platforms.length];platformAmplitudeY=new float[platforms.length];
            for(int i=0;i<platforms.length;i++){platformBaseX[i]=platforms[i][0];platformBaseY[i]=platforms[i][1];if(level==8&&i>0&&i<platforms.length-1&&i%2==0)platformAmplitude[i]=28;if(level==9&&i>0&&i<platforms.length-1&&i%2==1)platformAmplitudeY[i]=24;if(level==10&&i>0&&i<platforms.length-1){if(i%2==0)platformAmplitude[i]=18;if(i%2==1)platformAmplitudeY[i]=16;}if(level>=11&&i>0&&i<platforms.length-1){if(i%2==0)platformAmplitude[i]=27;if(i%2==1)platformAmplitudeY[i]=22;}}
            px=48;py=494;vx=vy=0;left=right=jumpHeld=false;onGround=true;collected=0;coins=new boolean[8];mode=0;redButtonLatched=false;for(int i=0;i<8;i++)burstAt[i]=0;for(int i=0;i<5;i++)vampBurstAt[i]=0;
            for(int i=0;i<vampAlive.length;i++){vampAlive[i]=i<(level>=9?5:Math.min(level,4));vampX[i]=42+i*68;int pi=Math.min(1+i,platforms.length-1);vampY[i]=platforms[pi][1]-31;vampBaseY[i]=vampY[i];vampVertical[i]=level>=6&&(i==1||i==3||i==4);vampV[i]=(i%2==0?1:-1)*(62+i*13+(level-1)*7);if(level>=11)vampVertical[i]=true;}
            for(int i=0;i<8;i++)fireActive[i]=false;nextFireAt=System.currentTimeMillis()+2000;
            message="¡Juntá las 8 monedas y buscá el portal!";last=System.currentTimeMillis();invalidate();
        }
        void reset(){startLevel(level);}
        void enqueueButtonVoice(String line,float volume){if(!voiceReady)return;voiceQueue.addLast(new VoiceLine(line,volume,1.0f));voiceHandler.removeCallbacks(voiceIdle);voiceHandler.postDelayed(voiceIdle,3500);speakNextQueuedLine();}
        void enqueueBossDeathVoice(){if(!voiceReady)return;voiceHandler.removeCallbacks(voiceIdle);voiceQueue.addFirst(new VoiceLine("aaaaa pero me cago en todo",0.96f,0.78f));speakNextQueuedLine();}
        void speakNextQueuedLine(){if(!voiceReady||voiceSpeaking||voiceQueue.isEmpty())return;VoiceLine next=voiceQueue.removeFirst();android.os.Bundle b=new android.os.Bundle();b.putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME,next.volume);voice.setPitch(next.pitch);voiceSpeaking=true;voice.speak(next.text,TextToSpeech.QUEUE_FLUSH,b,next.pitch<1.0f?"boss_death":"button_voice_"+System.nanoTime());}
        void speakJumpLine(){String[] lines={"ay caray","joder hombre","porque hay que ser torero","mi abuelita se las arregla mucho mejor","Waaa demonio maldito","ay, me tire un pedorrito","al infinito y más allá","Estos vampiritos del orto","Fuego para todos imbéciles","por la horda","ya quiero irme a mi casa a cagar","Hongo porongo","juega bien manco","me pica la raja"};String line=lines[jumpLineIndex%lines.length];jumpLineIndex++;enqueueButtonVoice(line,0.88f);}
        void speakQuestion(){String[] lines={"hoy fui al pelotero","dame la papaia","voy a destruir el universo","ay ay me picó un mosquito","Santos saltamontes","mi papá me pegaba con un fierro","Ayer me caí a un pozo","Perdí la casa apostando","kiero mi papaya maldita sea","salchipapa","qué bien me vendría una escopeta","¿dónde está el baño?","me tire otro pedorrito perdón"};String line=lines[questionLineIndex%lines.length];questionLineIndex++;enqueueButtonVoice(line,0.9f);}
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
            if(mode==1&&level<10&&transitionAt>0&&now>=transitionAt){startLevel(level+1);}
            if(mode==2&&endAt>0&&now>=endAt){mode=6;last=now;}
            if(mode==5){drawIntro(real);drawFairy(real,180,350);real.restore();postInvalidateDelayed(40);return;}
            if(mode==2){drawThankYou(real);drawFairy(real,180,385);real.restore();postInvalidateDelayed(40);return;}
            if(mode==6){drawContinueLevel11(real);real.restore();postInvalidateDelayed(40);return;}
            drawWorld(real);
            if(mode==1)drawEnd(real);
            drawFairy(real,55,405);
            real.restore();
            if(mode==0||mode==1)postInvalidateDelayed(16);
        }

        void update(float dt){
            for(int i=0;i<platforms.length;i++){float oldX=platforms[i][0],oldY=platforms[i][1];float newX=platformBaseX[i]+(float)Math.sin(anim*1.35+i*1.7)*platformAmplitude[i];float newY=platformBaseY[i]+(float)Math.sin(anim*1.15+i*1.3)*platformAmplitudeY[i];if(onGround&&Math.abs((py+36)-oldY)<2&&px+28>oldX&&px<oldX+platforms[i][2]){px+=newX-oldX;py+=newY-oldY;}platforms[i][0]=newX;platforms[i][1]=newY;}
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
            if(bossAlive){bossX+=bossV*dt;if(bossX<18){bossX=18;bossV=Math.abs(bossV);}if(bossX>298){bossX=298;bossV=-Math.abs(bossV);}if(now>=nextBossJumpAt){bossJumpStartedAt=now;nextBossJumpAt=now+3000;}if(bossJumpStartedAt>0){float jt=(now-bossJumpStartedAt)/650.0f;bossJumpHeight=jt<1?52.0f*4*jt*(1-jt):0;}}
            if(now>=nextFireAt){
                for(int dir=-1;dir<=1;dir+=2){int slot=-1;for(int k=0;k<fireActive.length;k++)if(!fireActive[k]){slot=k;break;}if(slot>=0){fireActive[slot]=true;fireX[slot]=px+14;fireY[slot]=py+17;fireVX[slot]=fairyForm?0:dir*270;fireVY[slot]=fairyForm?dir*270:0;}}
                nextFireAt=now+2000;
            }
            for(int i=0;i<fireActive.length;i++)if(fireActive[i]){fireX[i]+=fireVX[i]*dt;fireY[i]+=fireVY[i]*dt;if(fireX[i]<-18||fireX[i]>378||fireY[i]<-18||fireY[i]>658){fireActive[i]=false;continue;}for(int v=0;v<vampAlive.length;v++)if(vampAlive[v]){float dx=fireX[i]-(vampX[v]+12),dy=fireY[i]-(vampY[v]+15);if(dx*dx+dy*dy<22*22){vampAlive[v]=false;fireActive[i]=false;vampBurstX[v]=vampX[v]+12;vampBurstY[v]=vampY[v]+14;vampBurstAt[v]=now;playFx(explosionSound);break;}}if(fireActive[i]&&bossAlive){float dx=fireX[i]-(bossX+22),dy=fireY[i]-(bossY+25);if(dx*dx+dy*dy<31*31){bossHp--;fireActive[i]=false;playFx(bossHp<=0?winSound:coinSound);if(bossHp<=0){bossAlive=false;message="¡JEFE DERROTADO!";enqueueBossDeathVoice();}}}}
            for(int i=0;i<vampAlive.length;i++)if(vampAlive[i]){vampX[i]+=vampV[i]*dt;if(vampX[i]<8){vampX[i]=8;vampV[i]=Math.abs(vampV[i]);}if(vampX[i]>340){vampX[i]=340;vampV[i]=-Math.abs(vampV[i]);}if(vampVertical[i])vampY[i]=vampBaseY[i]+(float)Math.sin(anim*2.2+i*1.7)*42;float dx=px+14-(vampX[i]+12),dy=py+18-(vampY[i]+15);if(dx*dx+dy*dy<25*25){playFx(loseSound);reset();return;}}
            if(bossAlive&&px+26>bossX+7&&px+4<bossX+38&&py+36>bossY-bossJumpHeight+2&&py<bossY-bossJumpHeight+47){playFx(loseSound);reset();return;}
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
            if(touchingPortal){if(collected==8&&!bossAlive){left=right=jumpHeld=false;playFx(portalSound);playFx(winSound);if(level==10){mode=2;endAt=now+5000;if(voiceReady)voice.speak("Gracias por jugar. Invitame a comer papafritas",TextToSpeech.QUEUE_ADD,null,"final_thanks");}else{mode=1;transitionAt=now+2000;}message="¡Nivel superado!";}else if(bossAlive)message="¡Derrotá al jefe! "+bossHp+" golpes restantes.";else message="Te faltan "+(8-collected)+" monedas.";}
            boolean onRedButton=px+28>302&&px<330&&py+36>=510&&py+36<=538;
            if(onRedButton&&!redButtonLatched){redButtonLatched=true;activateQuestion();}if(!onRedButton)redButtonLatched=false;
        }

        void drawWorld(Canvas c){
            // Original painted forest backdrop, with the animated game layer drawn above it.
            if(forestBackground!=null){p.setColor(Color.WHITE);p.setAntiAlias(false);p.setFilterBitmap(false);c.drawBitmap(forestBackground,null,new Rect(0,0,360,640),p);}else rect(c,0,0,360,640,0xFF111B38);
            // Cada nivel recibe una paleta ambiental propia sin alterar los sprites ni la jugabilidad.
            if(level==2)rect(c,0,0,360,640,0x443B78B8);else if(level==3)rect(c,0,0,360,640,0x44D18A39);else if(level==4)rect(c,0,0,360,640,0x554D347F);else if(level==5)rect(c,0,0,360,640,0x553A7C66);else if(level==6)rect(c,0,0,360,640,0x555C6D91);else if(level==7)rect(c,0,0,360,640,0x665B3B79);else if(level==8)rect(c,0,0,360,640,0x66408C91);else if(level==9)rect(c,0,0,360,640,0x665C3044);else if(level==10)rect(c,0,0,360,640,0xAA180F27);else if(level>=11)rect(c,0,0,360,640,0xAA351C42);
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
            drawPortal(c);drawMagicEffects(c);drawVampires(c);drawVampireBursts(c);if(bossAlive)drawBoss(c);drawFireballs(c);
            // HUD panel.
            rect(c,9,9,342,53,0xFF080F20);rect(c,12,12,336,47,0xFF263651);
            text(c,"NIVEL "+level,20,31,11,0xFF9CEBD5);text(c,"MONEDAS",112,31,11,0xFFFFE6A1);text(c,collected+"/8",205,31,14,0xFFFFD45C);if(level==10&&bossAlive)centered(c,"JEFE "+bossHp+"/3",290,51,10,0xFFFF7777);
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
            if(level>=8)centered(c,"PLATAFORMAS MOVILES",180,76,9,0xFFFFD58A);
            if(bossAlive)centered(c,"JEFE FINAL: 3 IMPACTOS DE BOLA DE FUEGO",180,93,8,0xFFFFA5A5);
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
            for(int i=0;i<vampAlive.length;i++)if(vampAlive[i]){float x=vampX[i],y=vampY[i],flap=(float)Math.sin(anim*17+i)*4;round(c,x-5,y+5-flap,12,10,5,0xFF51416D);round(c,x+16,y+5+flap,12,10,5,0xFF51416D);rect(c,x+4,y+4,17,20,0xFF352342);rect(c,x+6,y,14,14,0xFFE0C5B8);rect(c,x+7,y+8,4,3,0xFFFF3D4F);rect(c,x+16,y+8,4,3,0xFFFF3D4F);rect(c,x+7,y+14,13,9,0xFF1E172B);rect(c,x+8,y+19,4,6,0xFFECE2D6);rect(c,x+16,y+19,4,6,0xFFECE2D6);rect(c,x+9,y+1,3,5,0xFFECE2D6);rect(c,x+17,y+1,3,5,0xFFECE2D6);}
        }
        void drawBoss(Canvas c){
            float x=bossX,y=bossY-bossJumpHeight,flap=(float)Math.sin(anim*12)*5;
            round(c,x-9,y+7-flap,18,15,7,0xFF30233F);round(c,x+34,y+7+flap,18,15,7,0xFF30233F);
            rect(c,x+7,y+9,31,34,0xFF54253D);rect(c,x+10,y+2,25,24,0xFF9A5360);
            rect(c,x+11,y-2,7,12,0xFFE8D9C5);rect(c,x+28,y-2,7,12,0xFFE8D9C5);
            rect(c,x+13,y+11,6,5,0xFFFFD34F);rect(c,x+27,y+11,6,5,0xFFFFD34F);
            rect(c,x+19,y+20,10,4,0xFF241827);rect(c,x+20,y+29,8,7,0xFFE8D9C5);
            rect(c,x+2,y+39,14,8,0xFF29233C);rect(c,x+29,y+39,14,8,0xFF29233C);
            for(int i=0;i<bossHp;i++)rect(c,x+8+i*10,y-12,7,5,0xFFFF5B63);
        }
        void drawFireballs(Canvas c){
            for(int i=0;i<fireActive.length;i++)if(fireActive[i]){float x=fireX[i],y=fireY[i],f=(float)Math.sin(anim*24+i)*2; p.setColor(0xFFFF5A18);p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,8+f,p);p.setColor(0xFFFFC247);c.drawCircle(x,y,5,p);p.setColor(0xFFFFF0A0);c.drawCircle(x-fireVX[i]*.018f,y-fireVY[i]*.018f,2.5f,p);rect(c,x-(fireVX[i]*.035f)-3,y-(fireVY[i]*.035f)-2,5,4,0xFFFF7B24);}
        }
        void drawVampireBursts(Canvas c){long now=System.currentTimeMillis();for(int i=0;i<vampBurstAt.length;i++)if(vampBurstAt[i]>0&&now-vampBurstAt[i]<460){float t=(now-vampBurstAt[i])/460f;for(int k=0;k<12;k++){double a=k*Math.PI/6;float r=5+t*27;float x=vampBurstX[i]+(float)Math.cos(a)*r;float y=vampBurstY[i]+(float)Math.sin(a)*r;int col=(k%3==0)?0xFFFFF2A0:(k%3==1?0xFFFF8A28:0xFFE83C28);round(c,x-2,y-2,4,4,2,col);}p.setColor(0x99FF9A35);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawCircle(vampBurstX[i],vampBurstY[i],8+t*20,p);p.setStyle(Paint.Style.FILL);}}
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

        void drawThankYou(Canvas c){rect(c,0,0,360,640,0xFF101A2B);for(int i=0;i<34;i++){float x=(i*67+anim*18)%360,y=(i*41+anim*11)%640;rect(c,x,y,3,3,0xFFFFD878);}round(c,24,170,312,290,18,0xFF263651);centered(c,"Gracias por jugar..",180,240,21,0xFFFFE2A1);centered(c,"Invitame a comer",180,292,17,0xFFB9F6D7);centered(c,"papafritas",180,321,22,0xFFFFD45C);centered(c,"♥",180,359,25,0xFFFF8E9B);centered(c,"Hecha por Satyasevak",180,405,11,0xFFE4EAF3);centered(c,"y Elelial",180,423,11,0xFFE4EAF3);}

        void drawContinueLevel11(Canvas c){rect(c,0,0,360,640,0xFF101A2B);for(int i=0;i<34;i++){float x=(i*67+anim*18)%360,y=(i*41+anim*11)%640;rect(c,x,y,3,3,0xFFFFD878);}round(c,24,150,312,330,18,0xFF263651);centered(c,"¡LA AVENTURA SIGUE!",180,210,19,0xFFFFD45C);centered(c,"Nivel 10 completado",180,248,13,0xFFB9F6D7);centered(c,"¿Te animás al nivel 11?",180,280,13,0xFFE4EAF3);centered(c,"DIFICULTAD: ALTA",180,316,15,0xFFFF8D8D);button(c,62,365,236,55,"CONTINUAR NIVEL 11");centered(c,"Hecha por Satyasevak y Elelial",180,447,9,0xFFD7DFEA);}

        void drawEnd(Canvas c){
            rect(c,0,0,360,640,0xE6081020);
            round(c,25,180,310,280,12,0xFF263651);
            if(level<10){
                centered(c,"¡NIVEL "+level+" SUPERADO!",180,232,20,0xFFFFD45C);
                centered(c,"El mago te deja pasar.",180,265,13,0xFFB9F6D7);
                centered(c,"¡Siguiente desafío!",180,289,11,0xFFE4EAF3);
                button(c,90,414,180,48,"NIVEL "+(level+1));
            }else{
                centered(c,"¡GANASTE!",180,232,30,0xFFFFD45C);
                centered(c,"¡Completaste los diez niveles!",180,265,12,0xFFB9F6D7);
                centered(c,"La aventura ha terminado.",180,289,11,0xFFE4EAF3);
                button(c,90,414,180,48,"VOLVER A JUGAR");
            }
            for(int i=0;i<18;i++){int x=(i*47+(int)(anim*22))%360,y=(i*31+(int)(anim*14))%560;rect(c,x,y,3,3,0xFFFFD878);}
        }

        @Override public boolean onTouchEvent(MotionEvent e){
            float x=(e.getX()-ox)/scale,y=(e.getY()-oy)/scale;
            int a=e.getActionMasked();
            if(mode==5){if(a==MotionEvent.ACTION_UP&&y>=360&&y<=470){stopIntroMusic();mode=0;last=System.currentTimeMillis();if(voiceReady)voice.speak("AY CARAY",TextToSpeech.QUEUE_FLUSH,null,"aycaray");ambientRequested=true;startAmbient();invalidate();}return true;}
            if(mode==1){if(a==MotionEvent.ACTION_UP&&level>=10)startLevel(1);return true;}
            if(mode==2)return true;
            if(mode==6){if(a==MotionEvent.ACTION_UP&&x>=45&&x<=315&&y>=350&&y<=435)startLevel(11);return true;}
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