package se.sparningradio.diagnostics;
public final class Diagnosis {
    private Diagnosis() {}
    public static String advice(boolean locationEnabled, boolean fineGranted, boolean freshFix, boolean connected, boolean validated, boolean phoneGranted, Integer dbm) {
        StringBuilder s = new StringBuilder();
        if (!locationEnabled) s.append("• Aktivera plats i Inställningar om du vill testa GPS.\n");
        else if (!fineGranted) s.append("• Ge exakt platsbehörighet för GNSS- och celldata.\n");
        else if (!freshFix) s.append("• Ingen färsk GPS-position: prova utomhus med fri sikt.\n");
        if (!connected) s.append("• Inget aktivt datanät: kontrollera flygplansläge, Wi-Fi och mobildata.\n");
        else if (!validated) s.append("• Android har inte verifierat internetåtkomst; kontrollera nätet eller inloggningsportal.\n");
        if (!phoneGranted) s.append("• Telefonbehörighet behövs för utökad SIM-diagnostik.\n");
        if (dbm != null && dbm <= -110) s.append("• Svag uppmätt radiosignal (grov indikation, teknikberoende). Jämför på annan plats.\n");
        if (s.length()==0) s.append("Inga avvikelser i de kontroller som har data. SMS, samtal och operatörsprovisionering är inte verifierade.\n");
        return s.toString();
    }
}
