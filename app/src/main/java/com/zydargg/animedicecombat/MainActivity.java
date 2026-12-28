package com.zydargg.animedicecombat;

import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
    final String[] fighters={"AKIRA ⚡","SAKURA 🌸","KAI 🔥","YUMI ❄️","REN 🌙","HANA 🐉"};
    int hp1=10,hp2=10,turn=0,mode=1,idx1=0,idx2=1;
    Random random=new Random();
    LinearLayout root,arena;
    TextView status,leftHp,rightHp,die;
    int pink=Color.rgb(255,125,185), dark=Color.rgb(22,18,38);
    public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(dark); getWindow().setNavigationBarColor(dark); menu();}
    GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(radius);return d;}
    TextView txt(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setGravity(17);t.setPadding(12,10,12,10);return t;}
    Button btn(String s){Button b=new Button(this);b.setText(s);b.setTextColor(Color.WHITE);b.setAllCaps(false);b.setBackground(bg(Color.rgb(125,62,135),24));return b;}
    void base(String title){root=new LinearLayout(this);root.setOrientation(1);root.setPadding(18,18,18,18);root.setGravity(Gravity.CENTER);root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(28,20,48),Color.rgb(78,35,75),Color.rgb(22,18,38)}));setContentView(root); TextView h=txt("🌸 "+title+" 🌸",27,Color.WHITE);root.addView(h);}
    void menu(){base("ANIME DICE COMBAT"); TextView sub=txt("DOS DESTINOS. UN DADO. UNA BATALLA.",13,0xFFFFC9E4);root.addView(sub); TextView intro=txt("Elegí cómo querés combatir",18,Color.WHITE);root.addView(intro); Button solo=btn("⚔  Un jugador vs CPU");root.addView(solo);solo.setOnClickListener(v->{mode=1;start();}); Button duo=btn("⚔  Dos jugadores");root.addView(duo);duo.setOnClickListener(v->{mode=2;start();}); TextView hint=txt("Cada luchador empieza con 10 HP. El dado decide el daño (1–6).",14,0xFFE8D8EA);root.addView(hint);}
    void start(){hp1=hp2=10;turn=0;idx1=random.nextInt(6);do{idx2=random.nextInt(6);}while(idx2==idx1);battle();}
    void battle(){base("ARENA DE COMBATE"); TextView blossom=txt("✿     🌸     ✿     🌸     ✿",22,pink);root.addView(blossom); LinearLayout fightersRow=new LinearLayout(this);fightersRow.setOrientation(0);fightersRow.setGravity(Gravity.CENTER);root.addView(fightersRow);LinearLayout a=new LinearLayout(this);a.setOrientation(1);a.setBackground(bg(0x553D234E,22));LinearLayout b=new LinearLayout(this);b.setOrientation(1);b.setBackground(bg(0x553D234E,22));fightersRow.addView(a,new LinearLayout.LayoutParams(0,-2,1));fightersRow.addView(b,new LinearLayout.LayoutParams(0,-2,1));a.addView(txt(fighters[idx1],22,Color.WHITE));b.addView(txt(fighters[idx2],22,Color.WHITE));leftHp=txt("❤️ "+hp1+" / 10 HP",17,0xFFFFC0D9);rightHp=txt("❤️ "+hp2+" / 10 HP",17,0xFFFFC0D9);a.addView(leftHp);b.addView(rightHp);die=txt("🎲  ?",46,Color.WHITE);root.addView(die);status=txt(mode==1?"Tu turno: tirá el dado":"Turno del jugador 1",17,Color.WHITE);root.addView(status);Button roll=btn("🎲  TIRAR EL DADO");root.addView(roll);roll.setOnClickListener(v->roll());Button back=btn("Volver al menú");root.addView(back);back.setOnClickListener(v->menu());}
    void roll(){if(hp1<=0||hp2<=0)return;int n=1+random.nextInt(6);die.setText("🎲  "+n);if(turn%2==0){hp2=Math.max(0,hp2-n);status.setText(fighters[idx1]+" ataca: -"+n+" HP");}else{hp1=Math.max(0,hp1-n);status.setText(fighters[idx2]+" ataca: -"+n+" HP");}leftHp.setText("❤️ "+hp1+" / 10 HP");rightHp.setText("❤️ "+hp2+" / 10 HP");turn++;if(hp1==0||hp2==0){String winner=hp1>0?fighters[idx1]:fighters[idx2];String loser=hp1==0?fighters[idx1]:fighters[idx2];new Handler().postDelayed(()->{new AlertDialog.Builder(this).setTitle("🏆 VICTORIA").setMessage("¡"+winner+" gana!\n\n"+loser+" cayó en combate.").setCancelable(false).setPositiveButton("Otra batalla",(d,w)->start()).setNegativeButton("Menú",(d,w)->menu()).show();},450);}else if(mode==1&&turn%2==1){status.setText("Turno de "+fighters[idx2]+" (CPU)…");new Handler().postDelayed(()->{if(hp1>0&&hp2>0)roll();},850);}else status.setText(mode==1?"Tu turno: tirá el dado":"Turno del jugador "+(turn%2==0?"1":"2"));}
}
