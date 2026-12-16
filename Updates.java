package cz.domaci.televize;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.database.*;
import android.net.Uri;
import android.os.*;
import android.provider.*;
import android.util.Log;
import android.widget.Toast;
import java.io.*;
import java.security.*;
import java.util.*;
import org.json.JSONObject;

/** Only accept a newer APK of this package, signed by our installed signer. */
final class Updates {
 static final String BASE="https://raw.githubusercontent.com/RobertBenedikt/moje-televize/main/";
 static final String AUTH="cz.domaci.televize.update";
 static final Uri URI=Uri.parse("content://"+AUTH+"/MojeTV.apk");
 static final String MIME="application/vnd.android.package-archive";
 static final int FLAGS=PackageManager.GET_SIGNING_CERTIFICATES|PackageManager.GET_SIGNATURES;
 static File file(Context c){return new File(c.getCacheDir(),"verified.apk");}
 final Main a;
 final SharedPreferences prefs;
 final PackageInfo current;
 boolean busy,notify;
 long retry;
 Release ready;
 Updates(Main a){
  this.a=a;prefs=a.prefs;
  try{current=a.getPackageManager().getPackageInfo(a.getPackageName(),FLAGS);}
  catch(Exception e){throw new IllegalStateException(e);}
 }
 static final class Release{
  final int code;final String version,hash;
  Release(JSONObject j)throws Exception{
   code=j.getInt("versionCode");version=j.getString("versionName");hash=j.getString("sha256");
   if(!version.matches("[0-9]{1,5}([.][0-9]{1,5}){1,2}")||!hash.matches("[0-9a-f]{64}")||code<1)
    throw new IOException("manifest");
  }
 }
 static String hash(byte[] bytes)throws Exception{
  StringBuilder s=new StringBuilder();
  for(byte b:MessageDigest.getInstance("SHA-256").digest(bytes))s.append(String.format(Locale.ROOT,"%02x",b&255));
  return s.toString();
 }
 void toast(String msg){Toast.makeText(a,msg,Toast.LENGTH_LONG).show();}
 boolean auto(){return prefs.getBoolean("autoUpdate",true);}
 void menu(){
  new AlertDialog.Builder(a).setTitle("Moje televize "+current.versionName)
   .setMessage("Jednou denně při zobrazení plochy zkontrolujeme GitHub. Nové APK se stáhne a ověří. Instalaci potvrdíte ovladačem.")
   .setPositiveButton("Zkontrolovat nyní",(d,i)->check(true))
   .setNeutralButton(auto()?"Vypnout kontroly":"Zapnout kontroly",(d,i)->{
    boolean enabled=!auto();prefs.edit().putBoolean("autoUpdate",enabled).apply();
    toast(enabled?"Automatická kontrola zapnuta":"Automatická kontrola vypnuta");
   }).setNegativeButton("Zpět",null).show();
 }
 void check(boolean manual){
  long age=System.currentTimeMillis()-prefs.getLong("checked."+current.getLongVersionCode(),0);
  if(!manual&&(!auto()||SystemClock.elapsedRealtime()<retry||(age>=0&&age<86400000L&&ready==null&&!file(a).exists())))return;
  if(!manual&&ready!=null&&age>=0&&age<86400000L)return;
  if(busy){notify|=manual;return;}
  if(manual)toast("Kontroluji GitHub…");
  busy=true;notify=manual;
  a.io.execute(()->{
   try{
    Release r=new Release(new JSONObject(new String(a.fetch(BASE+"update.json",16384),"UTF-8")));
    boolean newer=r.code>current.getLongVersionCode();
    if(newer){
     byte[] bytes=a.fetch(BASE+"apk/MojeTV-"+r.version+".apk?sha256="+r.hash,16*1024*1024);
     if(!hash(bytes).equals(r.hash))throw new SecurityException("digest");
     File tmp=File.createTempFile("candidate",".apk",a.getCacheDir());
     try{
      try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);out.getFD().sync();}
      PackageInfo p=a.getPackageManager().getPackageArchiveInfo(tmp.getPath(),FLAGS);
      if(p==null||!current.packageName.equals(p.packageName)||p.getLongVersionCode()!=r.code||
         !r.version.equals(p.versionName)||p.signingInfo==null||current.signingInfo==null||
         !Arrays.equals(current.signingInfo.getApkContentsSigners(),p.signingInfo.getApkContentsSigners()))
       throw new SecurityException("signature");
      if(!tmp.renameTo(file(a)))throw new IOException("cache");
     }finally{tmp.delete();}
    }else file(a).delete();
    Log.i("MojeTV","GitHub local="+current.getLongVersionCode()+" remote="+r.code+" verifiedUpdate="+newer);
    a.runOnUiThread(()->{
     busy=false;if(a.isDestroyed())return;
     prefs.edit().putLong("checked."+current.getLongVersionCode(),System.currentTimeMillis()).apply();
     ready=newer?r:null;a.screen.invalidate();
     if(!a.active||a.saver.showing())return;
     if(newer)offer(r);else if(notify)toast("Používáte aktuální verzi "+current.versionName);
    });
   }catch(Exception e){
    Log.w("MojeTV","GitHub "+e.getClass().getSimpleName());
    a.runOnUiThread(()->{busy=false;retry=SystemClock.elapsedRealtime()+3600000;
      if(notify&&a.active)toast("Aktualizaci nelze stáhnout nebo ověřit. Zkuste to později.");});
   }
  });
 }
 void offer(Release r){
  new AlertDialog.Builder(a).setTitle("Moje televize "+r.version)
   .setMessage("Aktualizace z GitHubu je připravena. Kontrolní součet i podpis souhlasí. Chcete otevřít instalaci?")
   .setPositiveButton("Instalovat",(d,i)->install()).setNegativeButton("Později",null).show();
 }
 void install(){
  try{
   if(!a.getPackageManager().canRequestPackageInstalls()){
    new AlertDialog.Builder(a).setTitle("Povolení instalace")
     .setMessage("Povolte instalace pouze pro Moji televizi. Po návratu zvolte Nastavení → Aktualizace přes GitHub → Zkontrolovat nyní.")
     .setPositiveButton("Nastavení",(d,i)->{
      try{a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+a.getPackageName())));}
      catch(Exception e){toast("Otevřete v Android TV nastavení instalace z neznámých zdrojů.");}
     }).setNegativeButton("Zpět",null).show();return;
   }
   a.startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(URI,MIME)
    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
  }catch(Exception e){toast("Instalátor nelze otevřít.");}
 }
 public static final class Apk extends ContentProvider{
  public boolean onCreate(){return true;}
  public String getType(Uri u){return URI.equals(u)?MIME:null;}
  public ParcelFileDescriptor openFile(Uri u,String mode)throws FileNotFoundException{
   if(!URI.equals(u)||!"r".equals(mode))throw new FileNotFoundException();
   return ParcelFileDescriptor.open(file(getContext()),ParcelFileDescriptor.MODE_READ_ONLY);
  }
  public Cursor query(Uri u,String[] p,String w,String[] args,String order){
   if(!URI.equals(u))return null;
   MatrixCursor c=new MatrixCursor(new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE});
   c.addRow(new Object[]{"MojeTV.apk",file(getContext()).length()});return c;
  }
  public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
  public int update(Uri u,ContentValues v,String w,String[] args){throw new UnsupportedOperationException();}
  public int delete(Uri u,String w,String[] args){throw new UnsupportedOperationException();}
 }
}
