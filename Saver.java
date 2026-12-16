package cz.domaci.televize;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.service.dreams.DreamService;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.SimpleDateFormat;
import java.net.*;
import org.json.*;

public final class Saver {
 final Main a;
 final Clock clock;
 final SharedPreferences p;
 int wakeKey=-1;
 final Runnable idle=()->start();
 Saver(Main owner){
  a=owner;p=a.prefs;clock=new Clock(a);clock.setVisibility(View.GONE);
  a.addContentView(clock,new ViewGroup.LayoutParams(-1,-1));
  clock.setOnClickListener(v->hide());
 }
 boolean showing(){return clock.getVisibility()==View.VISIBLE;}
 void arm(){
  a.timer.removeCallbacks(idle);
  int minutes=p.getInt("idle",2);
  if(a.active&&!showing()&&minutes>0)a.timer.postDelayed(idle,minutes*60000L);
 }
 void start(){
  if(!a.active||!a.hasWindowFocus())return;
  a.timer.removeCallbacks(idle);
  clock.setVisibility(View.VISIBLE);
  clock.begin();
 }
 void hide(){
  clock.stop();clock.setVisibility(View.GONE);arm();
 }
 boolean consume(KeyEvent e){
  int k=e.getKeyCode();
  if(showing()&&e.getAction()==KeyEvent.ACTION_DOWN){
   hide();wakeKey=k;
  }
  if(k==wakeKey){
   if(e.getAction()==KeyEvent.ACTION_UP)wakeKey=-1;
   return true;
  }
  if(e.getAction()==KeyEvent.ACTION_DOWN)wakeKey=-1;
  return false;
 }
 void menu(){
  int n=p.getInt("idle",2);
  new AlertDialog.Builder(a).setTitle("Spořič obrazovky").setItems(new String[]{
    "Spustit náhled","Lokalita počasí · "+p.getString("city","Praha"),
    "Nečinnost na ploše · "+(n==0?"vypnuto":n+" min"),
    "Jas spořiče · "+p.getInt("light",85)+" %","Systémový spořič Android TV","O počasí a soukromí"},
   (d,i)->{
    if(i==0)a.timer.postDelayed(this::start,350);
    if(i==1)find();
    if(i==2)choose("idle","Spustit po nečinnosti",new int[]{0,1,2,3,5,10,15,20,30}," min",2);
    if(i==3)choose("light","Jas obsahu",new int[]{25,40,60,75,85,100}," %",85);
    if(i==4)system();
    if(i==5)message("Počasí poskytuje Open-Meteo.com (CC BY 4.0), lokality GeoNames. Při hledání se odesílá název místa, pro počasí pouze zaokrouhlené souřadnice města. Poloha zařízení se nezjišťuje. Čas a datum odpovídají nastavení televize.");
   }).show();
 }
 void message(String s){if(a.active&&!a.isDestroyed())new AlertDialog.Builder(a).setMessage(s).setPositiveButton("OK",null).show();}
 void system(){
  new AlertDialog.Builder(a).setTitle("Spořič Android TV")
   .setMessage("Čas v launcheru platí jen na jeho ploše. Pokud se dříve spouští jiný systémový spořič, vyberte v Android TV „Moje televize – hodiny“ a nastavte také systémový čas nečinnosti.")
   .setPositiveButton("Otevřít nastavení",(d,i)->{
    try{a.startActivity(new Intent("android.settings.DREAM_SETTINGS"));}
    catch(Exception e){a.startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));}
   }).setNegativeButton("Zpět",null).show();
 }
 void choose(String key,String title,int[] nums,String unit,int def){
  String[] labels=new String[nums.length];int sel=0;
  for(int i=0;i<nums.length;i++){
   labels[i]=nums[i]==0?"Vypnuto":nums[i]+unit;
   if(nums[i]==p.getInt(key,def))sel=i;
  }
  new AlertDialog.Builder(a).setTitle(title).setSingleChoiceItems(labels,sel,(d,i)->{
   p.edit().putInt(key,nums[i]).apply();d.dismiss();arm();menu();
  }).show();
 }
 void find(){
  EditText f=new EditText(a);f.setSingleLine();f.setHint("Např. Brno");f.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
  AlertDialog search=new AlertDialog.Builder(a).setTitle("Vyhledat město").setView(f)
   .setNegativeButton("Zpět",null).setPositiveButton("Hledat",(d,i)->{
    String q=f.getText().toString().trim();
    if(q.length()<2||q.length()>90){message("Zadejte název města o délce 2 až 90 znaků.");return;}
    Toast.makeText(a,"Hledám lokalitu…",0).show();
    a.io.execute(()->{
     try{
      JSONArray arr=json("https://geocoding-api.open-meteo.com/v1/search?count=10&language=cs&name="+URLEncoder.encode(q,"UTF-8")).optJSONArray("results");
      if(arr==null||arr.length()==0){a.runOnUiThread(()->message("Město nenalezeno. Zkuste jiný název."));return;}
      String[] names=new String[arr.length()],cities=names.clone(),points=names.clone();
      for(int k=0;k<arr.length();k++){
       JSONObject o=arr.getJSONObject(k);cities[k]=o.getString("name");
       names[k]=cities[k]+" · "+o.optString("admin1","")+" · "+o.optString("country","");
       points[k]=String.format(Locale.ROOT,"%.2f,%.2f",o.getDouble("latitude"),o.getDouble("longitude"));
      }
      a.runOnUiThread(()->{
       if(a.active&&!a.isDestroyed())new AlertDialog.Builder(a).setTitle("Vyberte lokalitu").setItems(names,(dialog,k)->{
        p.edit().putString("city",cities[k]).putString("point",points[k]).remove("weather").remove("fetched").apply();
        menu();
       }).show();
      });
     }catch(Exception e){a.runOnUiThread(()->message("Hledání se nezdařilo. Zkontrolujte připojení k internetu."));}
    });
   }).create();
  f.setOnEditorActionListener((v,action,event)->{
   if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH||action==android.view.inputmethod.EditorInfo.IME_ACTION_DONE||
      (event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_DOWN)){
    search.getButton(AlertDialog.BUTTON_POSITIVE).performClick();return true;
   }
   return false;
  });
  search.show();
 }
 static JSONObject json(String url)throws Exception{
  HttpURLConnection h=(HttpURLConnection)new URL(url).openConnection();
  h.setConnectTimeout(6000);h.setReadTimeout(7000);
  try(InputStream in=h.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
   byte[] b=new byte[4096];int n;
   while((n=in.read(b))!=-1){if(out.size()+n>150000)throw new IOException();out.write(b,0,n);}
   return new JSONObject(out.toString("UTF-8"));
  }finally{h.disconnect();}
 }
 public static final class Dream extends DreamService {
  Clock clock;
  public void onAttachedToWindow(){
   super.onAttachedToWindow();setInteractive(false);setFullscreen(true);setScreenBright(false);
   clock=new Clock(this);setContentView(clock);
  }
  public void onDreamingStarted(){super.onDreamingStarted();clock.begin();}
  public void onDreamingStopped(){clock.stop();super.onDreamingStopped();}
 }
 static class Clock extends FrameLayout implements Runnable{
  static final ExecutorService net=Executors.newSingleThreadExecutor();
  final SharedPreferences p;
  final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
  final Locale cs=new Locale("cs","CZ");
  final SimpleDateFormat date=new SimpleDateFormat("EEEE d. MMMM",cs),hour=new SimpleDateFormat("HH",cs),minute=new SimpleDateFormat("mm",cs);
  final Typeface light=Typeface.create("sans-serif-thin",0),normal=Typeface.create("sans-serif-light",0);
  final int[][] pos={{0,0},{-204,-78},{176,68},{194,-76},{-160,72}};
  boolean running,busy;
  long retry;
  int index;
  final View face;
  long started,duration;
  float fromX,fromY,toX,toY;
  // Render the changing content separately from the stationary black background.
  Clock(Context c){
   super(c);p=c.getSharedPreferences("tv",0);setBackgroundColor(Color.BLACK);
   face=new View(c){
    @Override protected void onDraw(Canvas canvas){drawFace(canvas);}
   };
   addView(face,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
  }
  @Override protected void onMeasure(int w,int h){
   FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)face.getLayoutParams();
   lp.width=Math.round(MeasureSpec.getSize(w)*1100f/1600);
   lp.height=Math.round(MeasureSpec.getSize(h)*580f/900);
   super.onMeasure(w,h);
  }
  void begin(){
   stop();running=true;index=0;
   face.setTranslationX(0);face.setTranslationY(0);run();
  }
  void stop(){
   running=false;removeCallbacks(this);removeCallbacks(step);
   face.setLayerType(View.LAYER_TYPE_NONE,null);
  }
  // Sample elapsed time, not frame count. A slow TV can skip intermediate frames.
  final Runnable step=new Runnable(){
   public void run(){
    if(!running)return;
    long elapsed=SystemClock.uptimeMillis()-started;
    float t=duration<=0?1f:Math.min(1f,elapsed/(float)duration);
    float eased=t*t*(3-2*t);
    face.setTranslationX(Math.round(fromX+(toX-fromX)*eased));
    face.setTranslationY(Math.round(fromY+(toY-fromY)*eased));
    if(t<1)postDelayed(this,Math.min(50L,duration-elapsed));
    else face.setLayerType(View.LAYER_TYPE_NONE,null);
   }
  };
  void moveTo(int[] dest){
   removeCallbacks(step);
   fromX=face.getTranslationX();fromY=face.getTranslationY();
   toX=dest[0]*getWidth()/1600f;toY=dest[1]*getHeight()/900f;
   float scale=android.provider.Settings.Global.getFloat(getContext().getContentResolver(),
     android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f);
   duration=Math.min(30000L,Math.round(14000f*scale));
   if(duration>0)face.setLayerType(isHardwareAccelerated()?View.LAYER_TYPE_HARDWARE:View.LAYER_TYPE_SOFTWARE,null);
   started=SystemClock.uptimeMillis();step.run();
  }
  protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
  public void run(){
   if(!running)return;
   long now=System.currentTimeMillis();
   long age=now-p.getLong("fetched",0);
   if(!busy&&(age<0||age>=1800000)&&SystemClock.elapsedRealtime()>=retry){
    busy=true;String point=p.getString("point","50.09,14.42");
    net.execute(()->{
     try{
      String[] ll=point.split(",");
      JSONObject w=json("https://api.open-meteo.com/v1/forecast?latitude="+ll[0]+"&longitude="+ll[1]+"&current=temperature_2m,weather_code,is_day").getJSONObject("current");
      w.getDouble("temperature_2m");w.getInt("weather_code");w.getInt("is_day");
      post(()->{
       if(point.equals(p.getString("point","50.09,14.42")))p.edit().putString("weather",w.toString()).putLong("fetched",System.currentTimeMillis()).apply();
       busy=false;face.invalidate();
      });
     }catch(Exception e){post(()->{busy=false;retry=SystemClock.elapsedRealtime()+300000;face.invalidate();});}
    });
   }
   face.invalidate();postDelayed(this,60000-now%60000+50);
   if(index++>0)moveTo(pos[(index-1)%pos.length]);
  }
  void color(int c){ink.setColor(c);ink.setAlpha(p.getInt("light",85)*255/100);}
  void label(Canvas c,String s,float x,float y,float size,int col,boolean center,float max){
   ink.setStyle(Paint.Style.FILL);ink.setTypeface(size>150?light:normal);ink.setTextSize(size);
   ink.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);
   float w=ink.measureText(s);if(w>max)ink.setTextSize(size*max/w);
   color(col);c.drawText(s,x,y,ink);
  }
  static String desc(int code){
   if(code==0)return "Jasno";
   if(code==1)return "Skoro jasno";
   if(code==2)return "Polojasno";
   if(code==3)return "Zataženo";
   if(code<=48)return "Mlha";
   if(code<=57)return "Mrholení";
   if(code<=67)return "Déšť";
   if(code<=77||code==85||code==86)return "Sněžení";
   if(code<=82)return "Přeháňky";
   return "Bouřky";
  }
  void icon(Canvas c,int code,boolean day){
   c.save();c.translate(602,610);
   int gold=0xffffcf78,blue=0xff9ee3fc;
   ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(3.5f);ink.setStrokeCap(Paint.Cap.ROUND);color(gold);
   if(code<=2){
    c.save();c.translate(code==0?50:69,code==0?42:25);
    if(day){
     c.drawCircle(0,0,20,ink);
     for(int i=0;i<8;i++){c.drawLine(0,-29,0,-36,ink);c.rotate(45);}
    }else{
     Path moon=new Path();moon.moveTo(0,-26);moon.cubicTo(-47,-12,-15,49,29,8);moon.cubicTo(9,12,-5,-4,0,-26);c.drawPath(moon,ink);
     c.drawLine(20,-25,20,-13,ink);c.drawLine(14,-19,26,-19,ink);
    }
    c.restore();
   }
   if(code!=0){
    if(code>3)c.translate(4,-17);
    Path cloud=new Path();cloud.moveTo(22,74);cloud.cubicTo(0,74,0,44,21,43);cloud.cubicTo(24,7,69,12,70,44);cloud.cubicTo(94,35,102,74,78,74);cloud.close();
    ink.setStyle(Paint.Style.FILL);ink.setColor(Color.BLACK);c.drawPath(cloud,ink);
    ink.setStyle(Paint.Style.STROKE);color(blue);c.drawPath(cloud,ink);
    if(code>=95){color(gold);c.drawLine(53,81,43,94,ink);c.drawLine(43,94,55,94,ink);c.drawLine(55,94,45,107,ink);}
    else if(code>3&&code<=48){c.drawLine(16,85,80,85,ink);c.drawLine(32,96,70,96,ink);}
    else if(code>48)for(int x=29;x<84;x+=22){
     if((code>=71&&code<=77)||code>=85){c.drawLine(x,83,x,95,ink);c.drawLine(x-6,89,x+6,89,ink);}
     else c.drawLine(x,84,x-5,96,ink);
    }
   }
   c.restore();
  }
  void drawFace(Canvas c){
   c.save();c.scale(getWidth()/1600f,getHeight()/900f);c.translate(-250,-160);
   int white=0xffe6edf2,dim=0xffb3c9d8;
   Date now=new Date();TimeZone tz=TimeZone.getDefault();date.setTimeZone(tz);hour.setTimeZone(tz);minute.setTimeZone(tz);
   String d=date.format(now);
   label(c,d.substring(0,1).toUpperCase(cs)+d.substring(1),800,235,44,dim,true,1050);
   label(c,hour.format(now),601,522,304,white,true,325);
   label(c,minute.format(now),999,522,304,white,true,325);
   color(0xff79d8ec);c.drawCircle(800,384,9,ink);c.drawCircle(800,469,9,ink);
   long age=now.getTime()-p.getLong("fetched",0);
   try{
    if(age<0||age>=7200000)throw new IOException();
    JSONObject w=new JSONObject(p.getString("weather",""));
    int code=w.getInt("weather_code");
    icon(c,code,w.getInt("is_day")==1);
    label(c,Math.round(w.getDouble("temperature_2m"))+" °C",793,683,75,white,true,155);
    color(0xff486071);ink.setStrokeWidth(2);c.drawLine(890,621,890,694,ink);
    label(c,p.getString("city","Praha"),915,650,34,white,false,370);
    label(c,desc(code)+(age>=3600000?" · starší údaj":""),915,691,28,dim,false,370);
   }catch(Exception e){label(c,p.getString("city","Praha")+(busy?" · Načítám počasí…":" · Počasí nedostupné"),800,666,31,dim,true,860);}
   c.restore();
  }
 }
}
