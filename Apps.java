package cz.domaci.televize;

// Immutable snapshot. Rows use service IDs, while the remote selects a visible slot.
final class Apps {
 private final int[] ids;
 final int mask;
 Apps(int mask){
  this.mask=mask;
  ids=new int[Integer.bitCount(mask)];
  for(int m=mask,i=0;m!=0;m&=m-1)ids[i++]=Integer.numberOfTrailingZeros(m);
 }
 int size(){return ids.length;}
 boolean has(int id){return id>=0 && id<32 && (mask&(1<<id))!=0;}
 int at(int slot){return slot>=0 && slot<size()?ids[slot]:-1;}
 int clamp(int slot){return Math.max(0,Math.min(slot,size()-1));}
 int restore(int id,int slot){
  for(int i=0;i<size();i++)if(ids[i]==id)return i;
  return clamp(slot);
 }
 int width(){return size()==5?262:334;}
 int left(int slot){return 96+(size()==5?slot*1146/4:slot*358);}
}
