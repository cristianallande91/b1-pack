## Nytt i 2.2 • 25 december 2026
Värden från 30 sekunder eller med okänd ålder märks i vy och export. Nya råd vid noll använda satelliter och osäkerhet över 50 m (valt riktvärde). Endast källkod. Äldre testprotokoll gäller 2.1.

# Spårning Radio 2.2.0

Debug-APK är byggd och lintad. Telefonprov enligt TESTPROTOKOLL.md är inte körda. Samma paket som diagnostikappen 2.0, se.sparningradio.diagnostics. En APK med samma signeringsnyckel kan ersätta 2.0. Installera inte över en befintlig app utan att kontrollera paket och signatur. Ingen ändring av telefonen har gjorts.

## Användning efter bygge

1. Ge telefonbehörighet för SIM-listan. Använd platsknappen för exakt plats. På äldre Android hanteras behörigheten genom systemdialogen.
2. Välj Uppdatera nät och SIM. SIM-numret är ordningen i den aktuella listan och kan ändras. Jämför med operatören på skärmen. Android kan lämna äldre data eller inget svar. Värden med okänd ålder eller minst 30 sekunders ålder ger inga signalråd. −110 dBm är ett grovt riktvärde för RSRP. En LTE-cell utesluter inte 5G.
3. Starta satellittest utomhus. GNSS-sessionen slutar efter 60 sekunder, vid manuellt stopp eller när aktiviteten stoppas. Satellitantal, medelvärde av rapporterade C/N₀ och horisontell noggrannhet är olika mått. TTFF använder systemets första fix eller tiden till första giltiga positionsprov i sessionen. En redan aktiv mottagare påverkar resultatet.
4. Granska rapporten innan du sparar. När appen lämnas och aktiviteten stoppas rensas mätningen. Den godkända texten finns tillfälligt kvar vid filval. Om processen försvinner måste en ny rapport skapas. Välj en lokal mapp för att undvika synkning.
5. Lokala råd körs utan nät. Extern AI är frivillig. Efter godkännande kan du välja en app som tar emot vanlig text, exempelvis Gemma om den stödjer detta. Ingen inbyggd språkmodell, direkt molnkoppling eller garanterad EU-lagring. Androids delningsmeny kan visa textförhandsvisning.
6. Granska open-radio.macro före import. Den ska enbart öppna appen från en genväg på en upplåst enhet. Om importformatet inte stöds väljer du manuellt genväg, starta Spårning Radio och villkoret upplåst enhet.

## Verifiering

Kör bash tests/run.sh med JDK 17 eller senare och Python 3. De 8 ursprungliga testerna gäller den äldre Diagnosis-klassen. Den nya skärmen använder Snapshot.tips och testas separat i SnapshotTest. Syntaxkontrollen av Java löser inte Android-typer.

Bygg med JDK 17, Android SDK 37, Build Tools 36.0.0, ANDROID_HOME och nätåtkomst till Gradle, Google Maven och Maven Central. Kör bash verify.sh på Linux eller starta arbetsflödet Android 37 manuellt i GitHub Actions. Kontrollera alla beroenden före distribution. Första körningen genererar Wrapper, låsfil och verifieringsmetadata. De medföljer inte källpaketet. Jämför med betrodda oberoende kontrollsummor och versionshantera de granskade filerna. Automatiskt genererade kontrollsummor garanterar inte att första hämtningen var säker.

Skriptet jämför två rena byggen, kontrollerar debug-signaturen, skriver SHA-256 och samlar bygginformation i evidence. Debugnycklar kan skilja sig mellan maskiner. Release är osignerad. För distribution krävs separat skyddad signering, apksigner verify --verbose --print-certs och ny SHA-256. Inga nycklar ingår.

## Status per prioritet

- P0. Debugbygget kompilerar mot API 37 och lintDebug går igenom. Platsknappen använder LocationButton 1.0.0-alpha01 med setOnPermissionResultListener och setOnErrorListener, eftersom den publicerade alfaklassen saknar LocationButtonListener. Verklig behörighetshantering på telefon återstår.
- P1. Systemtema, svenska strängresurser för kontroller, skalbar text och rubriker finns. Vissa statusmeddelanden ligger kvar i Java. Kontrollera TalkBack, stor text, eSIM och radio på telefon. Byggberoendenas låsning återstår att köra och granska.
- P2. Manuell textdelning och startmakro finns. Verifiering av mottagare, makroimport, signerad release och reproducerbarhet återstår.

## Underlag

[Android Gradle Plugin](https://developer.android.com/build/releases/agp-9-5-0-release-notes) · [Gradles kontrollsummor](https://gradle.org/release-checksums/) · [Platsknapp](https://developer.android.com/reference/androidx/core/locationbutton/package-summary) · [LTE](https://developer.android.com/reference/android/telephony/CellSignalStrengthLte)
