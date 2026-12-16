package cz.domaci.televize;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.Toast;
import android.util.Log;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;
import java.text.SimpleDateFormat;
import javax.net.ssl.HttpsURLConnection;

public class Main extends Activity {
 static final String[] PK={"cz.tvprogram.lepsitv","com.netflix.ninja","com.wbd.stream","cz.ceskatelevize.ivysilani.tvapp"};
 static final String[] NAME={"Lepší.TV","Netflix","HBO Max","ČT iVysílání"};
 static final int[] ACC={0xff39caff,0xffff424b,0xffae90ff,0xffff528c};
 static final String READ="android.permission.READ_TV_LISTINGS";
 static class Card {
  String title,url,link;
  volatile Bitmap image;
  Card(String t,String u,String l){title=t;url=u;link=l;}
 }
 static class Row extends ArrayList<Card>{int offset;}
 Row[] rows={new Row(),new Row(),new Row(),new Row()};
 ExecutorService io=Executors.newFixedThreadPool(3);
 Screen screen;
 int row=0,col=0;
 long last;
 boolean active,asked;
 SharedPreferences prefs;
 Handler timer=new Handler(Looper.getMainLooper());
 Runnable tick=new Runnable(){public void run(){
  screen.invalidate();
  if(SystemClock.elapsedRealtime()-last>7200000)refresh();
  timer.postDelayed(this,30000);
 }};
 public void onCreate(Bundle state){
  super.onCreate(state);prefs=getSharedPreferences("tv",0);
  screen=new Screen();setContentView(screen);
 }
 boolean allowed(){return checkSelfPermission(READ)==0;}
 protected void onResume(){
  super.onResume();active=true;
  if(!allowed()&&!asked){asked=true;requestPermissions(new String[]{READ},1);}
  if(last==0||SystemClock.elapsedRealtime()-last>7200000)refresh();
  timer.post(tick);
 }
 protected void onPause(){active=false;timer.removeCallbacks(tick);super.onPause();}
 protected void onDestroy(){io.shutdownNow();super.onDestroy();}
 protected void onNewIntent(Intent i){row=col=0;screen.invalidate();}
 public void onRequestPermissionsResult(int n,String[] p,int[] g){if(allowed())refresh();}
 void refresh(){
  last=SystemClock.elapsedRealtime();
  if(allowed())io.execute(()->{
   Row[] data={new Row(),new Row(),new Row()};
   try(Cursor c=getContentResolver().query(Uri.parse("content://android.media.tv/preview_program"),
      new String[]{"package_name","title","poster_art_uri","intent_uri","weight"},null,null,"weight DESC")){
    while(c.moveToNext()){
     int r=Arrays.asList(PK).indexOf(c.getString(0));
     if(r<0||r>=3||c.isNull(1)||c.isNull(3))continue;
     data[r].add(new Card(c.getString(1),c.getString(2),c.getString(3)));
    }
    for(int r=0;r<3;r++)publish(r,data[r]);
   }catch(Exception e){Log.w("MojeTV","TV "+e.getClass());}
  });
  if(prefs.getBoolean("ct",true))io.execute(this::ct);
 }
 void publish(int r,Row list){
  runOnUiThread(()->{
   if(isDestroyed()||(r==3&&!prefs.getBoolean("ct",true)))return;
   Log.i("MojeTV","row "+r+" count "+list.size());
   rows[r]=list;
   if(row==r+1)col=Math.min(col,Math.max(0,list.size()-1));
   repaint();
  });
 }
 byte[] fetch(String url,int limit)throws Exception{
  Uri u=Uri.parse(url);HttpsURLConnection h=null;
  try{
   InputStream stream;
   if("content".equals(u.getScheme()))stream=getContentResolver().openInputStream(u);
   else{
    if(!"https".equals(u.getScheme()))throw new IOException();
    h=(HttpsURLConnection)new java.net.URL(url).openConnection();
    h.setConnectTimeout(5000);h.setReadTimeout(7000);
    h.setRequestProperty("Accept-Language","cs-CZ");
    stream=h.getInputStream();
   }
   try(InputStream in=stream;ByteArrayOutputStream out=new ByteArrayOutputStream()){
    byte[] buf=new byte[16384];int n;
    while((n=in.read(buf))!=-1){if(out.size()+n>limit)throw new IOException();out.write(buf,0,n);}
    return out.toByteArray();
   }
  }finally{if(h!=null)h.disconnect();}
 }
 void ct(){
  try{
   String html=new String(fetch("https://www.ceskatelevize.cz/ivysilani/",4000000),"UTF-8");
   int start=html.indexOf("iVysílání doporučuje</h2>");
   if(start<0)throw new IOException();
   int end=html.indexOf("</section>",start);
   Row cards=new Row();
   for(String part:html.substring(start,end).split("data-testid=\"programme-card\"")){
    Matcher t=Pattern.compile("<h3[^>]*>([^<]+)</h3>").matcher(part);
    Matcher img=Pattern.compile("src=\"(https://ctfs[.]ceskatelevize[.]cz/[^\"]+)\"").matcher(part);
    if(t.find()&&img.find())cards.add(new Card(android.text.Html.fromHtml(t.group(1),0).toString(),img.group(1).replace("&amp;","&"),null));
    if(cards.size()==12)break;
   }
   publish(3,cards);
  }catch(Exception e){Log.w("MojeTV","CT "+e.getClass());}
 }
 void load(Card card,int r){
  if(card.url==null||card.image!=null||!loading.add(card))return;
  io.execute(()->{
   try{
    byte[] bytes=fetch(card.url,4500000);
    BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
    BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
    o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>800)o.inSampleSize*=2;
    o.inJustDecodeBounds=false;o.inPreferredConfig=Bitmap.Config.RGB_565;
    card.image=BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
    if(card.image!=null){Log.i("MojeTV","image "+r);screen.postInvalidate();}
   }catch(Exception e){Log.w("MojeTV","image fail "+r+" "+e.getClass());}
  });
 }
 Set<Card> loading=Collections.newSetFromMap(new WeakHashMap<Card,Boolean>());
 int page(){return row>=3?2:0;}
 void repaint(){
  for(int r=page();r<page()+2;r++){
   Row a=rows[r];for(int i=a.offset;i<Math.min(a.size(),a.offset+4);i++)load(a.get(i),r);
  }
  screen.invalidate();
 }
 void move(int dy,int dx){
  if(dy!=0){
   row=Math.max(0,Math.min(5,row+dy));
   while(row>0&&row<5&&rows[row-1].isEmpty())row+=dy;
   if(row>0&&row<5)col=Math.min(col,rows[row-1].size()-1-rows[row-1].offset);
  }else if(row==0)col=Math.min(3,Math.max(0,col+dx));
  else if(row<5){
   Row a=rows[row-1];int pos=a.offset+col+dx;
   if(pos>=0&&pos<a.size()){
    a.offset=Math.max(pos-3,Math.min(a.offset,pos));col=pos-a.offset;
   }
  }
  repaint();
 }
 void open(int r){
  try{startActivity(getPackageManager().getLeanbackLaunchIntentForPackage(PK[r]));}
  catch(Exception e){Toast.makeText(this,"Aplikace není dostupná",0).show();}
 }
 void options(){
  boolean ct=prefs.getBoolean("ct",true);
  new AlertDialog.Builder(this).setTitle("Moje televize").setItems(new String[]{"Nastavení Android TV","Obnovit nabídku",(ct?"Skrýt":"Zobrazit")+" tipy ČT","Oprávnění aplikace"},(d,i)->{
   if(i==0)startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
   if(i==1)refresh();
   if(i==2){prefs.edit().putBoolean("ct",!ct).apply();rows[3]=new Row();refresh();repaint();}
   if(i==3)startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
  }).show();
 }
 void choose(){
  if(row==5){options();return;}
  if(row==0){open(col);return;}
  int r=row-1;Row a=rows[r];if(a.size()<=col+a.offset)return;
  Card card=a.get(col+a.offset);
  if(r==3){
   new AlertDialog.Builder(this).setTitle(card.title).setMessage("Tip z webu ČT. V aplikaci iVysílání vyhledejte pořad podle názvu.").setPositiveButton("Otevřít iVysílání",(d,i)->open(3)).setNegativeButton("Zpět",null).show();return;
  }
  try{
   Intent link=Intent.parseUri(card.link,Intent.URI_INTENT_SCHEME);
   link.setSelector(null);link.setPackage(PK[r]);link.setFlags(0);
   if(link.getComponent()!=null&&!PK[r].equals(link.getComponent().getPackageName()))throw new SecurityException();
   startActivity(link);
  }catch(Exception e){open(r);}
 }
 public boolean onKeyDown(int k,KeyEvent e){
  switch(k){
   case 19:move(-1,0);break; case 20:move(1,0);break;
   case 21:move(0,-1);break; case 22:move(0,1);break;
   case 23:case 66:if(e.getRepeatCount()==0)choose();break;
   case 82:options();break;
   case 4:if(row==0&&col==0)return super.onKeyDown(k,e);row=col=0;repaint();break;
   default:return super.onKeyDown(k,e);
  }return true;
 }
 class Screen extends View{
  Paint p=new Paint(3);Canvas c;
  int white=Color.WHITE,dim=0xffbed1e4;
  Screen(){super(Main.this);}
  void box(float x,float y,float w,float h,int rad,int a,int b){
   p.setShader(new LinearGradient(x,y,x+w,y+h,a,b,Shader.TileMode.CLAMP));
   c.drawRoundRect(x,y,x+w,y+h,rad,rad,p);p.setShader(null);
  }
  void ring(float x,float y,float w,float h){
   p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setColor(white);
   c.drawRoundRect(x-7,y-7,x+w+7,y+h+7,20,20,p);p.setStyle(Paint.Style.FILL);
  }
  void text(String t,float x,float y,int size,int color,boolean center,boolean bold){
   p.setColor(color);p.setTextSize(size);p.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
   p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);c.drawText(t,x,y,p);
  }
  void tile(Card item,int x,int y,int r){
   box(x,y,334,184,14,0xff264764,0xff0a1934);
   Bitmap b=item.image;
   if(b!=null){
    c.save();Path clip=new Path();clip.addRoundRect(x,y,x+334,y+184,14,14,Path.Direction.CW);c.clipPath(clip);
    float s=Math.max(334f/b.getWidth(),184f/b.getHeight());
    float w=b.getWidth()*s/2,h=b.getHeight()*s/2;
    c.drawBitmap(b,null,new RectF(x+167-w,y+92-h,x+167+w,y+92+h),p);c.restore();
   }
   p.setShader(new LinearGradient(0,y+65,0,y+184,0,0xf0030614,Shader.TileMode.CLAMP));
   c.drawRoundRect(x,y,x+334,y+184,14,14,p);p.setShader(null);
   android.text.TextPaint tp=new android.text.TextPaint(1);tp.setTypeface(Typeface.DEFAULT_BOLD);tp.setTextSize(23);tp.setColor(white);
   String label=android.text.TextUtils.ellipsize(item.title,tp,304,android.text.TextUtils.TruncateAt.END).toString();
   text(label,x+15,y+162,23,white,false,true);
  }
  protected void onDraw(Canvas canvas){
   c=canvas;c.save();c.scale(getWidth()/1600f,getHeight()/900f);
   box(0,0,1600,900,0,0xff060f21,0xff194463);
   box(96,53,43,29,5,0xff86e5f4,0xff86e5f4);box(99,56,37,23,3,0xff09172b,0xff09172b);
   box(107,86,21,3,1,0xff86e5f4,0xff86e5f4);text("Televize",159,80,31,white,false,true);
   Locale cs=new Locale("cs","CZ");Date now=new Date();
   text(new SimpleDateFormat("EEEE d. MMMM",cs).format(now),1232,78,24,dim,true,false);
   text(new SimpleDateFormat("HH:mm",cs).format(now),1440,82,42,white,true,false);
   int[] a={0xff0092d0,0xff221920,0xff4b239f,0xffea3366},b={0xff064392,0xff070709,0xff150d3c,0xffa10040};
   for(int i=0;i<4;i++){
    int x=96+358*i;box(x,130,334,126,19,a[i],b[i]);
    if(i==2){text("HBO",x+167,174,26,white,true,true);text("max",x+167,228,70,white,true,true);}
    else text(i==0?"Lepší.TV":i==1?"NETFLIX":"iVysílání",x+167,210,49,i==1?0xffff1123:white,true,true);
    if(row==0&&col==i)ring(x,130,334,126);
   }
   for(int r=page();r<page()+2;r++){
    Row list=rows[r];int y=346+262*(r%2);
    if(r==3&&!prefs.getBoolean("ct",true))continue;
    box(96,y-50,6,27,3,ACC[r],ACC[r]);text(NAME[r],115,y-27,26,white,false,true);
    text(r==3?"Tipy z webu ČT":"Doporučení",335,y-27,22,dim,false,false);
    if(list.isEmpty())text(!allowed()&&r!=3?"Povolte čtení TV programu v nastavení aplikace.":"Nabídka zatím není k dispozici",100,y+80,24,dim,false,false);
    else{
     text((list.offset+1)+"–"+Math.min(list.size(),list.offset+4)+" / "+list.size(),1430,y-27,21,dim,true,false);
     for(int i=0;i<4&&i+list.offset<list.size();i++){
      int x=96+i*358;tile(list.get(i+list.offset),x,y,r);
      if(row==r+1&&col==i)ring(x,y,334,184);
     }
    }
   }
   box(0,819,1600,81,0,0xff081426,0xff081426);
   box(96,836,190,45,22,0xff23354c,0xff23354c);text("⚙  Nastavení",191,866,22,white,true,false);
   if(row==5)ring(96,836,190,45);
   String hint="↑ ↓  Řádky      ← →  Výběr      OK  Otevřít";
   if(row>0&&row<5){Row list=rows[row-1];if(list.size()>list.offset+col)hint=list.get(list.offset+col).title;}
   c.clipRect(320,822,1504,899);text(hint,335,868,24,dim,false,false);c.restore();
  }
 }
}
