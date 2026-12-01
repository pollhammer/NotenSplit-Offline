package org.pollhammer.partisplit;
import java.util.ArrayList;
import java.util.List;
public final class StaffDetector {
 private StaffDetector(){}
 public static List<Float> detect(int[] pixels,int width,int height){
 List<Integer> lines=new ArrayList<>();
 int left=width/12,right=width-left,minRun=Math.max(12,(right-left)*23/100),start=-1;
 for(int y=0;y<height;y++){
 int run=0,best=0,dark=0;
 for(int x=left;x<right;x++){int p=pixels[y*width+x];int lum=((p>>16)&255)*3+((p>>8)&255)*6+(p&255);if(lum<1700){run++;dark++;best=Math.max(best,run);}else run=0;}
 boolean line=best>=minRun||dark>(right-left)*.63;
 if(line&&start<0)start=y;
 if((!line||y==height-1)&&start>=0){int end=line?y:y-1;if(end-start<=Math.max(3,height/180))lines.add((start+end)/2);start=-1;}
 }
 List<int[]> staves=new ArrayList<>();
 for(int i=0;i+4<lines.size();){float gap=(lines.get(i+4)-lines.get(i))/4f;boolean regular=gap>=2&&gap<=height/24f;for(int k=0;k<4&&regular;k++)regular=Math.abs(lines.get(i+k+1)-lines.get(i+k)-gap)<=Math.max(1.5f,gap*.30f);if(regular){staves.add(new int[]{lines.get(i),lines.get(i+4)});i+=5;}else i++;}
 List<Float> cuts=new ArrayList<>();
 for(int i=1;i<staves.size();i++){
  int a=staves.get(i-1)[1],b=staves.get(i)[0],mid=(a+b)/2,best=mid;
  double bestScore=Double.POSITIVE_INFINITY;int guard=Math.max(2,(b-a)/10);
  for(int y=a+guard;y<=b-guard;y++){
   int ink=0;
   for(int yy=Math.max(a+1,y-2);yy<=Math.min(b-1,y+2);yy++)for(int x=left;x<right;x++){int p=pixels[yy*width+x];int lum=((p>>16)&255)*3+((p>>8)&255)*6+(p&255);if(lum<1800)ink++;}
   double score=ink*1.0+Math.abs(y-(a+b)/2.0)*.35;
   if(score<bestScore){bestScore=score;best=y;}
  }
  cuts.add(best/(float)height);
 }return cuts;
 }
}
