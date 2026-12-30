# Fernweh — Entwicklerdokumentation

Technische Doku (Build, Release-Prozess, Architektur, Tests). Die User-Doku ist das
[README.md](../README.md) im Repo-Root; verbindliche Regeln für Agents/Sessions stehen in
[AGENTS.md](../AGENTS.md).

## Herkunft & KI-Transparenz

Fernweh entstand aus eigenem Bedarf (kein werbefreier Reise-Countdown verfügbar) und wurde
mit KI-Assistenz (Mistral Vibe) umgesetzt — alle KI-Ausgaben wurden vom Autor geprüft,
getestet und werden selbst gepflegt. Details siehe Abschnitt
[KI-Transparenz](../README.md#ki-transparenz) im README.

## Voraussetzungen

- JDK 17+ (getestet mit Temurin 21)
- Android SDK mit Platform `android-37.2` und Build-Tools `37.0.0`
  (Pfad in `local.properties` als `sdk.dir` eintragen, z. B.
  `sdk.dir=C:\Users\<user>\AppData\Local\Android\Sdk`). SDK-Pakete **ausschließlich über
  das `android` CLI** verwalten (`android sdk list` / `android sdk install` /
  `android sdk update`), niemals über pip — auch nicht das PyPI-Paket `sdkmanager`
  (fdroidserver-Deklaration). Details siehe [AGENTS.md](../AGENTS.md) „Umgebungs-Check“
- Gradle über den Wrapper (`gradlew.bat` / `gradlew`), keine lokale Gradle-Installation nötig

## Secret-Scans vor jedem Push

Unter WSL/Linux sind `gitleaks`, `trufflehog`, Python 3 und GNU `cp` erforderlich:

```bash
scripts/scan_secrets.sh
```

Das Skript prüft vier Bereiche: Working Tree und HEAD-History jeweils mit gitleaks und Trufflehog.
Für den Working Tree werden versionierte sowie neue, nicht ignorierte Dateien in einen temporären
Snapshot kopiert. `keystore.properties`, `keystore/`, `local.properties` und andere ignorierte
Dateien werden dadurch nicht gescannt. Für die History wird ein temporäres Repository mit genau dem
aktuellen HEAD erzeugt; andere Branches oder Tags werden nicht mitgescannt. Trufflehog läuft ohne
Online-Verifikation und mit `--fail-on-scan-errors`.

Reports liegen standardmäßig privat unter `.git/secret-scan-reports/` (Verzeichnis `0700`, Dateien
`0600`). Ausgegeben werden nur Exit-Codes und Trefferzahlen, keine Fundwerte. Ein alternativer
Report-Pfad kann als absoluter Pfad in `SCAN_REPORT_DIR` gesetzt werden.

`.gitleaks.toml` erweitert die gitleaks-Standardregeln (`[extend] useDefault = true`). Die einzige
Ausnahme ist der vollständige öffentliche SHA-256-Fingerprint des APK-Signierzertifikats; keine
Dateien, Commits oder gesamten Regeln werden ausgenommen.

CI und Release-Workflow installieren vor Build/Signing gitleaks **8.16.0** und Trufflehog
**3.101.0** über `scripts/install_secret_scanners.sh`. Die Linux-x86_64-Archive sind versionsgepinnt
und werden vor dem Entpacken gegen hinterlegte SHA-256-Hashes geprüft.

## Build-Absicherung und CodeQL

Die Constraints in `build.gradle.kts` (`buildscript/classpath`) und `app/build.gradle.kts`
(`androidLintTool`) setzen transitive AGP-/Kotlin-Abhängigkeiten auf gepatchte stabile Versionen.
AGP 9.5.3 ist dabei die neueste stabile AGP-Version; ein separates Kotlin-Plugin wird nicht
hinzugefügt. Die Constraints betreffen Build- und Lint-Classpaths, nicht den App-Runtime-Classpath. Nach jeder Änderung sind `buildEnvironment`,
Unit-Tests, Debug-/Release-Builds und Lint zu wiederholen; vor einem Release zusätzlich der
Reproducible Build.

`.github/dependabot.yml` aktiviert wöchentliche Version-Updates für Gradle und GitHub Actions.
Actions sind in den Workflows auf vollständige Commit-SHAs gepinnt; die Versions-Tags stehen als
Kommentar daneben. `semver` ist in der Release-CI auf Version und Integritätswert festgelegt.

`.github/workflows/codeql.yml` analysiert Actions ohne Build und Java/Kotlin mit
`build-mode: manual` sowie `:app:assembleDebug`. Vor der Aktivierung dieses Advanced Workflows
muss das GitHub-Default-Setup für CodeQL deaktiviert werden, damit keine doppelten Analysen
entstehen.

## Build & Installation (lokal)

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
aktiv. Ohne `keystore.properties` (z. B. auf F-Droid-Buildservern) wird unsigned gebaut.
Neuester stabiler Release: **v2.0.2**; Vorab-Versionen als Pre-Releases (`vX.Y-unstable.N`) —
Versionshistorie siehe [CHANGELOG.md](../CHANGELOG.md).

### Release-Schema (Tags auf `main`)

Ein Branch (`main`), **eine App**. Releases entstehen ausschließlich durch Tags auf `main`:

| Tag | Release | versionName | versionCode |
|---|---|---|---|
| `vX.Y` | GitHub **Release** (stable) | `X.Y` | Anzahl v*-Tags + 1 |
| `vX.Y-unstable.N` | GitHub **Pre-Release** | `X.Y-unstable.N` | Anzahl v*-Tags + 1 |

- Vor jedem Tag: `scripts/set_release_version.sh vX.Y[-unstable.N]` ausführen, die
  Versions-Literale (`releaseVersionCodeFallback`/`releaseVersionNameFallback` in
  `app/build.gradle.kts`) **committen** und den Tag auf DIESEN Commit setzen (Details in
  [AGENTS.md](../AGENTS.md) „Release-Routine“). So stimmen die Literale exakt mit der
  CI-Version überein und F-Droid kann sie per `UpdateCheckData`-Regex auslesen
  (`docs/store/fdroid/dev.susertux.fernweh.yml`).
- `release.yml` liest den Tag mit node-semver, setzt `versionCode = Anzahl v*-Tags + 1`
  und übergibt beides per `-PreleaseVersionName`/`-PreleaseVersionCode` an Gradle
  (CI bleibt authoritative; die Literale sind der Fallback für lokale Builds und F-Droid).
- Vor dem Build prüft `release.yml`, dass der Tag-Commit ein Vorfahre von `origin/main` ist.
  Der Job verwendet die Environment `release`; Required Reviewers können dort in GitHub eingerichtet
  werden. Keystore und Properties werden mit `umask 077` sowie Modi `0700`/`0600` geschrieben.
- `versionCode` ist automatisch monoton, weil ein Ruleset das Löschen/Umbenennen von `v*`-Tags sperrt.
- Obtainium: stable-App auf „latest release"; für Vorab-Tests `vX.Y-unstable.N`-Tag pushen
  und die App in Obtainium auf „pre-release" stellen.

### Reproducible Build

**Fernweh ist ein reproduzierbares Build-Projekt:** Gleicher getagter Commit +
gepinnte Toolchain => bit-identischer App-Inhalt (verifiziert, siehe unten).

**Was gepinnt ist (alles im Repo):**
- Gradle 9.9.4 über `gradle/wrapper/gradle-wrapper.properties`
- AGP 9.5.3 und gepatchte transitive Build-/Lint-Classpath-Versionen (inklusive Kotlin Gradle
  Plugin 2.4.21) in `build.gradle.kts` und `app/build.gradle.kts`
- Dependencies mit exakten Versionen in `app/build.gradle.kts`
- GitHub Actions auf vollständigen Commit-SHAs; `semver` 7.8.6 mit festem Integritätswert
- `compileSdk 37` + `compileSdkMinor 2`, `buildToolsVersion 37.0.0`
- `.gitattributes` erzwingt LF-Zeilenenden auf allen OS (kein CRLF-Drift)
- AGP pinnt ZIP-Zeitstempel (1981-01-01) und sortiert die Einträge
- AGP bettet die Git-Commit-SHA in `META-INF/version-control-info.textproto` ein —
  bei Builds desselben Tag-Commits (CI vs. lokaler Clone vs. F-Droid) therefore identisch;
  `git worktree` genügt nicht (AGP schreibt dort `NO_VALID_GIT_FOUND` statt der SHA)

**Verifiziert:** v1.3–v2.0 sowie v2.0.2, jeweils lokaler Build aus Tag-Clone vs. CI-Release-Asset,
alle ZIP-Einträge **bit-identical** (v1.9: 596/596, Tag-Clone `76eb6a8`, vc 28;
v1.9-unstable.18: 597/597, Tag-Clone `5fafd20`, vc 32; **v2.0: 597/597, Tag-Clone `d53d903`,
lokal gebaut mit `-PreleaseVersionName=2.0 -PreleaseVersionCode=33` wie in CI, vs. CI-Asset
vom Tag v2.0** — 2026-12-23; **v2.0.2: 597/597, Tag-Clone `ccd724a`, vc 35, vs. CI-Asset —
2026-12-29, ganze APK SHA-256 `d9543ea712d76e16764eb3f5b57d07751bad6127338064e45b7b99631857866e`
identisch**). Zusätzlich lokal im F-Droid-Sinne
bewiesen: signierter Tag-Clone-Build vs. fdroidserver-Rebuild (unsigned) am selben Commit —
597/597 ZIP-Einträge identisch. Details pro Release im [CHANGELOG.md](../CHANGELOG.md).
Einzige Ausnahme: der APK-Signing-Block (V2) variiert byte-weise; das Zertifikat ist
identisch (gleicher Keystore, SHA-256 siehe README), daher sind signierte Updates über die
Release-Assets uneingeschränkt möglich.

**Reproduzierbarkeit selbst prüfen:**

```powershell
# Tag klonen (nicht worktree!), Release-Asset von GitHub holen, lokal bauen, vergleichen
git clone --branch v1.9 --depth 1 https://github.com/susertux/fernweh.git /tmp/fernweh-v1.9
# local.properties + keystore.properties + keystore/ in den Clone kopieren (gitignored)
cd /tmp/fernweh-v1.9; .\gradlew.bat :app:assembleRelease
gh release download v1.9 --dir /tmp/ci --repo susertux/fernweh
pwsh scripts/compare_apks.ps1 app/build/outputs/apk/release/app-release.apk /tmp/ci/app-release.apk
# -> "inhalte bit-identical -> REPRODUZIERBAR" (Exit-Code 0)
```

`scripts/compare_apks.ps1` (Windows) bzw. `scripts/compare_apks.sh` (WSL/Linux,
`unzip` + `sha256sum`) vergleichen zwei APKs pro ZIP-Eintrag (Name + SHA-256);
der Signing-Block ist kein ZIP-Eintrag und wird bewusst ausgenommen.

### F-Droid

Zwei Wege, beide aktiv:

- **Eigenes Repo (live seit 2026-12-23)**: `https://fdroid.haustein.cc/repo` —
  Repo `susertux/fernweh-fdroid` (Cloudflare Pages, Git-Integration, Output `public/`).
  Publish pro Release: dort `scripts/publish.sh` laufen lassen, dann committen + pushen
  (Pages deployed automatisch). Metadaten zieht das Skript frisch aus diesem Repo
  (`docs/store/fdroid/` + `fastlane/`). Repo-Signing-Key: `~/.fernweh-fdroid/` (extern gesichert).
- **Hauptrepo**: MR [fdroiddata !63810](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/63810)
  fix-fertig auf Fork-Branch `dev.susertux.fernweh` (HEAD `5bba3975`), geschlossen wegen
  Policy Quality Punkt 6 (6 Monate öffentliche Entwicklung → frühestens **2027-06-08**).
  Lokale Verifikation (fdroidserver 2.4.2): `fdroid lint` clean, `checkupdates` per
  `UpdateCheckData`-Regex, `fdroid build` + Rebuild bit-identical (`Binaries:` +
  `AllowedAPKSigningKeys`). Status + Historie: [`store/fdroid/README.md`](store/fdroid/README.md).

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

## Technik

- **Stack**: Kotlin, Android Gradle Plugin 9.5.3 (Kotlin built-in, kein separates Plugin in
  `plugins`), Gradle Wrapper 9.9.4; Kotlin Gradle Plugin 2.4.21 als Build-Classpath-Constraint
- **SDK-Level**: `minSdk 26`, `targetSdk 37`, `compileSdk 37` mit `compileSdkMinor 2`
- **applicationId / namespace**: `dev.susertux.fernweh` (applicationId umgestellt von
  `com.example.reisecountdown` in v1.5 — neue App-Identität; namespace/package seit Dez 2026
  ebenfalls `dev.susertux.fernweh`, Refactor für saubere F-Droid-Einreichung.
  Achtung: Widget-ComponentNames ändern sich dadurch — bestehende Widgets müssen nach dem
  Update einmal neu platziert werden; App-Daten/Reisen bleiben erhalten)
- **Widget**: `AppWidgetProvider` mit `RemoteViews` (`res/layout/widget_countdown.xml`),
  Provider-Info in `res/xml/widget_info.xml` + `widget_info_list.xml` (Listen-Widget)
- **Aktualisierung**: `WidgetScheduler` — `setExactAndAllowWhileIdle` alle 30 s,
  Permission `SCHEDULE_EXACT_ALARM`, Fallback über `canScheduleExactAlarms()`;
  Neustart der Kette über `BOOT_COMPLETED`
- **Daten**: Reiseliste als JSON in SharedPreferences (`trips_json` in
  `reise_countdown.xml`, Modell: `Trip(id, name, departureMillis, hasImage,
  returnMillis, notifyDaysBefore, countryCode)`); Migration des alten Einzel-Reise-Formats
  automatisch; Bild je Reise als JPEG (max. 1280 px) im internen Speicher
  (`files/trip_bg_<id>.jpg`). Neue Bilder werden zunächst als Pending-Datei staged und erst
  beim Speichern committed; beim Löschen liegt ein Undo-Backup vor. Widget-, Preview- und
  Thumbnail-Bitmaps werden boundsbasiert auf 480/1024/96 px skaliert.
- **Erinnerung**: `TripNotifications` + `TripNotificationReceiver` — je Reise
  konfigurierbar (aus / am Abflugtag / 1–3 Tage / 1 Woche vorher, Spinner im
  Formular); alle zukünftigen Trigger pro Reise werden als Alarme geplant (exakt, soweit
  die Berechtigung vorliegt) und alte Fire-/Snooze-Alarme vor dem Neuplanen entfernt.
  Snooze-Button und Snooze-Alarm verwenden
  getrennte Actions, PendingIntents eindeutige Data-URIs und Notifications eindeutige Tags.
  Neu aufgesetzt nach Änderungen, Neustart (`BOOT_COMPLETED`) und beim Posten;
  `POST_NOTIFICATIONS` wird ab Android 13 zur Laufzeit erfragt
- **Widget-Varianten**: `onAppWidgetOptionsChanged` — minWidth < 200 dp zeigt nur
  den Countdown (unter 24 h als HH:MM, sonst nur Tage; ohne Name/Datum/Bild), größere
  Widgets das volle Layout
- **Tests**: JUnit/Robolectric (`:app:testDebugUnitTest`) für Countdown-/Textformate,
  Reiseliste/JSON und Demo-Migration, Alarme/Widgets, Activity-/Import-Sicherheit,
  Bildskalierung/-transaktionen sowie Formular-Recreation und Länderressourcen
- **Netzwerk**: kein INTERNET-Permission, keine HTTP-Calls; zusätzlich
  `network_security_config.xml` mit `cleartextTrafficPermitted="false"` (Defense-in-Depth)
- **UI-Sprache**: Deutsch (`res/values/strings.xml`)
- **Sicherheit**: Security-Audit mit Disposition in [AUDIT.md](AUDIT.md)

## Projektstruktur

```
Fernweh/
├── settings.gradle.kts / build.gradle.kts / gradle.properties / gradlew.bat
├── .github/workflows/release.yml   # CI: signiertes Release-APK + AAB bei Tag v*
├── app/
│   ├── build.gradle.kts
│   └── src/main/ + src/test/       # Kotlin-Quellen + Unit-Tests
│       └── java/dev/susertux/fernweh/
│           ├── MainActivity.kt               # Einstellungs-UI
│           ├── CountdownWidgetProvider.kt    # Widget-Rendering (RemoteViews)
│           ├── TripListWidgetProvider.kt     # Listen-Widget
│           ├── WidgetScheduler.kt            # 30-s-Alarm-Kette
│           └── TripStorage.kt                # SharedPreferences + Bild-Datei
├── docs/DEVELOPMENT.md             # diese Doku
├── docs/AUDIT.md                   # Security-Audit + Disposition
├── docs/privacy.md                 # Datenschutzerklärung
├── docs/store/fdroid/             # F-Droid-Metadaten + Status (Haupt-MR + eigenes Repo) + play.md (verworfen)
├── scripts/compare_apks.ps1        # Reproducible-Build-Vergleich (Windows/pwsh)
├── scripts/compare_apks.sh         # … (WSL/Linux)
├── scripts/set_release_version.sh # Versions-Literale vor dem Tag setzen
├── CHANGELOG.md / AGENTS.md / LICENSE (Apache-2.0) / SECURITY.md / CONTRIBUTING.md
```

## Roadmap / Offene Punkte

- **Rundreise-/Kreuzfahrt-tauglich (Zwischenziele)**: pro Reise eine Liste von
  Zwischenzielen mit Datum/Uhrzeit (z. B. Kreuzfahrt: Anreise, Einschiffung,
  Landgänge, Ausschiffung, Rückflug). Widget zeigt dann das nächste
  Zwischenziel statt nur „Abflug“ — Countdown/Count-Up je Zwischenstopp.
- **Verteilung — FOSS-only**: kein Google Play; **GitHub Releases + Obtainium +
  eigenes F-Droid-Repo** (`fdroid.haustein.cc/repo`).
  CI baut zusätzlich das **AAB** (`app-release.aab`) als Release-Asset mit.
- **F-Droid-Hauptrepo**: MR !63810 fix-fertig, Re-Open frühestens 2027-06-08
  (Quality Punkt 6) — siehe `docs/store/fdroid/README.md`.
- Release-Schema, Versionshistorie und alle „Erledigt“-Details siehe [CHANGELOG.md](../CHANGELOG.md).
