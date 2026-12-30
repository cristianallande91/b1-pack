import se.sparningradio.diagnostics.Diagnosis;
public class DiagnosisTest {
 public static void main(String[] args) {
  check(Diagnosis.advice(false,false,false,false,false,false,null).contains("Aktivera plats"));
  check(Diagnosis.advice(true,false,false,true,true,true,null).contains("exakt platsbehörighet"));
  check(Diagnosis.advice(true,true,false,true,false,true,-115).contains("Svag"));
  check(Diagnosis.advice(true,true,true,true,true,true,-80).contains("Inga avvikelser"));
  check(Diagnosis.advice(true,true,true,false,false,true,null).contains("Inget aktivt datanät"));
  check(Diagnosis.advice(true,true,true,true,false,true,null).contains("inte verifierat"));
  check(Diagnosis.advice(true,true,true,true,true,false,null).contains("Telefonbehörighet"));
  check(Diagnosis.advice(true,true,false,true,true,true,null).contains("Ingen färsk GPS"));
  System.out.println("8/8 regeltester godkända");
 }
 static void check(boolean b){if(!b)throw new AssertionError();}
}
