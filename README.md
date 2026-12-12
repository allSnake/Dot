# dot Control Center v0.2 (inoffiziell)

Native Android-Companion-App in Java (Android 8+, SDK 35). Basiert auf v0.1; Paketname bleibt `de.dotwidget.app`. Keine Internetberechtigung, keine externen Bibliotheken, kein API-Key und kein ChatGPT-Login in der Companion-App.

## Funktionen und Datenquellen

- **Dashboard:** lokale Aufgaben anlegen, erledigen, wieder öffnen und löschen. Die Liste bleibt nach dem Neustart erhalten (private SharedPreferences). Sie ist keine Liste der serverseitigen dot-Aufgaben.
- **Kalender:** optionale Android-Leseberechtigung. Zeigt heutige Ereignisse sichtbarer lokaler bzw. synchronisierter Kalender einschließlich wiederkehrender Termine. Keine Änderungen am Kalender; Termine werden nicht dauerhaft gespeichert.
- **ChatGPT-Mitteilungen:** optionale Systemfreigabe für einen NotificationListenerService. Android gewährt grundsätzlich Zugriff auf Benachrichtigungen anderer Apps; der Code filtert sofort nach `com.openai.chatgpt`. Nur Titel aktiver ChatGPT-Mitteilungen (keine Gruppen-Zusammenfassungen) werden im Arbeitsspeicher gehalten. Keine dauerhafte Historie, kein Versand, kein Lesen des Chatverlaufs und keine zuverlässige Unterscheidung zwischen dot und anderen ChatGPT-Mitteilungen. Android kann Inhalte ausblenden; bereits entfernte Mitteilungen werden nicht angezeigt.
- **Widget:** kompakte Schnellzugriffe; ab 175 dp verfügbarer Höhe zusätzlich Anzahl offener lokaler Aufgaben, heutiger Termine und aktiver ChatGPT-Mitteilungen. Keine vertraulichen Titel auf dem Homescreen. Aktualisierung bei Aufgabenänderungen, Benachrichtigungsereignissen, App-Start und durch Android ungefähr alle 30 Minuten (nicht garantiert); Kalenderänderungen können bis zur Aktualisierung verzögert erscheinen. Kopfzeile öffnet Dashboard.
- **Nachrichten:** lokale Schnellvorlagen (inkl. dot-Aufgabenstatus) und Texteingabe. Kopiert in die Android-Zwischenablage und öffnet ChatGPT. Dort dot-Tab wählen, einfügen, selbst absenden. Kein automatischer Versand oder Empfang.

Es ist keine öffentliche Schnittstelle zum bestehenden persönlichen dot dokumentiert. Die OpenAI Agents API ist keine hier nachgewiesene Schnittstelle zu diesem dot. Keine simulierten Live-Daten und kein inoffizieller Zugriff auf ChatGPT-Sitzungen.

## Installation: Android Studio

1. ZIP entpacken. Den Ordner `DotWidget` mit der `settings.gradle` in Android Studio öffnen.
2. Android SDK 35, JDK 17 und Gradle 8.9 installieren/auswählen (Android Gradle Plugin 8.7.3). Ein Gradle-Wrapper ist nicht enthalten; falls die IDE nach einer Gradle-Distribution fragt, Gradle 8.9 auswählen.
3. Pixel über USB verbinden, USB-Debugging aktivieren und Run drücken. Alternativ lokal mit `gradle :app:assembleDebug` bauen. APK: `app/build/outputs/apk/debug/app-debug.apk`.
4. APK installieren. App öffnen, bei Bedarf Kalender- und Mitteilungszugriff freigeben. Auf „Widget hinzufügen“ tippen oder Homescreen lange drücken > Widgets > dot Control Center. Widget vertikal vergrößern für die Statusübersicht.
5. Update von v0.1: gleicher Paketname; APK muss mit demselben Schlüssel signiert sein. Sonst erst alte App deinstallieren (löscht lokale App-Daten) oder mit dem ursprünglichen Schlüssel neu bauen.

## Alternativ: APK über GitHub erstellen

1. Neues (vorzugsweise privates) GitHub-Repository anlegen und den **Inhalt** von `DotWidget` einschließlich `.github` hochladen, nicht den übergeordneten Ordner.
2. Unter Actions > Android Debug APK > Run workflow starten. Bei Push auf main/master wird der Workflow ebenfalls ausgelöst.
3. Nach erfolgreichem Build das Artefakt `dot-control-center-debug` herunterladen, entpacken und die APK auf dem Handy installieren. Android kann die Installation aus unbekannten Quellen zunächst blockieren; nur die eigene APK installieren und Freigabe anschließend wieder deaktivieren.
4. Debug-Signaturen verschiedener CI-Läufe können sich unterscheiden; zum dauerhaften Aktualisieren denselben Signaturschlüssel verwenden.

## Datenschutz und Freigaben

Kalender- und Mitteilungszugriff sind freiwillig. Widerruf in den Android-Einstellungen. Kalender und Benachrichtigungen sind nur lokal verfügbar. Android erlaubt der App keine Internetverbindung. Der optionale Wechsel zu ChatGPT öffnet die offizielle App separat. Die lokale Aufgabenliste wird durch „App-Daten löschen“ entfernt. Zwischenablage wird durch Android verwaltet.

## Teststatus

Quellcode-Prototyp: XML und Ressourcenreferenzen werden statisch geprüft; Android SDK und Gradle standen in der Erstellungsumgebung nicht zur Verfügung. Kein kompilierter oder auf einem Pixel getesteter Build; der GitHub-Workflow ist vorbereitet, aber nicht ausgeführt. Die Funktionen sind implementiert, ihre Laufzeitfunktion muss auf einem Gerät verifiziert werden.

Manueller Testplan: App öffnen; Aufgabe erstellen, abhaken, wieder öffnen, löschen; App-Neustart und Persistenz prüfen; Kalenderberechtigung erlauben/verweigern/widerrufen; Termine inklusive ganztägiger und wiederkehrender Termine prüfen; Mitteilungszugriff erlauben und echte ChatGPT-Mitteilungen posten/entfernen, andere App-Mitteilungen dürfen nicht angezeigt werden; Widget hinzufügen/vergrößern/verkleinern; Nachricht kopieren, ChatGPT öffnen, im dot-Tab einfügen; Hoch-/Querformat und Android-Systemleisten testen.

## Quellen
- https://help.openai.com/de-de/articles/20001530-getting-started-with-your-dot
- https://developer.android.com/reference/android/service/notification/NotificationListenerService
- https://developer.android.com/identity/providers/calendar-provider
