# Krypteringsprogram

En fristående HTML-fil för att kryptera och dekryptera meddelanden, filer, anteckningar och kontakter. Filen gör inga nätverksanrop.

## Användning

1. Öppna `index.html` i en aktuell webbläsare.
2. Skriv en lösenfras med minst 10 tecken.
3. Kryptera ett meddelande och dela chiffertexten som börjar med `KP1.`.
4. Mottagaren öppnar samma fil, klistrar in chiffertexten och skriver samma lösenfras.

Anteckningar och kontakter sparas krypterade i webbläsarens lokala lagring. Exportera valvet om uppgifterna ska flyttas till en annan enhet.

## Format KP1

Chiffertexten börjar med `KP1.` följt av base64url. Byten innehåller version, nyckelmetod, chiffer, antal iterationer, salt, IV och AES-256-GCM-data.

Appen läser version och iterationer ur kuvertet. Därför kan ett äldre KP1-meddelande öppnas även om en senare version använder fler iterationer. En okänd version ger ett tydligt fel i stället för att gissa.

Lösenfrasen sparas inte. En glömd lösenfras går inte att återställa.
