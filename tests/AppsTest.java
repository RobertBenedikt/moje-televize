package cz.domaci.televize;

public class AppsTest {
 public static void main(String[] args){
  for(int m=0;m<32;m++){
   Apps a=new Apps(m);
   int n=0;
   assert !a.has(-1) && !a.has(5);
   for(int id=0;id<5;id++){
    boolean enabled=(m&(1<<id))!=0;
    assert a.has(id)==enabled;
    if(!enabled)continue;
    assert a.at(n)==id;
    assert a.left(n)>=96 && a.left(n)+a.width()<=1504;
    assert n==0 || a.left(n-1)+a.width()<a.left(n);
    n++;
   }
   assert a.size()==n && a.at(n)==-1 && a.at(-1)==-1;
   assert a.clamp(-1)==0 && a.clamp(9)==Math.max(0,n-1);
   for(int next=0;next<32;next++){
    Apps b=new Apps(next);
    for(int col=0;col<Math.max(n,1);col++){
     int id=a.at(col), focus=b.restore(id,col);
     if(b.has(id))assert b.at(focus)==id;
     else assert focus==Math.max(0,Math.min(col,b.size()-1));
    }
   }
  }
  System.out.println("OK: 32 layouts, 1024 transitions");
 }
}
