# Security- & Code-Audit — Fernweh v1.2

Datum: 2026-12-08 · Scope: kompletter App-Code (`app/src/main`), Manifest, Gradle-Config, CI-Workflow, Secret-Handling.

**Gesamteindruck:** Kein High/Critical-Finding. Die App hat **keinerlei Netzwerkzugriff**, keine Deep Links, keine WebViews — die Angriffsfläche ist minimal. Daten liegen ausschließlich im privaten App-Speicher. Die Befunde unten sind überwiegend Medium/Low (Berechtigungen, DoS-Vektor, Performance).

---

## 1. Security-Audit

### 1.1 Berechtigungen (Manifest)

| Permission | Bewertung |
|---|---|
| `SCHEDULE_EXACT_ALARM` | OK — wird für die 30-s-Widget-Updates gebraucht; `canScheduleExactAlarms()`-Fallback vorhanden. Hinweis: Play-Store-Policy-sensitiv, für Sideload unkritisch. |
| `USE_EXACT_ALARM` | **Überflüssig** — reserviert für Wecker-Apps, wird vom Code nie allein vorausgesetzt. **Empfehlung: entfernen** (reduziert Berechtigungsfläche). |
| `RECEIVE_BOOT_COMPLETED` | OK — startet die Alarm-Kette nach Neustart. |

### 1.2 Exported Components

- `MainActivity` exported=true — korrekt (Launcher), parst keine Extras. OK.
- `CountdownWidgetProvider` exported=true — systembedingt nötig (`APPWIDGET_UPDATE`).
  **Medium:** Die eigene Action `...ACTION_TICK` steht zusätzlich im Intent-Filter → **jede App kann diesen Broadcast senden** und damit Widget-Render + Alarm-Reschedule auslösen (Battery-DoS-Vektor, keine Daten preisgegeben).
  **Empfehlung:** Custom Action aus dem Manifest-Filter entfernen (explicite Broadcasts per PendingIntent brauchen keinen Filter-Eintrag) und/oder Receiver mit einer `signature`-Permission schützen:
  `<permission android:name="dev...SIG" android:protectionLevel="signature"/>` + `android:permission` am Receiver.

### 1.3 PendingIntents

Alle PendingIntents verwenden `FLAG_IMMUTABLE` — korrekt. Widget-Tap öffnet eigene Activity ohne Extras. OK.

### 1.4 Datenspeicherung

- SharedPreferences + Bilder im internen Speicher (`MODE_PRIVATE`), Dateinamen aus `Long`-ID (kein Path-Traversal möglich). OK.
- `allowBackup=true`: Backups enthalten Reisen + Foto — beabsichtigt, OK (Notiz: Debug-APKs sind debuggable → Daten via adb auslesbar; nie Debug auf Geräten mit echten Daten installieren).
- `org.json`-Parsing nur eigener, privater Prefs — vertrauenswürdige Quelle. OK.

### 1.5 Bildverarbeitung

- Decode mit `inJustDecodeBounds` + `inSampleSize` gegen 1280 px (App) bzw. 560 px (Widget) — OOM durch Dimensionen begrenzt. OK.
- **Low:** Decode im Widget-Provider läuft auf dem Main-Thread (BroadcastReceiver) alle 30 s → potenzieller Jank. Empfehlung: Off-Thread dekodieren.

### 1.6 Netzwerk / externe Eingaben

- Kein `INTERNET`-Permission, keine HTTP-Calls, keine Deep Links, keine ContentProvider, kein WebView. Foto kommt über System Photo Picker (keine Storage-Permission nötig). **Bestens.**

### 1.7 Secrets / Supply Chain

- `keystore.properties`, `keystore/`, `local.properties` sind gitignored und nicht im Repo (`git ls-files` verifiziert, History sauber). CI-Secrets enthalten den Keystore — Secret-Werte sind nur für Repo-Admins sichtbar, werden nicht geloggt. OK.
- Keystore-Passwort: siehe Punkt 6 — **erledigt** (starkes Zufallspasswort, nur lokal in gitignored-Dateien).
- CI-Workflow: `permissions: contents: write` only, Secrets werden nicht geloggt. OK.

### 1.8 Alarm/Battery

- `setExactAndAllowWhileIdle(RTC_WAKEUP)` alle 30 s weckt das Gerät 2×/min — dokumentierter Trade-off.
- **Medium:** `WidgetScheduler.updateWidgetsAndSchedule()` wird beim Speichern auch **ohne platziertes Widget** aufgerufen → Alarm-Kette läuft leer mit. Empfehlung: erst schedulen, wenn `getAppWidgetIds()` nicht leer ist.

---

## 2. Code-Audit

### 2.1 Bugs / Drift

