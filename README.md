# Fernweh

Android-App mit Home-Screen-Widget, das den Countdown bis zur nächsten Reise anzeigt —
inklusive Hintergrundbild des Reiseziels.

Verbindliche Regeln für Agents/Sessions: [AGENTS.md](AGENTS.md).

## Funktionen

- **Mehrere Reisen verwalten**: Reiseliste in der App; über den Button
  **„+ Neue Reise"** klappt das Formular zum Anlegen auf (Bearbeiten durch
  Antippen einer Reise, „Abbrechen" ohne Speichern).
  Das Widget wählt automatisch die **nächste anstehende Reise**.
- **Home-Screen-Widget** (4x2 Zellen, skalierbar): zeigt Reiseziel, Countdown
  („Noch X Tage · HH:MM") und Abflugzeitpunkt ("Abflug: dd.MM.yyyy, HH:mm").
- **Pro Reise eigenes Hintergrundbild**: Foto pro Reise aus der Galerie als
  Widget-Hintergrund der jeweiligen Reise (mit dunklem Scrim für lesbaren Text).
  Ohne Bild: blauer Verlauf.
- **Einstellungs-App**: Reiseziel-Name, Abflugdatum/-uhrzeit (DatePicker + TimePicker),
  Hintergrundbild wählen, speichern. Tippen auf das Widget öffnet die App.
- **Live-Update**: alle 30 s über eine kettengesetzte `AlarmManager`-Alarmkette
  (minutengenaue Anzeige), neu gestartet nach Geräte-Neustart (`BOOT_COMPLETED`).
- **Zustände**: keine Reise konfiguriert → Hinweis „In der App einrichten";
  Abflugzeit erreicht → „Los geht's!".

## Voraussetzungen

- JDK 17+ (getestet mit Temurin 21)
- Android SDK mit Platform `android-37.2` und Build-Tools `37.0.0`
  (Pfad in `local.properties` als `sdk.dir` eintragen, z. B.
  `sdk.dir=C:\Users\<user>\AppData\Local\Android\Sdk`)
- Gradle über den Wrapper (`gradlew.bat` / `gradlew`), keine lokale Gradle-Installation nötig

## Build & Installation

```powershell
# Debug-APK bauen
.\gradlew.bat :app:assembleDebug        # Windows
./gradlew :app:assembleDebug             # Linux/macOS

# APK liegt dann hier:
app\build\outputs\apk\debug\app-debug.apk

# Auf Gerät/Emulator installieren
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Release-Build (signiert, minifiziert) — zum direkten Teilen

```powershell
# Keystore liegt unter keystore/fernweh-release.jks, Zugangsdaten in
# keystore.properties (gitignored — Keystore extern sichern, ohne ihn sind
# keine App-Updates möglich!)
.\gradlew.bat :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk
```

Release-APK ist mit dem Keystore signiert (V2), `minifyEnabled` + `shrinkResources`
aktiv. Aktuelle Version: **1.5 (versionCode 6)** — Versionshistorie siehe [CHANGELOG.md](CHANGELOG.md).
Verteilung ohne Store: APK direkt weitergeben und per `adb install -r` oder durch
Öffnen der Datei auf dem Gerät installieren.

### Reproducible Build

**Fernweh ist ein reproduzierbares Build-Projekt:** Gleicher getagter Commit +
gepinnte Toolchain => bit-identischer App-Inhalt (verifiziert, siehe unten).

**Was gepinnt ist (alles im Repo):**
- Gradle 9.9.4 über `gradle/wrapper/gradle-wrapper.properties`
- AGP 9.5.3 in `build.gradle.kts` (Kotlin-Version folgt daraus)
- Dependencies mit exakten Versionen in `app/build.gradle.kts`
- `compileSdk 37` + `compileSdkMinor 2`, `buildToolsVersion 37.0.0`
- `.gitattributes` erzwingt LF-Zeilenenden auf allen OS (kein CRLF-Drift)
- AGP pinnt ZIP-Zeitstempel (1981-01-01) und sortiert die Einträge

**Verifiziert** (Commits `88992f9`, `56d9c40` = v1.3, `472223a` = v1.4, `84192d4` = v1.5:
lokaler Build Windows/JDK 21 vs. GitHub-CI Ubuntu/JDK 17): alle ZIP-Einträge der
Release-APK — classes.dex, Ressourcen, Manifest, `META-INF/version-control-info.textproto`
mit der Commit-SHA — sind **bit-identical** (v1.3: 49/49, v1.4: 50/50, v1.5: 51/51
Einträge, Exit-Code 0). Einzige Ausnahme: der APK-Signing-Block (V2-Signatur) variiert
byte-weise; das Zertifikat ist identisch (gleicher Keystore), daher sind Updates
per Obtainium uneingeschränkt möglich.

**Release-Routine (bei jedem Tag `v*`):** Tag pushen → CI-Release-Asset warten →
lokalen Build aus Tag-Clone mit `scripts/compare_apks.ps1` gegen das Asset prüfen
→ Ergebnis hier dokumentieren.

**Voraussetzung:** immer aus einem **echten Git-Clone/Checkout** des getagten
Commits bauen. Achtung: ein `git worktree` genügt **nicht** — dort ist `.git` nur
eine Verweis-Datei, AGP findet kein Git und schreibt `NO_VALID_GIT_FOUND` statt
der SHA in `version-control-info.textproto` (einziger Inhalts-Unterschied).
Ohne Git-Kontext (Source-Export) steht dort `NO_SUPPORTED_VCS_FOUND`.

**Reproduzierbarkeit selbst prüfen:**

```powershell
# Tag klonen (nicht worktree!), Release-Asset von GitHub holen, lokal bauen, vergleichen
git clone --branch v1.4 --depth 1 https://github.com/susertux/fernweh.git /tmp/fernweh-v1.4
# local.properties + keystore.properties + keystore/ in den Clone kopieren (gitignored)
cd /tmp/fernweh-v1.4; .\gradlew.bat :app:assembleRelease
gh release download v1.4 --dir /tmp/ci --repo susertux/fernweh
pwsh scripts/compare_apks.ps1 app/build/outputs/apk/release/app-release.apk /tmp/ci/app-release.apk
# -> "inhalte bit-identical -> REPRODUZIERBAR" (Exit-Code 0)
```

`scripts/compare_apks.ps1` vergleicht zwei APKs pro ZIP-Eintrag (Name + SHA-256);
der Signing-Block ist kein ZIP-Eintrag und wird bewusst ausgenommen.

### Emulator (Beispiel Pixel 8 Pro)

```powershell
avdmanager create avd -n Pixel8Pro -k "system-images;android-37.0;google_apis_playstore;x86_64" -d pixel_8_pro --force
emulator -avd Pixel8Pro
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Nutzung

1. App **Fernweh** öffnen.
2. Reiseziel eingeben (z. B. „Mallorca 2027").
3. „Abflugdatum & -uhrzeit wählen" → Datum und Uhrzeit festlegen.
4. „Hintergrundbild wählen" → Foto aus der Galerie (Vorschau erscheint in der App).
5. „Speichern" → Widget aktualisiert sich sofort.
6. Widget platzieren: Homescreen lange drücken → „Widgets" → „Fernweh" → Vorschau
   auf den Homescreen ziehen.

## Technik

- **Stack**: Kotlin, Android Gradle Plugin 9.5.3 (Kotlin built-in, kein separates
  Kotlin-Gradle-Plugin), Gradle Wrapper 9.9.4
- **SDK-Level**: `minSdk 26`, `targetSdk 37`, `compileSdk 37` mit `compileSdkMinor 2`
- **applicationId**: `dev.susertux.fernweh` (umgestellt von `com.example.reisecountdown` —
  neue App-Identität: alte Installation deinstallieren, Widget + Reisen gehen verloren).
  Kotlin-`namespace`/Package bleibt `com.example.reisecountdown`
- **Widget**: `AppWidgetProvider` mit `RemoteViews` (`res/layout/widget_countdown.xml`),
  Provider-Info in `res/xml/widget_info.xml`
- **Aktualisierung**: `WidgetScheduler` — `setExactAndAllowWhileIdle` alle 30 s,
  Permission `SCHEDULE_EXACT_ALARM`, Fallback über
  `canScheduleExactAlarms()`; Neustart der Kette über `BOOT_COMPLETED`
- **Daten**: Reiseliste als JSON in SharedPreferences (`trips_json` in
  `reise_countdown.xml`, Modell: `Trip(id, name, departureMillis, hasImage,
  notifyDaysBefore)`); Migration des
  alten Einzel-Reise-Formats automatisch; Bild je Reise als JPEG (max. 1280 px) im
  internen Speicher (`files/trip_bg_<id>.jpg`); Widget-Bitmap wird auf max. 480 px
  skaliert (Binder-Transaktionslimit)
- **Erinnerung**: `TripNotifications` + `TripNotificationReceiver` — je Reise
  konfigurierbar (aus / am Abflugtag / 1–3 Tage / 1 Woche vorher, Spinner im
  Formular); exakter Alarm beim frühesten fälligen Trigger, neu aufgesetzt nach
  Änderungen, Neustart (`BOOT_COMPLETED`) und beim Posten; `POST_NOTIFICATIONS`
  wird ab Android 13 zur Laufzeit erfragt
- **Widget-Varianten**: `onAppWidgetOptionsChanged` — minWidth < 200 dp zeigt nur
  den Tages-Countdown (ohne Name/Datum/Bild), größere Widgets das volle Layout
- **Tests**: JUnit (`:app:testDebugUnitTest`) für Countdown-Zerlegung
  (`Countdown`), Reiseliste-Auswahl und JSON-(De)Serialisierung (`TripStorage`)
- **Netzwerk**: kein INTERNET-Permission, keine HTTP-Calls; zusätzlich
  `network_security_config.xml` mit `cleartextTrafficPermitted="false"` (Defense-in-Depth)
- **UI-Sprache**: Deutsch (`res/values/strings.xml`)

## Projektstruktur

```
Fernweh/
├── settings.gradle.kts / build.gradle.kts / gradle.properties / gradlew.bat
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/reisecountdown/
│       │   ├── MainActivity.kt               # Einstellungs-UI
│       │   ├── CountdownWidgetProvider.kt    # Widget-Rendering (RemoteViews)
│       │   ├── WidgetScheduler.kt            # 30-s-Alarm-Kette
│       │   └── TripStorage.kt                # SharedPreferences + Bild-Datei
│       └── res/
│           ├── layout/activity_main.xml      # App-UI
│           ├── layout/widget_countdown.xml   # Widget-Layout
│           ├── xml/widget_info.xml           # AppWidget-Provider-Info
│           ├── drawable/                     # Scrim, Default-Hintergrund, Icon
│           ├── mipmap-anydpi/ic_launcher.xml
│           └── values/strings.xml, colors.xml
```

## Roadmap / Offene Punkte

- ~~**applicationId umstellen** auf `dev.susertux.fernweh`~~ **erledigt** — applicationId
  gewechselt; `namespace`/Kotlin-Package bleiben bewusst `com.example.reisecountdown`
  (ProGuard-Keep-Regeln gelten unverändert). ACTION-Strings (`ACTION_TICK`, `ACTION_FIRE`)
  und die signature-Permission `dev.susertux.fernweh.permission.TICK` sind umbenannt.
  Vorgehen war: alte Installation **deinstallieren** (Widget + gespeicherte Reisen gehen
  verloren), Obtainium-Eintrag neu anlegen, dann als nächstes Release taggen.
- ~~**Keystore-Passwort stärken**~~ **erledigt** — frisches Keystore
  (`keystore/fernweh-release.jks`, RSA-4096, Alias `fernweh`, 100 Jahre gültig) mit
  neuem 40-stelligem Zufallspasswort erzeugt (Audit Punkt 6, `docs/AUDIT.md`). Passwort
  steht ausschließlich in `keystore.properties` (gitignored — nie committen!). Keystore
  + Passwort extern im Passwort-Manager sichern — ohne Keystore sind keine signierten
  Updates möglich!

Erledigt in v1.3: Abflug-Erinnerung (NotificationChannel, je Reise konfigurierbar),
Widget-Größen-Varianten (`onAppWidgetOptionsChanged`), Unit-Tests (Countdown + TripStorage).

## Bekannte Einschränkungen

- Das Widget aktualisiert alle 30 s — die Minutenanzeige kann daher bis zu 30 s
  „nachhängen".
- Exakte Alarme benötigen `SCHEDULE_EXACT_ALARM` (beim Sideloading automatisch
  gewährt); ohne Permission fällt der Scheduler auf `setAndAllowWhileIdle` zurück.

## Lizenz

**[PolyForm Noncommercial License 1.0.0](LICENSE)** (SPDX: `PolyForm-Noncommercial-1.0.0`) —
freie Nutzung, Veränderung und Weitergabe für **nicht-kommerzielle Zwecke**
(Private, Hobby, Forschung, Bildung, NGOs, Behörden). **Kommerzielle Nutzung ist
nicht erlaubt.** Hinweis: Damit ist das Projekt „source-available", nicht
OSI-„Open Source" (OSI-Lizenzen erlauben kommerzielle Nutzung per Definition).

---

*Dokumentation zuletzt aktualisiert: 2026-12-10*
*Letzte Änderungen: **v1.5 released + Reproducible Build verifiziert** (Tag-Clone `84192d4` vs. CI-Asset: 51/51 ZIP-Einträge bit-identical; applicationId `dev.susertux.fernweh`, targetSdk 37, neues Release-Keystore) · Zuvor: **v1.4 released + Reproducible Build verifiziert** (Tag-Clone `472223a` vs. CI-Asset: 50/50 ZIP-Einträge bit-identical; Release-Routine „Tag → CI → repro check → Doku" hier festgehalten) · Zuvor: **v1.4** — Network-Security-Config (`cleartextTrafficPermitted=false`, APK-Auditor-Finding `no_nsc` behoben; Disposition aller 3 APK-Auditor-Findings in `docs/AUDIT.md` §4) · Zuvor: **Reproducible Build v1.3 verifiziert** (lokaler Build aus Tag-Clone `56d9c40` vs. CI-Release-Asset: 49/49 ZIP-Einträge bit-identical; Worktree-Pitfall `NO_VALID_GIT_FOUND` dokumentiert) · Zuvor: **v1.3** — Abflug-Erinnerung (je Reise konfigurierbar, NotificationChannel, exakter Alarm, POST_NOTIFICATIONS), Widget-Größen-Varianten (klein: nur Tage, ohne Bild; Umschalten via `onAppWidgetOptionsChanged`), Unit-Tests für Countdown-Logik und TripStorage-JSON (`:app:testDebugUnitTest`) · Zuvor: Doku an Repo-Standard angeglichen (Lizenz-Sektion als letzte H2, Footer, AGENTS-Verweis) + Doku-Drift zu den Audit-Fixes behoben (`USE_EXACT_ALARM` entfernt, Widget-Bitmap 480 px, Bild je Reise `trip_bg_<id>.jpg`) · Zuvor: Security-/Code-Audit v1.2, Punkte 1–5 umgesetzt; v1.2 mit pro-Reise-Hintergrundbildern + „Neue Reise"-Formular; Reproducible-Build-Doku + `scripts/compare_apks.ps1`*
