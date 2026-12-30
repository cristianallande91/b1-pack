package se.sparningradio.diagnostics;

import java.util.*;

public final class Snapshot {
    public enum State {
        AVAILABLE("tillgängligt"), UNAVAILABLE("saknas"), DENIED("behörighet saknas"), ERROR("läsfel");
        final String label;
        State(String label){ this.label=label; }
    }
    public enum Kind {
        LTE("LTE RSRP","dBm"), RSRQ("LTE RSRQ","dB"), RSSNR("LTE RSSNR","dB"),
        NR("NR SS-RSRP","dBm"), SSQ("NR SS-RSRQ","dB"), SINR("NR SS-SINR","dB"),
        GSM("GSM","dBm"), UMTS("WCDMA","dBm"), CELLS("Registrerade celler",""),
        SIM("Aktiva SIM",""), NET("Aktivt datanät",""), VALID("Internet verifierat av Android",""),
        SEEN("Synliga satelliter",""), USED("Använda satelliter",""), CN("Medelvärde C/N₀","dB-Hz"),
        TTFF("Tid till första fix","s"), ACC("Horisontell noggrannhet","m"), FIX("Positionsfix",""),
        GPS("GNSS",""), ROAM("Roaming","");
        final String label,unit;
        Kind(String label,String unit){this.label=label;this.unit=unit;}
    }
    public static final class Reading {
        public final Kind kind;
        public final int sim;
        public final long at;
        public final State state;
        public final Double value;
        Reading(Kind k,int s,long t,State status,Number n){
            kind=k;sim=s;at=t;
            value=status==State.AVAILABLE && n!=null && Double.isFinite(n.doubleValue())
                    && n.doubleValue()!=Integer.MAX_VALUE ? n.doubleValue():null;
            state=status==State.AVAILABLE && value==null?State.UNAVAILABLE:status;
        }
        public long age(long now){return at<=0||at>now?-1:now-at;}
        String line(long now){
            String v=state.label;
            if(value!=null){
                if(kind==Kind.NET||kind==Kind.VALID||kind==Kind.ROAM||kind==Kind.FIX)
                    v=value==1?"ja":"nej";
                else v=String.format(Locale.ROOT,value==Math.rint(value)?"%.0f":"%.1f",value)
                        .replace('.',',')+" "+kind.unit;
            }
            return (value!=null && (age(now)<0 || age(now)>=30000) ? "Äldre eller odaterat värde • " : "")+kind.label+" • "+v+"  ("+(age(now)<0?"okänd ålder":age(now)/1000+" s sedan")+")";
        }
    }
    private final List<Reading> rows=new ArrayList<>();
    public Reading add(Kind k,int sim,long t,Number n){return put(k,sim,t,State.AVAILABLE,n);}
    public Reading put(Kind k,int sim,long t,State state,Number n){
        Reading r=new Reading(k,sim,t,state,n);rows.add(r);return r;
    }
    public void clear(){rows.clear();}
    public boolean empty(){return rows.isEmpty();}
    public String render(long now){
        StringBuilder out=new StringBuilder();
        int last=-2;
        for(Reading r:rows){
            if(last!=r.sim){
                last=r.sim;
                out.append(last>0?"SIM "+last+" • telefoni":last==0?"Android • nät och SIM":"GNSS").append('\n');
            }
            out.append(r.line(now)).append('\n');
        }
        return out.toString();
    }
    public String tips(long now){
        StringBuilder out=new StringBuilder();
        for(Reading r:rows){
            if(r.state==State.DENIED) out.append("• Kontrollera behörigheten för "+r.kind.label+".\n");
            if(r.state==State.ERROR) out.append("• "+r.kind.label+" kunde inte läsas. Försök igen senare.\n");
            if(r.value==null || r.age(now)<0) continue;
            if(r.kind==Kind.FIX && r.age(now)>=30000) out.append("• Fixen är minst 30 s gammal. Testa utomhus med fri sikt.\n");
            if(r.age(now)>=30000) continue;
            if(r.kind==Kind.ACC && r.value>50)
                out.append("• Positionens osäkerhet är över 50 m. Vänta under fri himmel och jämför nästa mätning.\n");
            if(r.kind==Kind.USED && r.value==0)
                out.append("• Inga satelliter används vid mättillfället. Vänta på en ny positionsfix under fri himmel.\n");
            if((r.kind==Kind.LTE||r.kind==Kind.NR)&&r.value<=-110 && r.value>=-156)
                out.append("• SIM "+r.sim+" har låg "+r.kind.label+" (riktvärde −110 dBm). Jämför på annan plats.\n");
            if(r.kind==Kind.NET && r.value==0) out.append("• Inget aktivt nät. Kontrollera Wi-Fi och mobildata.\n");
            if(r.kind==Kind.VALID && r.value==0) out.append("• Internet är inte verifierat. Kontrollera eventuell inloggningsportal.\n");
        }
        return out.toString();
    }
    public static String report(long now,Snapshot... parts){
        StringBuilder out=new StringBuilder("Spårning Radio 2.2 • ålder vid granskning\n");
        for(Snapshot part:parts) out.append(part.render(now)).append(part.tips(now));
        return out.toString();
    }
}
