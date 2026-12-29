# Security- & Code-Audit — Fernweh v1.2

Datum: 2026-12-08 · Scope: kompletter App-Code (`app/src/main`), Manifest, Gradle-Config, CI-Workflow, Secret-Handling.

**Gesamteindruck:** Kein High/Critical-Finding. Die App hat **keinerlei Netzwerkzugriff**, keine Deep Links, keine WebViews — die Angriffsfläche ist minimal. Daten liegen standardmäßig im privaten App-Speicher; ein ausdrücklicher Export nach Downloads oder über den Teilen-Dialog verlässt ihn. Die Befunde unten sind überwiegend Medium/Low (Berechtigungen, DoS-Vektor, Performance).

---

## 1. Security-Audit

### 1.1 Berechtigungen (Manifest)

| Permission | Bewertung |
|---|---|
| `SCHEDULE_EXACT_ALARM` | OK — wird für die 30-s-Widget-Updates gebraucht; `canScheduleExactAlarms()`-Fallback vorhanden. Hinweis: Play-Store-Policy-sensitiv, für Sideload unkritisch. |
| `USE_EXACT_ALARM` | **Überflüssig** — reserviert für Wecker-Apps, wird vom Code nie allein vorausgesetzt. **Empfehlung: entfernen** (reduziert Berechtigungsfläche). |
| `RECEIVE_BOOT_COMPLETED` | OK — startet die Alarm-Kette nach Neustart. |

### 1.2 Exported Components

- `MainActivity` exported=true — korrekt (Launcher). Externe Trip-Extras werden ignoriert; Bearbeitungen laufen über die nicht exportierte `TripOpenActivity` mit validierter ID.
- `CountdownWidgetProvider` exported=true — systembedingt nötig (`APPWIDGET_UPDATE`).
  **Medium:** Die eigene Action `...ACTION_TICK` steht zusätzlich im Intent-Filter → **jede App kann diesen Broadcast senden** und damit Widget-Render + Alarm-Reschedule auslösen (Battery-DoS-Vektor, keine Daten preisgegeben).
  **Empfehlung:** Custom Action aus dem Manifest-Filter entfernen (explicite Broadcasts per PendingIntent brauchen keinen Filter-Eintrag) und/oder Receiver mit einer `signature`-Permission schützen:
  `<permission android:name="dev...SIG" android:protectionLevel="signature"/>` + `android:permission` am Receiver.

### 1.3 PendingIntents

PendingIntents verwenden nach Möglichkeit `FLAG_IMMUTABLE`. Das Listen-Template ist für Fill-in-Intents mutable; Ziele und Trip-IDs werden validiert. Alarm-Intents verwenden eindeutige Data-URIs pro Reise.

### 1.4 Datenspeicherung

- SharedPreferences + Bilder im internen Speicher (`MODE_PRIVATE`), Dateinamen aus `Long`-ID (kein Path-Traversal möglich). OK.
- `allowBackup=false`: keine Cloud-Sicherung der App-Daten (Notiz: Debug-APKs sind debuggable → Daten via adb auslesbar; nie Debug auf Geräten mit echten Daten installieren).
- `org.json`-Parsing eigener, privater Prefs ist vertrauenswürdig; externer JSON-Import wird gesondert größen-, schema- und wertvalidiert (siehe 1.6). OK.

### 1.5 Bildverarbeitung

- Decode mit `inJustDecodeBounds` + `inSampleSize` gegen 1280 px (Bildimport), 1024 px (Preview), 480 px (Widget) und 96 px (Thumbnails) — OOM durch Dimensionen begrenzt. OK.
- Widget-Dekodierung läuft auf einem Single-Thread-Executor. Neue Bilder werden als Pending-Datei staged und erst beim Speichern committed; beim Löschen existiert ein Undo-Backup.

### 1.6 Netzwerk / externe Eingaben

- Kein `INTERNET`-Permission, keine HTTP-Calls, keine Deep Links, keine ContentProvider, kein WebView. Foto kommt über System Photo Picker (keine Storage-Permission nötig). **Bestens.**
- Import: begrenzter Stream (max. 1.000.000 Bytes und 500 Reisen), Schema-/Typ-/ID-/Datumsprüfung, Duplikate abgelehnt, Verarbeitung im Hintergrund und Bestätigung vor dem Ersetzen der Bestandsliste.
- Export: nur durch ausdrückliche Nutzeraktion. Die JSON-Liste wird nach Downloads oder über `ACTION_SEND` übergeben und verlässt damit den privaten App-Speicher; Hintergrundbilder werden nicht exportiert.

### 1.7 Secrets / Supply Chain

- `keystore.properties`, `keystore/`, `local.properties` sind gitignored und nicht im Repo (`git ls-files` verifiziert, History sauber). CI-Secrets enthalten den Keystore — Secret-Werte sind nur für Repo-Admins sichtbar, werden nicht geloggt. OK.
- Keystore-Passwort: siehe Punkt 6 — **erledigt** (starkes Zufallspasswort, nur lokal in gitignored-Dateien).
- CI-Workflow: `permissions: contents: write` only, Secrets werden nicht geloggt. OK.

