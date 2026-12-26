package cz.domaci.televize;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.database.Cursor;
import android.graphics.*;
import android.net.*;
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
 static final String[] PK={"cz.tvprogram.lepsitv","com.netflix.ninja","com.wbd.stream","cz.ceskatelevize.ivysilani.tvapp","to.prehraj.app"};
 static final String[] NAME={"Lepší.TV","Netflix","HBO Max","ČT iVysílání","Přehraj.to"};
 static final int[] ACC={0xff39caff,0xffff424b,0xffae90ff,0xffff528c,0xffff535c};
 static final int WATCH=5, SETTINGS=7;
 Apps apps=new Apps(0);
 final BroadcastReceiver packages=new BroadcastReceiver(){
  public void onReceive(Context context,Intent intent){
   if(intent.getData()!=null&&Arrays.asList(PK).contains(intent.getData().getSchemeSpecificPart())){
    if(active)refresh();else pendingRefresh=true;
   }
  }
 };
 boolean scanApps(){
  PackageManager pm=getPackageManager();
  int mask=0;
  for(int i=0;i<PK.length;i++){
   try{
    Intent launch=pm.getLeanbackLaunchIntentForPackage(PK[i]);
    if(launch==null)continue;
    ActivityInfo info=pm.getActivityInfo(launch.getComponent(),0);
    if(info.exported && info.applicationInfo.enabled &&
       (info.applicationInfo.flags&ApplicationInfo.FLAG_SUSPENDED)==0)mask|=1<<i;
   }catch(PackageManager.NameNotFoundException|SecurityException ignored){}
  }
  if(mask==apps.mask)return false;
  Apps old=apps;
  apps=new Apps(mask);
  if(row==0)col=apps.restore(old.at(col),col);
  for(int i=0;i<PK.length;i++)if(!apps.has(i))rows[i]=new Row();
  Row keep=new Row();
  for(Card c:rows[WATCH])if(apps.has(c.source))keep.add(c);
  if(keep.size()!=rows[WATCH].size()){rows[WATCH]=keep;if(row==WATCH+1)col=0;}
  if(row>0&&row<SETTINGS&&rows[row-1].isEmpty())row=col=0;
  if(mask==0){row=SETTINGS;col=0;}
  else if(old.size()==0)row=col=0;
  screen.invalidate();
  return true;
 }
 static final String READ="android.permission.READ_TV_LISTINGS";
 static class Card {
  String title,url,link; int source=-1; float progress;
  volatile Bitmap image; int failures; long retryAt; boolean loading;
  Card(String t,String u,String l){title=t;url=u;link=l;}
 }
 static class Row extends ArrayList<Card>{int offset;}
 Row[] rows={new Row(),new Row(),new Row(),new Row(),new Row(),new Row()};
 ExecutorService io=Executors.newFixedThreadPool(3);
 Screen screen;
 int row=SETTINGS,col=0;
 long last;
 boolean active,asked;
 SharedPreferences prefs;
 Updates updates; Saver saver;
 PosterCache cache;
 ConnectivityManager cm;
 boolean pendingRefresh,offlineAtStart;
 Network network;
 final Runnable restore=()->{
  if(isDestroyed())return;
  if(!active){pendingRefresh=true;return;}
  Log.i("MojeTV","network refresh");
  refresh();
 };
 final ConnectivityManager.NetworkCallback changes=new ConnectivityManager.NetworkCallback(){
  public void onAvailable(Network n){
   if(isDestroyed()||n.equals(network))return;
   network=n;offlineAtStart=true;
   scheduleRestore(3000);
  }
  public void onLost(Network n){
   if(n.equals(network)){network=null;offlineAtStart=true;timer.removeCallbacks(restore);}
  }
  public void onCapabilitiesChanged(Network n,NetworkCapabilities caps){
   if(n.equals(network)&&offlineAtStart&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)){
    offlineAtStart=false;scheduleRestore(1200);
   }
  }
 };
 void scheduleRestore(long delay){
  timer.removeCallbacks(restore);timer.postDelayed(restore,delay);
 }
 void listen(){
  cm=getSystemService(ConnectivityManager.class);
  try{
   network=cm.getActiveNetwork();
   NetworkCapabilities caps=network==null?null:cm.getNetworkCapabilities(network);
   offlineAtStart=caps==null||!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
   cm.registerDefaultNetworkCallback(changes,timer);
  }catch(RuntimeException e){Log.w("MojeTV","No network callback");}
 }
 Handler timer=new Handler(Looper.getMainLooper());
 Runnable tick=new Runnable(){public void run(){
  screen.invalidate();
  if(SystemClock.elapsedRealtime()-last>7200000)refresh();
  if(!saver.showing())updates.check(false);
  timer.postDelayed(this,30000);
 }};
 public void onCreate(Bundle state){
  super.onCreate(state);prefs=getSharedPreferences("tv",0);
  cache=new PosterCache(getCacheDir());listen();updates=new Updates(this);screen=new Screen();setContentView(screen);saver=new Saver(this);
  IntentFilter filter=new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
  filter.addAction(Intent.ACTION_PACKAGE_REMOVED);
  filter.addAction(Intent.ACTION_PACKAGE_CHANGED);
  filter.addAction(Intent.ACTION_PACKAGE_REPLACED);
  filter.addDataScheme("package");
  registerReceiver(packages,filter);
 }
 boolean allowed(){return checkSelfPermission(READ)==0;}
 protected void onResume(){
  super.onResume();active=true;
  boolean changed=scanApps();
  if(!allowed()&&!asked){asked=true;requestPermissions(new String[]{READ},1);}
  if(changed||pendingRefresh||last==0||SystemClock.elapsedRealtime()-last>7200000)refreshRows();
  else watch();
  timer.post(tick);saver.arm();repaint();
 }
 protected void onPause(){active=false;saver.hide();timer.removeCallbacks(tick);super.onPause();}
 protected void onDestroy(){
  unregisterReceiver(packages);
  try{cm.unregisterNetworkCallback(changes);}catch(RuntimeException ignored){}
  timer.removeCallbacksAndMessages(null);io.shutdownNow();super.onDestroy();
 }
 protected void onNewIntent(Intent i){saver.hide();row=apps.size()==0?SETTINGS:0;col=0;repaint();}
 public void onRequestPermissionsResult(int n,String[] p,int[] g){if(allowed())refresh();}
 int generation;
 void watch(){
  int token=++generation;
  Apps available=apps;
  if(!allowed()||!prefs.getBoolean("watch",true)){publish(WATCH,new Row());return;}
  io.execute(()->{
   Row next=new Row();int prehraj=0;
   Set<String> seen=new HashSet<>();
   try(Cursor c=getContentResolver().query(Uri.parse("content://android.media.tv/watch_next_program"),
    new String[]{"package_name","title","poster_art_uri","intent_uri","last_engagement_time_utc_millis","last_playback_position_millis","duration_millis","watch_next_type","browsable"},null,null,"last_engagement_time_utc_millis DESC")){
    while(c.moveToNext()){
     int src=Arrays.asList(PK).indexOf(c.getString(0));
     if(src==4)prehraj++;
     if(!available.has(src)||c.isNull(1)||c.isNull(3)||(!c.isNull(8)&&c.getInt(8)==0))continue;
     int kind=c.getInt(7);
     if(kind!=0&&kind!=1)continue;
     if(!seen.add(src+" "+c.getString(3)))continue;
     Card item=new Card(c.getString(1),c.getString(2),c.getString(3));
     item.source=src;
     if(c.getLong(6)>0)item.progress=Math.min(1f,(float)c.getLong(5)/c.getLong(6));
     next.add(item);
    }
    Log.i("MojeTV","Prehraj Watch Next records="+prehraj);
    runOnUiThread(()->{
     if(token!=generation||isDestroyed())return;
     Row old=rows[WATCH];
     for(Card item:next)for(Card prior:old)
      if(item.link.equals(prior.link)&&Objects.equals(item.url,prior.url))item.image=prior.image;
     if(row==WATCH+1&&old.offset+col<old.size()){
      String link=old.get(old.offset+col).link;
      for(int i=0;i<next.size();i++)if(next.get(i).link.equals(link)){
       next.offset=Math.max(0,i-col);col=i-next.offset;break;
      }
     }
     publish(WATCH,next);
    });
   }catch(Exception e){Log.w("MojeTV","Watch "+e.getClass());}
  });
 }
 int refreshId;
 void refresh(){scanApps();refreshRows();}
 void refreshRows(){
  Apps available=apps;
  pendingRefresh=false;
  int id=++refreshId;
  watch();
  last=SystemClock.elapsedRealtime();
  if(allowed())io.execute(()->{
   int prehraj=0;Row[] data={new Row(),new Row(),new Row(),null,new Row()};
   try(Cursor c=getContentResolver().query(Uri.parse("content://android.media.tv/preview_program"),
      new String[]{"package_name","title","poster_art_uri","intent_uri","weight"},null,null,"weight DESC")){
    while(c.moveToNext()){
     int r=Arrays.asList(PK).indexOf(c.getString(0));
     if(r==4)prehraj++;
     if(r==3||!available.has(r)||c.isNull(1)||c.isNull(3))continue;
     data[r].add(new Card(c.getString(1),c.getString(2),c.getString(3)));
    }
    Log.i("MojeTV","Prehraj preview records="+prehraj);
    runOnUiThread(()->{if(id==refreshId)for(int r=0;r<data.length;r++)if(r!=3)publish(r,data[r]);});
   }catch(Exception e){Log.w("MojeTV","TV "+e.getClass());}
  });
  if(available.has(3)&&prefs.getBoolean("ct",true))io.execute(()->ct(id,0));
 }
 void publish(int r,Row list){
  runOnUiThread(()->{
   if(isDestroyed()||(r==3&&!list.isEmpty()&&!prefs.getBoolean("ct",true)))return;
   Log.i("MojeTV","row "+r+" count "+list.size());
   Row previous=rows[r];
   if(r!=WATCH&&row==r+1&&previous.offset+col<previous.size()){
    Card focus=previous.get(previous.offset+col);
    for(int i=0;i<list.size();i++)if(Objects.equals(focus.link,list.get(i).link)&&focus.title.equals(list.get(i).title)){
     list.offset=Math.max(0,i-col);col=i-list.offset;break;
    }
   }
   rows[r]=list;
   if(row==r+1){
    if(list.isEmpty())row=col=0;
    else col=Math.min(col,list.size()-1-list.offset);
   }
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
 void ct(int id,int attempt){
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
   runOnUiThread(()->{if(id==refreshId&&!cards.isEmpty())publish(3,cards);});
  }catch(Exception e){Log.w("MojeTV","CT "+e.getClass());
   if(attempt<3)timer.postDelayed(()->{
    if(!isDestroyed()&&id==refreshId&&prefs.getBoolean("ct",true)){
     if(active)io.execute(()->ct(id,attempt+1));else pendingRefresh=true;
    }
   },5000L<<attempt);}
 }
 static Bitmap decode(byte[] bytes){
  if(bytes==null)return null;
  BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;
  BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
  if(o.outWidth<=0||o.outHeight<=0)return null;
  o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>800)o.inSampleSize*=2;
  o.inJustDecodeBounds=false;o.inPreferredConfig=Bitmap.Config.RGB_565;
  return BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
 }
 final Runnable retryImages=()->{if(active&&!isDestroyed())repaint();};
 void load(Card card,int r){
  if(!active||card.url==null||card.image!=null||card.loading||SystemClock.elapsedRealtime()<card.retryAt)return;
  card.loading=true;
  io.execute(()->{
   try{
    byte[] bytes=cache.read(card.url);
    Bitmap image=decode(bytes);
    if(image!=null)Log.i("MojeTV","poster disk row="+r);
    else{
     if(bytes!=null)cache.remove(card.url);
     bytes=fetch(card.url,PosterCache.MAX_IMAGE);
     image=decode(bytes);
     if(image==null)throw new IOException();
     boolean stored=cache.put(card.url,bytes);
     Log.i("MojeTV","poster fetched row="+r+" stored="+stored);
    }
    card.image=image;screen.postInvalidate();
   }catch(Exception e){
    runOnUiThread(()->{
     if(isDestroyed())return;
     card.loading=false;
     long delay=Math.min(300000L,3000L<<Math.min(7,card.failures++));
     card.retryAt=SystemClock.elapsedRealtime()+delay;
     Log.w("MojeTV","poster retry row="+r+" delay="+delay);
     timer.postDelayed(retryImages,delay+50);
    });
   }
  });
 }
 // Stable row IDs keep focus on the same service as other rows load.
 ArrayList<Integer> order(){
  ArrayList<Integer> ids=new ArrayList<>();
  ids.add(0);
  for(int id:new int[]{WATCH+1,1,2,3,4,5})if(!rows[id-1].isEmpty())ids.add(id);
  ids.add(SETTINGS);return ids;
 }
 int[] visible(){
  ArrayList<Integer> ids=order();
  int n=ids.size()-2;
  int i=Math.max(0,Math.min(n-1,ids.indexOf(row)-1));
  int start=Math.min(i/2*2,Math.max(0,n-2));
  return new int[]{n>0?ids.get(start+1)-1:-1,n>1?ids.get(start+2)-1:-1};
 }
 void repaint(){
  for(int r:visible()){
   if(r<0)continue;
   Row a=rows[r];for(int i=a.offset;i<Math.min(a.size(),a.offset+4);i++)load(a.get(i),r);
  }
  screen.invalidate();
 }
 void move(int dy,int dx){
  if(apps.size()==0){row=SETTINGS;col=0;repaint();return;}
  if(dy!=0){
   ArrayList<Integer> ids=order();
   row=ids.get(Math.max(0,Math.min(ids.size()-1,ids.indexOf(row)+dy)));
   if(row==0)col=apps.clamp(col);
   if(row>0&&row<SETTINGS)col=Math.min(3,Math.min(col,rows[row-1].size()-1-rows[row-1].offset));
  }else if(row==0)col=apps.clamp(col+dx);
  else if(row<SETTINGS){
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
  new AlertDialog.Builder(this).setTitle("Moje televize "+updates.current.versionName).setItems(new String[]{"Nastavení Android TV","Obnovit nabídku",(ct?"Skrýt":"Zobrazit")+" tipy ČT","Oprávnění aplikace",(prefs.getBoolean("watch",true)?"Skrýt":"Zobrazit")+" pokračování ve sledování","Aktualizace přes GitHub","Spořič obrazovky","O aplikaci"},(d,i)->{
   if(i==0)startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
   if(i==1)refresh();
   if(i==2){prefs.edit().putBoolean("ct",!ct).apply();publish(3,new Row());refresh();repaint();}
   if(i==5)updates.menu();
   if(i==6)saver.menu();
   if(i==7)new AlertDialog.Builder(this).setTitle("Moje televize "+updates.current.versionName).setMessage("Powered with ❤️ EntryTax s.r.o.").setPositiveButton("Zavřít",null).show();
   if(i==4){prefs.edit().putBoolean("watch",!prefs.getBoolean("watch",true)).apply();watch();}
   if(i==3)startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName())));
  }).show();
 }
 void choose(){
  if(row==SETTINGS){options();return;}
  if(row==0){int id=apps.at(col);if(id>=0)open(id);else options();return;}
  int r=row-1;Row a=rows[r];if(a.size()<=col+a.offset)return;
  Card card=a.get(col+a.offset);
  if(r==WATCH)r=card.source;
  if(r==3&&card.link==null){
   new AlertDialog.Builder(this).setTitle(card.title).setMessage("Tip z webu ČT. V aplikaci iVysílání vyhledejte pořad podle názvu.").setPositiveButton("Otevřít iVysílání",(d,i)->open(3)).setNegativeButton("Zpět",null).show();return;
  }
  try{
   Intent link=Intent.parseUri(card.link,Intent.URI_INTENT_SCHEME);
   link.setSelector(null);link.setPackage(PK[r]);link.setFlags(0);
   if(link.getComponent()!=null&&!PK[r].equals(link.getComponent().getPackageName()))throw new SecurityException();
   startActivity(link);Log.i("MojeTV","Opened source "+r+" row "+row);
  }catch(Exception e){Log.w("MojeTV","Fallback "+r);open(r);}
 }
 public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(saver!=null&&focus)saver.arm();}
 public void onUserInteraction(){super.onUserInteraction();if(saver!=null)saver.arm();}
 public boolean dispatchKeyEvent(KeyEvent e){if(saver!=null&&saver.consume(e))return true;return super.dispatchKeyEvent(e);}
 public boolean onKeyDown(int k,KeyEvent e){
  switch(k){
   case 19:move(-1,0);break; case 20:move(1,0);break;
   case 21:move(0,-1);break; case 22:move(0,1);break;
   case 23:case 66:if(e.getRepeatCount()==0)choose();break;
   case 82:options();break;
   case 4:if(apps.size()==0)return true;if(row==0&&col==0)return super.onKeyDown(k,e);row=col=0;repaint();break;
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
   if(item.source>=0){
    box(x+10,y+10,134,32,9,0xe0081427,0xe0081427);
    text(NAME[item.source],x+77,y+33,18,white,true,true);
    if(item.progress>0){
     box(x+15,y+172,304,5,2,0x88ffffff,0x88ffffff);
     box(x+15,y+172,304*item.progress,5,2,0xff75e4ef,0xff75e4ef);
    }
   }
   android.text.TextPaint tp=new android.text.TextPaint(1);tp.setTypeface(Typeface.DEFAULT_BOLD);tp.setTextSize(23);tp.setColor(white);
   String label=android.text.TextUtils.ellipsize(item.title,tp,304,android.text.TextUtils.TruncateAt.END).toString();
   text(label,x+15,y+162,23,white,false,true);
  }
  protected void onDraw(Canvas canvas){
   c=canvas;c.save();c.scale(getWidth()/1600f,getHeight()/900f);
   box(0,0,1600,900,0,0xff060f21,0xff194463);
   box(96,53,43,29,5,0xff86e5f4,0xff86e5f4);box(99,56,37,23,3,0xff09172b,0xff09172b);
   box(107,86,21,3,1,0xff86e5f4,0xff86e5f4);text("Televize",159,80,31,white,false,true);
   if(updates.ready!=null)text("Aktualizace "+updates.ready.version+" v Nastavení",560,78,23,0xff75e4ef,false,true);
   Locale cs=new Locale("cs","CZ");Date now=new Date();
   text(new SimpleDateFormat("EEEE d. MMMM",cs).format(now),1232,78,24,dim,true,false);
   text(new SimpleDateFormat("HH:mm",cs).format(now),1440,82,42,white,true,false);
   int[] a={0xff0092d0,0xff221920,0xff4b239f,0xffea3366,0xffd92033},b={0xff064392,0xff070709,0xff150d3c,0xffa10040,0xff70081a};
   int appCount=apps.size(),width=apps.width();
   for(int slot=0;slot<appCount;slot++){
    int i=apps.at(slot);
    int x=apps.left(slot),mid=x+width/2;box(x,130,width,126,19,a[i],b[i]);
    if(i==2){text("HBO",mid,174,26,white,true,true);text("max",mid,228,70,white,true,true);}
    else text(i==0?"Lepší.TV":i==1?"NETFLIX":i==3?"iVysílání":"Přehraj.to",mid,appCount==5?207:210,appCount==5?41:49,i==1?0xffff1123:white,true,true);
    if(row==0&&col==slot)ring(x,130,width,126);
   }
   int[] shown=visible();
   if(appCount==0){
    text("Žádná podporovaná aplikace není dostupná",96,190,40,white,false,true);
    text("V nastavení Android TV zapněte některou ze služeb nebo ji nainstalujte z Google Play.",96,253,26,dim,false,false);
   }else if(shown[0]<0)text(allowed()?"Čekám na nabídku pořadů":"Povolte čtení TV programu v nastavení aplikace.",96,390,25,dim,false,false);
   for(int slot=0;slot<2;slot++){
    int r=shown[slot];if(r<0)continue;
    Row list=rows[r];int y=346+262*slot;
    int accent=r==WATCH?0xff75e4ef:ACC[r];
    box(96,y-50,6,27,3,accent,accent);
    text(r==WATCH?"Pokračovat ve sledování":NAME[r],115,y-27,26,white,false,true);
    if(r!=WATCH)text(r==3?"Tipy z webu ČT":"Doporučení",335,y-27,22,dim,false,false);
    {
     text((list.offset+1)+"–"+Math.min(list.size(),list.offset+4)+" / "+list.size(),1430,y-27,21,dim,true,false);
     for(int i=0;i<4&&i+list.offset<list.size();i++){
      int x=96+i*358;tile(list.get(i+list.offset),x,y,r);
      if(row==r+1&&col==i)ring(x,y,334,184);
     }
    }
   }
   box(0,819,1600,81,0,0xff081426,0xff081426);
   box(96,836,190,45,22,0xff23354c,0xff23354c);text("⚙  Nastavení",191,866,22,white,true,false);
   if(row==SETTINGS)ring(96,836,190,45);
   String hint=appCount==0?"OK  Otevřít nastavení":"↑ ↓  Řádky      ← →  Výběr      OK  Otevřít";
   if(row>0&&row<SETTINGS){Row list=rows[row-1];if(list.size()>list.offset+col)hint=list.get(list.offset+col).title;}
   c.clipRect(320,822,1504,899);text(hint,335,868,24,dim,false,false);c.restore();
  }
 }
}
