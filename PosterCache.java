package cz.domaci.televize;

import java.io.*;
import java.util.*;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Only compressed thumbnails, never APKs. All calls run off the UI thread. */
final class PosterCache {
 static final long LIMIT=30_000_000L;
 static final int MAX_IMAGE=4_500_000;
 private final File root;
 PosterCache(File dir){root=new File(dir,"posters");}
 private File path(String url)throws Exception{
  StringBuilder key=new StringBuilder();
  for(byte b:MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8)))
   key.append(Integer.toHexString((b&255)+256).substring(1));
  return new File(root,key.toString());
 }
 byte[] read(String url){
  synchronized(PosterCache.class){
   try{
    File f=path(url);
    if(!f.isFile())return null;
    if(f.length()==0||f.length()>MAX_IMAGE){f.delete();return null;}
    byte[] data=Files.readAllBytes(f.toPath());
    f.setLastModified(System.currentTimeMillis());
    return data;
   }catch(Exception e){return null;}
  }
 }
 void remove(String url){
  synchronized(PosterCache.class){try{path(url).delete();}catch(Exception ignored){}}
 }
 boolean put(String url,byte[] bytes){
  synchronized(PosterCache.class){
   if(bytes.length==0||bytes.length>MAX_IMAGE)return false;
   File tmp=null;
   try{
    if(!root.isDirectory()&&!root.mkdirs())return false;
    File dst=path(url);
    File[] files=root.listFiles();
    if(files==null)return false;
    long total=0;
    for(File f:files){
     if(f.getName().endsWith(".part")&&f.delete())continue;
     total+=f.length();
    }
    if(total+bytes.length>LIMIT){
     Arrays.sort(files,Comparator.comparingLong(File::lastModified));
     for(File f:files){
      if(total+bytes.length<=LIMIT)break;
      long length=f.length();if(f.delete())total-=length;
     }
    }
    if(total+bytes.length>LIMIT)return false;
    tmp=File.createTempFile("img",".part",root);
    try(FileOutputStream out=new FileOutputStream(tmp)){out.write(bytes);}
    return tmp.renameTo(dst);
   }catch(Exception e){return false;}
   finally{if(tmp!=null)tmp.delete();}
  }
 }
}
