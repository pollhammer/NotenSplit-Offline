# NotenSplit Offline – Version 0.1.0

Eigenständiger deutschsprachiger Android-Nachbau der Grundidee von Partifi, kein offizieller Port. Keine Internetberechtigung, Werbung, Konten oder Drittanbieter-Bibliotheken zur Laufzeit. Android 5.0 (API 21) oder neuer.

## APK
Unter Actions > Android APK den erfolgreichen Build öffnen und NotenSplit-Offline-APK herunterladen, ZIP entpacken und NotenSplit-Offline.apk installieren. Debug-signierte Testversion, nicht für den Play Store. GitHub Actions unterliegt dem Kontingent des Kontos.

## Bedienung
1. Lokale PDF öffnen; sie wird in die private App-Ablage kopiert.
2. Trennlinien zwischen den Notensystemen verschieben, hinzufügen oder löschen. Abschnitte antippen und benennen. Gemeinsame Angaben als all, ausgelassene Abschnitte als skip benennen.
3. Stimmenfolge kann wiederkehrende Namen auf allen Seiten vergeben. Jede Seite kontrollieren.
4. Vorschau und PDF-Stimmen exportieren. A4-Raster-PDFs, kein Erhalt der Originalvektoren.
5. Projekte werden lokal gespeichert.

## Grenzen
Die Erkennung ist heuristisch, keine OMR, keine automatische Instrumenterkennung. Keine Onlinebibliothek, Cue-Verkleinerung oder manuell steuerbaren Seitenumbrüche. Kein vollständiger Ersatz für sämtliche Partifi-Funktionen. Gerätetest noch erforderlich. Vor produktiver Nutzung mit lokalen PDFs im Flugmodus testen.

## Build
JDK 17, Android SDK 35, Gradle 8.9. gradle :app:assembleDebug. bash tests/test.sh wiederholt die zwei synthetischen Erkennungstests.
