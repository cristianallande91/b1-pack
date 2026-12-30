import se.sparningradio.diagnostics.Snapshot;
import static se.sparningradio.diagnostics.Snapshot.Kind.*;
import static se.sparningradio.diagnostics.Snapshot.State.*;

class SnapshotTest {
    static int checks;
    static void check(boolean b){if(!b)throw new AssertionError(checks+1);checks++;}
    public static void main(String[] args){
        Snapshot s=new Snapshot();
        check(s.empty());
        check(s.add(NR,1,1,Integer.MAX_VALUE).state==UNAVAILABLE);
        check(s.add(CN,-1,42,Double.NaN).state==UNAVAILABLE);
        check(s.add(SSQ,2,1,null).state==UNAVAILABLE);
        check(s.put(CELLS,2,1,DENIED,-115).value==null);
        check(s.put(GPS,-1,1,ERROR,null).state==ERROR);
        check(!s.render(100).contains("2147483647"));
        check(s.render(100).contains("behörighet saknas"));
        check(s.render(100).contains("läsfel"));
        s.clear();
        check(s.add(LTE,1,100,-109).age(99)==-1);
        check(s.add(NR,2,100,-110).age(120)==20);
        check(s.tips(30099).contains("SIM 2"));
        check(!s.tips(30099).contains("SIM 1"));
        check(s.tips(30100).isEmpty());
        check(s.tips(99).isEmpty());
        check(s.add(FIX,-1,0,1).age(200)==-1);
        s.add(FIX,-1,100,1);
        check(s.tips(30100).contains("Fixen"));
        s.add(ACC,-1,100,5.25);
        String approved=Snapshot.report(200,s);
        check(approved.contains("5,3 m"));
        s.clear();
        check(s.empty()&&approved.contains("SS-RSRP"));
        check(!Snapshot.report(201,s).contains("SS-RSRP"));
        s.add(RSSNR,1,100,0);
        check(s.render(300).contains("0 dB"));
        s.clear();
        s.add(ACC,-1,100,50);
        check(s.tips(200).isEmpty());
        s.add(ACC,-1,100,51);
        check(s.tips(200).contains("över 50"));
        s.add(USED,-1,100,0);
        check(s.tips(200).contains("Inga satelliter"));
        check(s.tips(30100).isEmpty());
        check(s.render(30100).contains("Äldre"));
        check(!s.render(30099).contains("Äldre"));
        System.out.println(checks+" kontroller av mätvärden och export godkända");
    }
}
