<p align="center">
  <a href="https://github.com/susertux/fernweh"><img src="assets/fernweh-banner.svg" alt="Fernweh" width="560"></a>
</p>

# Fernweh — Reise-Countdown fürs Home-Screen-Widget

Android-App (Kotlin) mit Home-Screen-Widget, das den Countdown bis zur nächsten Reise anzeigt
(„Noch X Tage · HH:MM") — inklusive Abflugzeit und Hintergrundbild des Reiseziels.
100 % lokal: kein INTERNET-Permission, kein Tracking. [MIT-Lizenz](LICENSE).

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/github/license/susertux/fernweh?label=MIT&color=orange" alt="MIT"></a>&nbsp;
  <a href="https://github.com/susertux/fernweh/releases/latest"><img src="https://img.shields.io/github/v/release/susertux/fernweh?label=Release&color=blue" alt="Release"></a>&nbsp;
  <a href="https://github.com/susertux/fernweh/releases/latest"><img src="https://img.shields.io/github/downloads/susertux/fernweh/total?label=APK&color=brightgreen" alt="APK Downloads"></a>
</p>

<p align="center">
  <a href="https://github.com/susertux/fernweh/releases/latest"><img src="assets/github-release-badge.svg" alt="Download from GitHub Releases" height="80"></a>&nbsp;&nbsp;
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/susertux/fernweh"><img src="assets/obtainium-badge.png" alt="Get it with Obtainium" height="80"></a>
</p>

Signing-Zertifikat der Release-APKs (verify mit `apksigner verify --print-certs`):
`SHA-256: 221ccf45f1f12cce90167b6da759b8d43c31ee2e6ac6d710963d7242cce54e51`

<p align="center">
  <img src="assets/store/screenshots/phone/01-list.png" width="176" alt="Reiseliste">&nbsp;
  <img src="assets/store/screenshots/phone/02-form.png" width="176" alt="Neue Reise">&nbsp;
  <img src="assets/store/screenshots/phone/03-form-filled.png" width="176" alt="Formular ausgefüllt">&nbsp;
  <img src="assets/store/screenshots/phone/04-datepicker.png" width="176" alt="Datumsauswahl">&nbsp;
  <img src="assets/store/screenshots/phone/05-restart.png" width="176" alt="Nach Neustart">
</p>

<p align="center">
  <img src="assets/store/screenshots/tablet/01-list.png" width="620" alt="Fernweh auf 10\"-Tablet (Android 17)">
</p>

## Download & Installation

- **APK direkt**: signierte `app-release.apk` unter [Releases](https://github.com/susertux/fernweh/releases/latest)
  herunterladen — installieren per `adb install -r` oder durch Öffnen der Datei auf dem Gerät.
- **Automatische Updates mit [Obtainium](https://github.com/ImranR98/Obtainium)**: der Button oben
  (HTTPS-Redirect auf `obtainium://add/https://github.com/susertux/fernweh`; auf dem Handy mit installiertem
  Obtainium öffnet sich direkt „App hinzufügen", sonst landet man bei „Obtainium installieren") fügt dieses
  Repo in Obtainium hinzu — neue Releases werden automatisch erkannt und installiert. Direkter Deep-Link
  zum Kopieren: `obtainium://add/https://github.com/susertux/fernweh`
- **Updates über Obtainium nur mit demselben Signatur-Keystore** (Keystore extern sichern — ohne ihn
  sind keine signierten Updates möglich): Wechselt die Signatur, muss die App deinstalliert werden und
  Reisen/Widget gehen verloren. `versionCode` steigt automatisch mit jedem Tag (Release-Schema unten),
  sonst meldet Obtainium kein Update. **Nie eine Debug-APK über die Obtainium-Installation spielen** —
  andere Signatur, `adb install -r` schlägt fehl bzw. erzwingt Deinstallation (Datenverlust).
- **Verteilung ausschließlich FOSS**: GitHub Releases + Obtainium — kein Google Play.
- Bei sehr alten Versionen (vor v1.5) einmalig deinstallieren und neu einrichten — Details siehe [CHANGELOG.md](CHANGELOG.md).

Verbindliche Regeln für Agents/Sessions: [AGENTS.md](AGENTS.md).

## Funktionen

- **Mehrere Reisen verwalten**: Reiseliste in der App; über den Button
  **„+ Neue Reise"** klappt das Formular zum Anlegen auf (Bearbeiten durch
  Antippen einer Reise, „Abbrechen" ohne Speichern).
  Das Widget wählt automatisch die **nächste anstehende Reise** — oder beim Platzieren
  im Config-Dialog eine **feste Reise pro Widget** (mehrere Widgets = mehrere Reisen).
- **Home-Screen-Widget** (4x2 Zellen, skalierbar): zeigt Reiseziel, Countdown
  („Noch X Tage · HH:MM") und Abflugzeitpunkt ("Abflug: dd.MM.yyyy, HH:mm").
- **Pro Reise eigenes Hintergrundbild**: Foto pro Reise aus der Galerie als
  Widget-Hintergrund der jeweiligen Reise (mit dunklem Scrim für lesbaren Text).
  Ohne Bild: blauer Verlauf.
- **Einstellungs-App**: Reiseziel-Name, Abflugdatum/-uhrzeit (DatePicker + TimePicker),
  optional **Rückflugdatum**, Hintergrundbild wählen, speichern. Tippen auf das Widget
  öffnet die App.
- **Live-Update**: alle 30 s über eine kettengesetzte `AlarmManager`-Alarmkette
  (minutengenaue Anzeige), neu gestartet nach Geräte-Neustart (`BOOT_COMPLETED`).
- **Zustände**: keine Reise konfiguriert → Hinweis „In der App einrichten";
  Abflug erreicht → „Los geht's!“ (erste 24 h), danach Count-Up „Seit X Tagen unterwegs“;
  mit Rückflugdatum: vor Ort Countdown bis Rückflug („Rückflug: dd.MM.yyyy, HH:mm“),
  danach „Seit X Tagen zurück“.

## Screenshots

Screenshots oben in der Bildreihe (Phone, Android 17, echtes Gerät; Demo-Reise
„Mallorca 2099" mit Flaggen-Hintergrund) — alle 10 Shots (Phone + Tablet) in
`assets/store/screenshots/phone/` und `.../tablet/`.

**Demo-Reise:** Direkt nach der Installation ist „Mallorca 2099" angelegt
(Abflug 01.05.2099, 07:00 Uhr; Rückflug 08.05.2099, 18:00 Uhr; Erinnerung 3 Tage vorher; Hintergrund = Mallorca-Flagge).
Einfach löschen oder bearbeiten — sie wird nur einmalig angelegt.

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

# Auf Gerät installieren (per adb verbundenes echtes Gerät, siehe „Test am echten Gerät“) —
# Debug-APK nur auf einem separaten Testgerät; auf dem Obtainium-Gerät nur signierte Release-APKs
# (gleiche Signatur wie die installierte Version, sonst Datenverlust)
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
aktiv. Neuester stabiler Release: **v1.8**; Vorab-Versionen als Pre-Releases (`v1.9-unstable.*`) —
Versionshistorie siehe [CHANGELOG.md](CHANGELOG.md).
Verteilung: FOSS-only (GitHub Releases + Obtainium); Sideload per `adb install -r`
oder durch Öffnen der APK auf dem Gerät.

### Release-Schema (Tags auf `main`)

Ein Branch (`main`), **eine App**. Releases entstehen ausschließlich durch Tags auf `main`:

| Tag | Release | versionName | versionCode |
|---|---|---|---|
| `vX.Y` | GitHub **Release** (stable) | `X.Y` | Anzahl v*-Tags + 1 |
| `vX.Y-unstable.N` | GitHub **Pre-Release** | `X.Y-unstable.N` | Anzahl v*-Tags + 1 |

- `versionName`/`versionCode` werden **nicht manuell gepflegt**: `release.yml` liest den Tag mit
  node-semver und leitet `versionCode = Anzahl v*-Tags + 1` ab (über `-PreleaseVersionName`/`-PreleaseVersionCode`
  an Gradle). In `app/build.gradle.kts` steht nur der lokale Fallback für Debug-Builds.
- `versionCode` ist automatisch monoton, weil ein Ruleset das Löschen/Umbenennen von `v*`-Tags sperrt.
- Obtainium: stable-App auf „latest release"; für Vorab-Tests `vX.Y-unstable.N`-Tag pushen
  und die App in Obtainium auf „pre-release" stellen.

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

**Verifiziert** (v1.3–v1.9-unstable.18, jeweils lokaler Build aus Tag-Clone vs. CI-Release-Asset):
alle ZIP-Einträge der Release-APK sind **bit-identical** — v1.9: 596/596 Einträge
(Tag-Clone `76eb6a8`, lokal gebaut mit `-PreleaseVersionName=1.9 -PreleaseVersionCode=28`
wie in CI), v1.9-unstable.18: 597/597 Einträge (Tag-Clone `5fafd20`, lokal gebaut mit
`-PreleaseVersionName=1.9-unstable.18 -PreleaseVersionCode=32` wie in CI).
Details pro Release im [CHANGELOG.md](CHANGELOG.md). Einzige Ausnahme:
der APK-Signing-Block (V2) variiert byte-weise; das Zertifikat ist identisch
(gleicher Keystore), daher sind signierte Updates über die Release-Assets
uneingeschränkt möglich.

**Release-Routine (bei jedem Tag `v*`):** vor dem Tag Unit-Tests (`:app:testDebugUnitTest`)
grün **und** manueller Widget-Check am echten Gerät mit der **signierten Release-APK** →
Tag pushen → CI-Release-Asset abwarten → lokalen Build aus einem echten Tag-Clone mit
`scripts/compare_apks.ps1` bzw. `scripts/compare_apks.sh` gegen das Asset prüfen.
(Achtung: `git worktree` genügt nicht — dort schreibt AGP `NO_VALID_GIT_FOUND` statt der Commit-SHA.)

**Reproduzierbarkeit selbst prüfen:**

```powershell
# Tag klonen (nicht worktree!), Release-Asset von GitHub holen, lokal bauen, vergleichen
git clone --branch v1.6 --depth 1 https://github.com/susertux/fernweh.git /tmp/fernweh-v1.6
# local.properties + keystore.properties + keystore/ in den Clone kopieren (gitignored)
cd /tmp/fernweh-v1.6; .\gradlew.bat :app:assembleRelease
gh release download v1.6 --dir /tmp/ci --repo susertux/fernweh
pwsh scripts/compare_apks.ps1 app/build/outputs/apk/release/app-release.apk /tmp/ci/app-release.apk
# -> "inhalte bit-identical -> REPRODUZIERBAR" (Exit-Code 0)
```

`scripts/compare_apks.ps1` (Windows) bzw. `scripts/compare_apks.sh` (WSL/Linux,
`unzip` + `sha256sum`) vergleichen zwei APKs pro ZIP-Eintrag (Name + SHA-256);
der Signing-Block ist kein ZIP-Eintrag und wird bewusst ausgenommen.

### Test am echten Gerät (adb)

Manuelle Widget-Tests laufen auf einem **echten Gerät** (USB-Debugging oder WLAN-adb,
per `adb` erreichbar).

```powershell
adb devices                                            # echtes Gerät muss gelistet sein
adb install -r app\build\outputs\apk\release\app-release.apk   # signiert, gleicher Keystore wie Obtainium-Installation
# App öffnen, Reise(n) anlegen (inkl. optionalem Rückflug), Widget platzieren
# (long-press → Widgets → „Fernweh“ → Config-Dialog: feste Reise pro Widget wählbar),
# Countdown / Rückflug-Countdown / Count-Up per Screenshot prüfen
adb shell run-as dev.susertux.fernweh cat shared_prefs/reise_countdown.xml   # Debug: gespeicherte Reisen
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
  returnMillis, notifyDaysBefore)`); Migration des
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
├── .github/workflows/release.yml   # CI: signiertes Release-APK bei Tag v*
├── app/
│   ├── build.gradle.kts
│   └── src/main/ + src/test/       # Kotlin-Quellen + Unit-Tests
│       └── java/com/example/reisecountdown/
│           ├── MainActivity.kt               # Einstellungs-UI
│           ├── CountdownWidgetProvider.kt    # Widget-Rendering (RemoteViews)
│           ├── WidgetScheduler.kt            # 30-s-Alarm-Kette
│           └── TripStorage.kt                # SharedPreferences + Bild-Datei
├── docs/AUDIT.md                   # Security-Audit + Disposition
├── docs/privacy.md                 # Datenschutzerklärung
├── scripts/compare_apks.ps1        # Reproducible-Build-Vergleich (Windows/pwsh)
├── scripts/compare_apks.sh         # … (WSL/Linux)
├── CHANGELOG.md / LICENSE (MIT) / SECURITY.md / CONTRIBUTING.md
```

## Roadmap / Offene Punkte

- **Rundreise-/Kreuzfahrt-tauglich (Zwischenziele)**: pro Reise eine Liste von
  Zwischenzielen mit Datum/Uhrzeit (z. B. Kreuzfahrt: Anreise, Einschiffung,
  Landgänge, Ausschiffung, Rückflug). Widget zeigt dann das nächste
  Zwischenziel statt nur „Abflug“ — Countdown/Count-Up je Zwischenstopp.
- **Verteilung — FOSS-only (Endstand)**: kein Google Play; **GitHub Releases + Obtainium**.
  CI baut zusätzlich das **AAB** (`app-release.aab`) als Release-Asset mit.
- Release-Schema, Versionshistorie und alle „Erledigt“-Details siehe [CHANGELOG.md](CHANGELOG.md).

## KI-Transparenz

Diese App wurde **mit Unterstützung eines KI-Tools entwickelt** (Mistral Vibe) — Code,
Doku und Build-Automatisierung wurden KI-gestützt erstellt. Alle KI-Ausgaben wurden
vom menschlichen Entwickler geprüft, bearbeitet und getestet (Unit-Tests, Lint, manuelle Läufe auf
echtem Gerät (Phone + Tablet), Reproducible-Build-Checks).

## Datenschutz

Datenschutzerklärung: [docs/privacy.md](docs/privacy.md) — die App erhebt keine Daten
(kein INTERNET-Permission, alles lokal). Öffentliche URL der Datenschutzerklärung:
`https://github.com/susertux/fernweh/blob/main/docs/privacy.md`

## Bekannte Einschränkungen

- Das Widget aktualisiert alle 30 s — die Minutenanzeige kann daher bis zu 30 s
  „nachhängen".
- Exakte Alarme benötigen `SCHEDULE_EXACT_ALARM` (beim Sideloading automatisch
  gewährt); ohne Permission fällt der Scheduler auf `setAndAllowWhileIdle` zurück.

## Lizenz

**[MIT License](LICENSE)** (SPDX: `MIT`) — OSI-approoved FOSS-Lizenz: freie Nutzung,
Veränderung und Weitergabe, auch kommerziell, ohne Gewährleistung. (Zuvor
PolyForm-Noncommercial-1.0.0; Lizenzwechsel für public repo + Store-Einreichungen,
die nur FOSS-Lizenzen akzeptieren.)

### Bildquellen (Länderflaggen)

Die Flaggen in `app/src/main/assets/flags/` stammen von
[flagcdn.com](https://flagcdn.com/) (Format `w320/<code>.png`), die Bilder
basieren auf [Wikimedia Commons](https://commons.wikimedia.org/) und sind
**Public Domain** — freie Nutzung auch kommerziell, ohne Attribution.
Abgedeckt sind alle 249 ISO-3166-1-Länder plus die flagcdn-Sonderfälle
Kosovo (`xk`) und die vier UK-Länder (`gb-eng`, `gb-nir`, `gb-sct`, `gb-wls`).
Dazu die „Other flags“ (Organisationen/Regionen) aus
[lipis/flag-icons](https://flagicons.lipis.dev/) (MIT-Lizenz, SVGs via jsDelivr,
lokal nach PNG 320×240 konvertiert): EU (`eu`), UN (`un`), NATO, Arabische Liga,
ASEAN, Afrikanische Union, EAC, CEFTA sowie **alle ~266 Regionen von
[nationalflaggen.de](https://www.nationalflaggen.de/flaggen/regionen)** (Spanien
mit ISO-Codes `es-*`, alle übrigen als `nf-<slug>`: Bundesländer, US-Bundesstaaten,
Provinzen u. a.; Bilder als JPEG von nationalflaggen.de).
flagcdn.com bittet um einen Backlink auf [flagpedia.net](https://flagpedia.net/).

---

*Dokumentation zuletzt aktualisiert: 2026-12-13*
*Versionshistorie und Release-Details: [CHANGELOG.md](CHANGELOG.md)*
