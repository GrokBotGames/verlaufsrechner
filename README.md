# Verlaufsrechner

Android-Rechner mit Verlauf: links (Querformat/Tablet) bzw. oben (Hochformat) die gespeicherten Rechnungen,
rechts bzw. unten der Rechner. Antippen eines Eintrags übernimmt das Ergebnis zum Weiterrechnen,
Langdruck öffnet das Menü (Benennen, Anheften, Kopieren, Löschen mit Rückgängig).

Paketname: `de.grokbotgames.rechner` · Mindest-Android: 8.0 (API 26) · Version 0.1.0

> Sicherheit: Rechnet komplett offline · keine Internet-Berechtigung · keine Daten verlassen das Gerät

## Modi (Menü links, jeder Modus in den Einstellungen abschaltbar)

- **Standardrechner**: + − × ÷, Klammern, Prozent (`100 + 19 %` = 119), Vorzeichen, Komma; optional wissenschaftlich (√, Potenz, π, n!, sin/cos/tan, ln/log).
- **Zinsrechner**: einfache Zinsen, jede Größe (Zinsen, Kapital, Zinssatz, Laufzeit) lösbar, Laufzeit in Jahren/Monaten/Tagen (360-Tage-Methode).
- **Zinseszins & Sparplan**: Startkapital, Monatsrate (Monatsende/-anfang), Zinssatz, Laufzeit, Zinsintervall (jährlich bis monatlich), Tabelle pro Jahr.
- **Darlehen & Tilgungsplan**: Betrag, Sollzins, Vorgabe Anfangstilgung / Monatsrate / Laufzeit, jährliche Sondertilgung, Zinsbindung mit Restschuld, Tilgungsplan pro Jahr.
- **Prozentrechner**: x % von y, Anteil, Grundwert, Aufschlag, Abschlag, Veränderung in %.
- **Brutto/Netto (MwSt)**: 19 %, 7 % oder freier Satz.
- **Rabatt & Skonto**: Preis nach Rabatt und Skonto, Ersparnis, effektiver Skonto-Jahreszins.
- **Einheiten**: Länge, Gewicht, Fläche, Volumen, Temperatur, Geschwindigkeit, Kraftstoffverbrauch.

Ergebnisse aller Modi lassen sich mit „In Verlauf speichern“ in den Verlauf legen.

## Rechengenauigkeit

Eigener rekursiver Parser (kein `eval`, keine Script-Engine) und `BigDecimal` (34 Stellen): `0,1 + 0,2 = 0,3`.
Darlehen: Monatszins = Sollzins/12, Zinsen und Rate auf Cent gerundet. Referenzwerte im Test
(`FinanceTest`): 100.000 € · 5 % · 10 Jahre = 1.060,66 €/Monat; 200.000 € · 4 % · 30 Jahre = 954,83 €;
300.000 € · 3,5 % · 25 Jahre = 1.501,87 €. Alle Finanzergebnisse ohne Gewähr.

## Installation (APK)

1. `Verlaufsrechner-0.1.0.apk` aus den [Releases](https://github.com/GrokBotGames/verlaufsrechner/releases) laden.
2. Datei öffnen, bei Nachfrage einmal „Installation aus unbekannten Quellen“ für die öffnende App erlauben.
3. Updates mit demselben Schlüssel signiert: einfach drüberinstallieren, Verlauf bleibt erhalten.

## Sicherheit

- Keine Internet-Berechtigung, keine weiteren Berechtigungen, kein Tracking, keine Werbung.
- Daten nur im privaten App-Speicher (DataStore); `allowBackup=false`, Cloud-/Geräte-Transfer ausgeschlossen.
- R8-Minify im Release, Signatur v2/v3 (RSA 4096).

## Bauen

```
./gradlew testDebugUnitTest assembleRelease bundleRelease
```

Der Signaturschlüssel liegt bewusst nicht im Repository.

## Prüfsummen (SHA-256)

```
587afabab8e5640a923b152a39c9b98f280ac3b15636d35a2ba329180da3f869  Verlaufsrechner-0.1.0.apk
fd084c9c2b3d55dbde2fc6e0b0250e2ba715baa7025b18b81529139868f6f27b  Verlaufsrechner-0.1.0.aab
```

Lizenz: Apache-2.0
