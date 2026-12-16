package cz.domaci.televize;
import java.io.*;
import java.util.*;
import java.nio.file.Files;
public class CacheTest {
 public static void main(String[] args)throws Exception{
  File dir=Files.createTempDirectory("tv-cache-test").toFile();
  File root=new File(dir,"posters");
  try{
   PosterCache cache=new PosterCache(dir);
   byte[] block=new byte[3000000];
   for(int i=0;i<10;i++){block[0]=(byte)i;assert cache.put("url"+i,block);Thread.sleep(20);}
   assert new PosterCache(dir).read("url0")[0]==0;
   assert cache.put("url10",block);
   assert cache.read("url1")==null;
   assert cache.read("url0")!=null;
   assert cache.read("url10")[0]==9;
   assert !cache.put("large",new byte[4500001]);
   assert !cache.put("empty",new byte[0]);
   assert cache.read("missing")==null;
   long used=Arrays.stream(root.listFiles()).mapToLong(File::length).sum();
   assert used==30000000L;
   System.out.println("OK: reopened, LRU, oversize, empty and missing files, bytes="+used);
  }finally{if(root.isDirectory())for(File f:root.listFiles())f.delete();root.delete();dir.delete();}
 }
}
