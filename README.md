<div align="center">

<img src="logo/logo.svg" width="800" alt="NotenSplit Offline Logo">

# NotenSplit Offline <br>v0.2.1
**PDF-Partituren ➔ Einzelstimmen**<br>
[APK by Manuel Pollhammer 2026](https://www.pollhammer.org)

![Android](https://img.shields.io/badge/Android-5.0%2B-3DDC84?logo=android&logoColor=white)
![Version](https://img.shields.io/badge/Version-0.2.1-176c65)
![Offline](https://img.shields.io/badge/Internetberechtigung-Keine-success)
![Kosten](https://img.shields.io/badge/Kosten-Kostenlos-success)

</div>

---

## 🚀 Was ist NotenSplit Offline?

**NotenSplit Offline** ist eine kostenlose Android-Anwendung zur Aufteilung von PDF-Partituren in einzelne Instrumental- oder Gesangsstimmen – direkt auf dem Smartphone oder Tablet.

Inspiriert von der Funktionsweise der Webanwendung [Partifi](https://partifi.org/), wurde NotenSplit Offline als eigenständige Android-Anwendung entwickelt. Die gesamte PDF-Verarbeitung erfolgt lokal auf dem Gerät – ohne Registrierung, Werbung oder Internetberechtigung.

## 📦 Komponenten

* **NotenSplit Offline APK:** Interaktiver Android-Editor mit PDF-Import, bearbeitbaren Trennlinien, Stimmenzuweisung, lokaler Projektverwaltung und Exportfunktion.
* **StaffDetector.java:** Algorithmus zur heuristischen Erkennung von Notensystemen und geeigneten Zwischenräumen, einschließlich eines speziellen Modus für zweizeilige Klaviernotation.
* **PDFBox-Android:** Lokal integrierte PDF-Bibliothek zur vektorbasierten Extraktion von Notenausschnitten und Ausgabe in Originalqualität.
* **GitHub Actions:** Automatisierte APK-Erstellung, Tests der Notensystemerkennung, Signaturprüfung und Kontrolle der Internetberechtigungen.

## 📝 Bedienung und Funktionsmodi

1. **Manuelle Stimmtrennung:**  
   Eine PDF-Partitur öffnen, die roten Trennlinien anpassen und den ausgewählten Notenabschnitten entsprechende Stimmenbezeichnungen zuweisen.

2. **Automatische Notensystemerkennung:**  
   Automatische Erkennung geeigneter Trennstellen zwischen den Notensystemen. Über das Menü kann zwischen einzelnen Notensystemen und zusammengehörigen Klaviersystemen gewählt werden.

3. **Wiederkehrende Besetzungen:**  
   Wiederkehrende Instrumenten- oder Gesangsstimmen automatisch zuweisen und individuelle Besetzungen als wiederverwendbare Vorlagen speichern. Mit `all` können gemeinsame Notenabschnitte allen Stimmen zugeordnet werden. Mit `skip` lassen sich einzelne Abschnitte von der Ausgabe ausschließen.

4. **Vorschau und Export:**  
   Eine Stimme auswählen, das Ergebnis in der Vorschau kontrollieren und die erzeugten Einzelstimmen als separate PDF-Dateien im A4-Format in einem lokalen Ordner speichern.

5. **Projektverwaltung:**  
   Gespeicherte Projekte erneut öffnen, umbenennen oder einzeln löschen. Alternativ kann die gesamte lokale Projektliste nach einer Sicherheitsabfrage geleert werden.

---

## 🛠️ Neu in v0.2.1: Entwicklerkennzeichnung und GitHub-Integration

* **Entwicklerhinweis:** Der Schriftzug „APK by Manuel Pollhammer 2026“ befindet sich direkt unterhalb des Anwendungstitels und ist mit [pollhammer.org](https://www.pollhammer.org) verlinkt.
* **GitHub-Direktzugriff:** Das offizielle Projekt-Repository kann direkt über das Anwendungsmenü unterhalb des Menüpunktes „Zoom zurücksetzen“ geöffnet werden.
* **Offline-Funktionalität bleibt erhalten:** Beide optionalen Verlinkungen werden im externen Browser geöffnet. Die Anwendung selbst benötigt weiterhin keine Internetberechtigung.
* **Überarbeitete Projektdokumentation:** Neu gestaltete README im Stil von [Office-Morph](https://github.com/pollhammer/office-morph), einschließlich aktualisierter Projektgrafik, Beschreibung und Installationsanleitung.

---

## ✨ Die wichtigsten Funktionen

* **Intelligente Notensystemerkennung:** Automatische Ermittlung geeigneter Trennstellen in den freien Zwischenräumen der Notensysteme.
* **Manuelle Bearbeitung der Trennlinien:** Trennlinien können hinzugefügt, entfernt oder durch Ziehen individuell positioniert werden.
* **Zoom-Funktion:** Vergrößerung der Partitur auf bis zu 350 % mit horizontaler Bildlaufmöglichkeit.
* **Wiederverwendbare Besetzungsvorlagen:** Individuelle Instrumental- und Gesangsbesetzungen speichern und bei weiteren Projekten erneut verwenden.
* **PDF-Export in Originalqualität:** Vektorbasierte PDF-Ausgabe unter Beibehaltung der ursprünglichen Vektorgrafiken und eingebetteten Bilder, sofern das Ausgangsdokument dies unterstützt.
* **Rastermodus:** Alternative PDF-Ausgabe, bei der ausschließlich die sichtbaren Notenausschnitte als gerenderte Bilder übernommen werden.
* **Automatisches A4-Seitenlayout:** Platzsparende Anordnung der ausgewählten Notenabschnitte auf den Ausgabeseiten.
* **Fortschrittsanzeige:** Prozentuale Anzeige des Bearbeitungsfortschritts sowie der aktuellen Seite beziehungsweise Stimme während der Vorschauerstellung, Stimmenzuweisung und des PDF-Exports.
* **Lokale Projektspeicherung:** Automatische Speicherung der Bearbeitungen direkt auf dem Gerät. Dauerhaftes Löschen erfolgt ausschließlich nach ausdrücklicher Bestätigung.
* **Keine Werbung, kein Benutzerkonto:** Sämtliche Kernfunktionen stehen kostenlos und vollständig offline zur Verfügung.

---

## 📋 Systemvoraussetzungen und Installation

* Android 5.0 (API 21) oder höher.
* Eine lokal verfügbare PDF-Partitur sowie ausreichend freier Gerätespeicher.
* Das aktuelle, erfolgreich erstellte Build-Artefakt **NotenSplit-Offline-0.2.1-APK** unter [GitHub Actions](https://github.com/pollhammer/NotenSplit-Offline/actions) herunterladen, die ZIP-Datei entpacken und die enthaltene APK öffnen. Gegebenenfalls muss die Installation aus dieser Quelle in den Android-Einstellungen erlaubt werden.
* Bei dieser Version handelt es sich um eine mit einem Debug-Schlüssel signierte Testversion. Version 0.2.1 verwendet eine eigenständige Anwendungs-ID, um bereits vorhandene Projekte aus den Versionen 0.1 und 0.2 vor unbeabsichtigtem Datenverlust zu schützen. Bestehende Projekte bleiben in den jeweiligen Vorgängerversionen erhalten und werden nicht automatisch übernommen.

## ⚙️ APK aus dem Quellcode erstellen

Für die lokale Erstellung der APK werden folgende Entwicklungswerkzeuge benötigt:

* Java Development Kit (JDK) 17
* Android SDK 35
* Gradle 8.9

```bash
bash tests/test.sh
gradle --no-daemon :app:assembleDebug
```

Der automatisierte Build-Prozess überprüft die APK-Signatur und stellt sicher, dass die Anwendung über keine Internetberechtigung (`android.permission.INTERNET`) verfügt.

## ⚠️ Technische Einschränkungen

Die automatische Notensystemerkennung basiert auf heuristischen Algorithmen und stellt keine vollständige optische Musikerkennung (Optical Music Recognition, OMR) dar. Daher sollten die automatisch ermittelten Trennlinien vor dem Export kontrolliert und gegebenenfalls manuell angepasst werden.

Der PDF-Export in Originalqualität verwendet Ausschnittmasken. Dabei können ausgeblendete Inhalte des ursprünglichen PDF-Dokuments technisch weiterhin eingebettet bleiben. Wenn ausschließlich die sichtbaren Notenausschnitte in der exportierten PDF-Datei enthalten sein sollen, empfiehlt sich die Verwendung des Rastermodus.

NotenSplit Offline bildet nicht sämtliche Funktionen der Webanwendung Partifi ab. Es wird empfohlen, jede neue Anwendungsversion vor dem produktiven Einsatz auf dem jeweiligen Android-Gerät zu testen.

## 🔗 Weiterführende Links

* **Entwickler:** [www.pollhammer.org](https://www.pollhammer.org)
* **GitHub-Repository:** [pollhammer/NotenSplit-Offline](https://github.com/pollhammer/NotenSplit-Offline)
* **APK-Downloads und Build-Prozesse:** [GitHub Actions](https://github.com/pollhammer/NotenSplit-Offline/actions)
* **Inspiration:** [Partifi](https://partifi.org/)
* **Integrierte PDF-Bibliothek:** [PDFBox-Android](https://github.com/TomRoush/PdfBox-Android) (Apache-Lizenz 2.0)

---

**Entwickelt von Manuel Pollhammer | Veröffentlichung 2026**