- **Low:** `MainActivity.saveTrip()` — bei `editingTripId == null` wird die Meldung `error_no_datetime` („Bitte zuerst ein Abflugdatum wählen“) gezeigt — falscher Text für diesen Fall.
- **Low:** KDoc von `CountdownWidgetProvider` nennt noch „HH:MM:SS“ — Sekunden wurden in v1.1 entfernt. Doku-Drift.
- **Low:** Race in `MainActivity`: `pickImage`-Callback nutzt `editingTripId!!` — wechselt der Nutzer während des Pickers die bearbeitete Reise, landet das Bild evtl. in der falschen Datei. Fix: ID beim Launchen in lokale `val` capturen.

### 2.2 Performance / Robustheit

- **Low:** Bitmap-Dekodierung im Provider auf dem Main-Thread (siehe 1.5).
- **Low:** Widget-Bitmap max. 560 px → bis ~1 MB ARGB — nahe am 1-MB-Binder-Limit pro Transaktion. Bei mehreren Widget-Instanzen jeweils eigene Transaktion (OK), evtl. auf 480 px senken.
- **Info:** `TripStorage.getTrips()` parst JSON bei jedem Aufruf (alle 30 s + UI) — bei wenigen Reisen unkritisch; Caching optional.
- **Info:** Force-Stop beendet die Alarm-Kette bis zum nächsten Boot/Widget-Event — akzeptiertes Verhalten.

### 2.3 Code-Qualität

- **Low:** Hartkodierte Farben in Layouts (`#666666`, `#E6FFFFFF`) → nach `colors.xml` auslagern.
- **Info:** Unit-Tests für Countdown-Logik + TripStorage-JSON vorhanden (seit v1.3, `:app:testDebugUnitTest`, läuft auch im Release-CI).
- Positiv: PendingIntent-Immutability durchgängig, Release minify mit Keep-Regeln für Provider/Trip, Manifest-Komponenten korrekt deklariert (`exported` überall gesetzt), SPDX-Header überall, `.gitattributes` gegen CRLF-Drift.

---

## 3. Empfohlene Maßnahmen (Priorität) — Stand: umgesetzt

1. ~~`USE_EXACT_ALARM` aus dem Manifest entfernen~~ **erledigt** (nur noch `SCHEDULE_EXACT_ALARM` + `RECEIVE_BOOT_COMPLETED`).
2. ~~`ACTION_TICK` aus dem Receiver-Intent-Filter nehmen + `signature`-Permission am Receiver~~ **erledigt** — `dev.susertux.fernweh.permission.TICK` (protectionLevel=signature) schützt den Receiver; System-Broadcasts (APPWIDGET_UPDATE, BOOT_COMPLETED) bleiben möglich, Fremde-Apps-Broadcasts werden verworfen.
3. ~~Alarm nur schedulen, wenn Widget-Instanzen existieren~~ **erledigt** — `updateWidgetsAndSchedule` und der TICK-Handler prüfen `getAppWidgetIds().isNotEmpty()`.
4. ~~Bitmap-Dekodierung im Provider off-thread; `MAX_WIDGET_IMAGE` 480 px~~ **erledigt** — Rendering auf Single-Thread-Executor, Bitmap max. 480 px.
5. ~~Kleinfixes~~ **erledigt** — korrekte Fehlermeldung in `saveTrip` (`error_no_form`), KDoc-Drift behoben, Image-Picker-Trip-ID wird beim Öffnen capturt (`pendingImageTripId`), Farben nach `colors.xml` ausgelagert.
6. ~~Keystore-Passwort stärken~~ **erledigt** — neues Keystore (RSA-4096, Alias `fernweh`) mit 40-stelligem Zufallspasswort; liegt nur lokal in `keystore/fernweh-release.jks` + `keystore.properties` (beide gitignored, nicht im Repo). Keystore-Datei und Passwort extern im Passwort-Manager sichern — ohne Keystore keine signierten Updates möglich. Siehe docs/DEVELOPMENT.md „Roadmap".

---

## 4. Externer APK-Audit (APK Auditor 3.0, 09.12.2026)

Scan der Release-APK **v1.3** (SHA-256 `69838c29…`, versionCode 4) — Security-Score 92, 3 Findings (alle `error` laut Tool), Disposition:

| Finding | Disposition |
|---|---|
| `allow_backup` (`android:allowBackup=true`) | **Behoben (Store-Vorbereitung v1.6)** — `allowBackup=false`: Play Data Safety verlangt eine klare Ansage; Reisen/Fotos sind nicht backup-kritisch. Release-APK ist nicht debuggable (im SARIF bestätigt). |
| `exported_activity` (`MainActivity` exported, ohne Permission) | **False Positive** — Launcher-Activity muss `exported=true` sein; parst keine Extras (siehe 1.2). |
| `no_nsc` (fehlendes `network_security_config`) | **Behoben in v1.4** — `res/xml/network_security_config.xml` mit `cleartextTrafficPermitted="false"` + Manifest-Attribut. App hat ohnehin kein INTERNET-Permission; reine Defense-in-Depth. |
