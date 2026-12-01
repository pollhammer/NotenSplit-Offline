import org.pollhammer.partisplit.StaffDetector;
import java.util.*;
public class StaffDetectorTest {
 public static void main(String[] args) {
  int w=800,h=1000; int[] p=new int[w*h]; Arrays.fill(p,0xffffffff);
  for(int start:new int[]{100,240,600}) for(int k=0;k<5;k++) for(int x=65;x<735;x++) p[(start+k*8)*w+x]=0xff000000;
  List<Float> cuts=StaffDetector.detect(p,w,h);
  if(cuts.size()!=2 || Math.abs(cuts.get(0)-.186f)>.001 || Math.abs(cuts.get(1)-.436f)>.001) throw new AssertionError(cuts);
  Arrays.fill(p,0xffffffff);
  if(!StaffDetector.detect(p,w,h).isEmpty()) throw new AssertionError("blank page");
  System.out.println("StaffDetector: 2 tests passed");
 }
}