### 1.8 Alarm/Battery

- `setExactAndAllowWhileIdle(RTC_WAKEUP)` alle 30 s weckt das Gerät 2×/min — dokumentierter Trade-off.
- `WidgetScheduler` berücksichtigt Countdown- und Listen-Widgets; ohne vorhandene Widget-IDs wird die Alarm-Kette cancelled.

---

## 2. Code-Audit

### 2.1 Bugs / Drift

- Die ursprünglich hier gelisteten Fehlermeldungen, KDoc- und Image-Picker-Races sind behoben (siehe Abschnitt 3). Formularzustand, Bild-Transaktionen und die aktuellen Alarm-/Widget-Abläufe sind durch Robolectric-Tests abgedeckt.

### 2.2 Performance / Robustheit

- **Info:** Bitmap-Dekodierung im Provider läuft off-thread; Widget-Bitmaps sind auf 480 px begrenzt (siehe 1.5).
- **Info:** `TripStorage.getTrips()` parst JSON bei jedem Aufruf (alle 30 s + UI) — bei wenigen Reisen unkritisch; Caching optional.
- **Info:** Force-Stop beendet die Alarm-Kette bis zum nächsten Boot/Widget-Event — akzeptiertes Verhalten.

### 2.3 Code-Qualität

- **Info:** Farben sind nach `colors.xml` ausgelagert (siehe Abschnitt 3).
- **Info:** JUnit-/Robolectric-Tests decken Countdown, Storage/Migration, Alarme/Widgets, Activities, Import, Bilder und Formularzustand ab (`:app:testDebugUnitTest`, läuft auch im Release-CI).
- Positiv: PendingIntents überwiegend immutable, mit dokumentierter mutable Ausnahme für das Listen-Template; Release minify mit Keep-Regeln für Provider/Trip, Manifest-Komponenten korrekt deklariert (`exported` überall gesetzt), vorhandene SPDX-Header beibehalten, `.gitattributes` gegen CRLF-Drift.

---

## 3. Empfohlene Maßnahmen (Priorität) — Stand: umgesetzt

1. ~~`USE_EXACT_ALARM` aus dem Manifest entfernen~~ **erledigt** (nur noch `SCHEDULE_EXACT_ALARM` + `RECEIVE_BOOT_COMPLETED`).
2. ~~`ACTION_TICK` aus dem Receiver-Intent-Filter nehmen + `signature`-Permission am Receiver~~ **erledigt** — `dev.susertux.fernweh.permission.TICK` (protectionLevel=signature) schützt den Receiver; System-Broadcasts (APPWIDGET_UPDATE, BOOT_COMPLETED) bleiben möglich, Fremde-Apps-Broadcasts werden verworfen.
3. ~~Alarm nur schedulen, wenn Widget-Instanzen existieren~~ **erledigt** — `WidgetScheduler` prüft Countdown- und Listen-Widget-IDs und cancelled ohne Widgets.
4. ~~Bitmap-Dekodierung im Provider off-thread; `MAX_WIDGET_IMAGE` 480 px~~ **erledigt** — Rendering auf Single-Thread-Executor, Bitmap max. 480 px.
5. ~~Kleinfixes~~ **erledigt** — korrekte Fehlermeldung in `saveTrip` (`error_no_form`), KDoc-Drift behoben, Image-Picker-Trip-ID wird beim Öffnen capturt (`pendingImageTripId`), Farben nach `colors.xml` ausgelagert.
6. ~~Keystore-Passwort stärken~~ **erledigt** — neues Keystore (RSA-4096, Alias `fernweh`) mit 40-stelligem Zufallspasswort; liegt nur lokal in `keystore/fernweh-release.jks` + `keystore.properties` (beide gitignored, nicht im Repo). Keystore-Datei und Passwort extern im Passwort-Manager sichern — ohne Keystore keine signierten Updates möglich. Siehe docs/DEVELOPMENT.md „Roadmap".

---

## 4. Externer APK-Audit (APK Auditor 3.0, 09.12.2026)

Scan der Release-APK **v1.3** (SHA-256 `69838c29…`, versionCode 4) — Security-Score 92, 3 Findings (alle `error` laut Tool), Disposition:

| Finding | Disposition |
|---|---|
| `allow_backup` (`android:allowBackup=true`) | **Behoben (Store-Vorbereitung v1.6)** — `allowBackup=false`: Play Data Safety verlangt eine klare Ansage; Reisen/Fotos sind nicht backup-kritisch. Release-APK ist nicht debuggable (im SARIF bestätigt). |
| `exported_activity` (`MainActivity` exported, ohne Permission) | **False Positive** — Launcher-Activity muss `exported=true` sein; externe Trip-Extras werden ignoriert (siehe 1.2). |
| `no_nsc` (fehlendes `network_security_config`) | **Behoben in v1.4** — `res/xml/network_security_config.xml` mit `cleartextTrafficPermitted="false"` + Manifest-Attribut. App hat ohnehin kein INTERNET-Permission; reine Defense-in-Depth. |
