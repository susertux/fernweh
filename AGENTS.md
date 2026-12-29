# AGENTS.md — Fernweh (Reise-Countdown-Widget)

Anweisungen für Agents, die an diesem Projekt arbeiten.

## Projekt

Android-App „Fernweh": Home-Screen-Widget mit Countdown bis zur nächsten Reise
(Tage + HH:MM) und Hintergrundbild des Reiseziels. UI auf Deutsch. Single-Module-
Gradle-Projekt, Kotlin, AGP 9.5.3 (Kotlin ist seit AGP 9 built-in — das Plugin
`org.jetbrains.kotlin.android` **nicht** wieder hinzufügen, der Build schlägt sonst
fehl).

## Wichtige Build-/Test-Kommandos

```powershell
# Windows (PowerShell), Projektroot ist dieses Verzeichnis (Fernweh/)
.\gradlew.bat :app:assembleDebug                 # baut app/build/outputs/apk/debug/app-debug.apk
.\gradlew.bat :app:assembleRelease               # signiertes Release-APK zum Teilen (Keystore nötig, s. u.)
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

```bash
# WSL/Linux, Projektroot ist dieses Verzeichnis (~/fernweh)
./gradlew :app:assembleDebug                   # baut app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease                 # signiertes Release-APK zum Teilen (Keystore nötig, s. u.)
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Kein Play-Store-Release — Verteilung: GitHub Releases (Sideload) + Obtainium +
eigenes F-Droid-Repo `https://fdroid.haustein.cc/repo` (Repo `susertux/fernweh-fdroid`, s. u.).

- Release-Signing liest `keystore.properties` (gitignored!) + `keystore/*.jks`
  (gitignored). Für eigene Releases eigenes Keystore via keytool anlegen und die
  Properties anpassen. Ohne keystore.properties schlägt `assembleRelease` fehl.
- Version: produktiv aus dem Git-Tag (s. Release-Schema); in `app/build.gradle.kts` steht nur
  noch der lokale Fallback für Debug-Builds (`releaseVersionCode`/`releaseVersionName` per `-P` überschreibbar).

- JDK 17+ nötig (21 vorhanden). Android SDK via `local.properties` (`sdk.dir`),
  Platform `android-37.2` + Build-Tools `37.0.0` müssen installiert sein.
- Version-Pins nicht „einfach so" ändern: AGP in `build.gradle.kts` (9.5.3),
  `compileSdk = 37` + `compileSdkMinor = 2` + `buildToolsVersion = "37.0.0"` in
  `app/build.gradle.kts`.
- Die Security-Constraints in `build.gradle.kts` (`buildscript/classpath`) und
  `app/build.gradle.kts` (`androidLintTool`) pinnen transitive AGP-/Kotlin-Abhängigkeiten.
  Nicht entfernen oder Versionen ändern, ohne `buildEnvironment`,
  Unit-Tests, Debug-/Release-Builds und Lint zu wiederholen; vor einem Release zusätzlich den
  Reproducible Build prüfen. Die Constraints betreffen nicht den App-Runtime-Classpath.
- `.github/workflows/codeql.yml` nutzt für Java/Kotlin `build-mode: manual` mit
  `:app:assembleDebug`. Das GitHub-Default-Setup für CodeQL nicht parallel aktiviert lassen;
  vor dem Push des Advanced Workflows deaktivieren.
- Unit-Tests vorhanden: `.\gradlew.bat :app:testDebugUnitTest` (Windows) bzw.
  `./gradlew :app:testDebugUnitTest` (WSL/Linux) — Countdown-Logik,
  TripStorage-JSON. Änderungen am Widget-Verhalten zusätzlich manuell auf einem
  **echten Gerät** per adb prüfen (siehe „Test am echten Gerät" unten).
- **Secret-Scans vor jedem Push und Release:** `scripts/scan_secrets.sh` ausführen. Es prüft den
  Working Tree (versionierte und nicht ignorierte neue Dateien) sowie die HEAD-History mit gitleaks
  und Trufflehog. Ignorierte Signing-Dateien werden nicht in den Working-Tree-Snapshot kopiert.
  Private Reports liegen unter `.git/secret-scan-reports/` (Verzeichnis `0700`, Dateien `0600`);
  ausgegeben werden nur Exit-Codes und Trefferzahlen. CI installiert gepinnte Scanner über
  `scripts/install_secret_scanners.sh` und prüft vor Build/Signing. `.gitleaks.toml` erweitert die
  Standardregeln; ausgenommen ist nur der vollständige öffentliche APK-Zertifikats-Fingerprint.
- **Release-Schema (vereinfacht, seit Dez 2026):** ein Branch `main`, Releases ausschließlich über Tags.
  - Tag `vX.Y` auf `main` pushen → CI baut signiertes Release (APK + AAB).
  - Tag `vX.Y-unstable.N` pushen → **Pre-Release** (`prerelease=true`; node-semver erkennt das Präfix).
  - `versionName`/`versionCode` werden **nicht mehr manuell gepflegt**: `release.yml` liest den Tag
    mit node-semver, setzt `versionName = X.Y[-unstable.N]` und `versionCode = Anzahl v*-Tags + 1`
    (Ruleset schützt `v*`-Tags vor Löschen → automatisch monoton; Historie: v1.1=2 … v1.6=7,
    v1.7-unstable.1–3 = 8–10, `v1.7` = 11, `v1.8-unstable.1` = 12, `v1.8` = 13) und übergibt beides per
    `-PreleaseVersionName`/`-PreleaseVersionCode` an Gradle.
  - `release.yml` prüft vor dem Build, dass der Tag-Commit ein Vorfahre von `origin/main` ist,
    und verwendet die Environment `release`. Required Reviewers können in dieser GitHub-Environment
    eingerichtet werden; externe Schutzänderungen benötigen eine ausdrückliche Freigabe.
  - GitHub-seitig: `main` geschützt (PR + Status-Check `build` aus `.github/workflows/ci.yml`,
    kein Force-Push); Ruleset schützt `v*`-Tags vor Löschen/Umbenennen. Der ehemalige
    `unstable`-Branch wurde auf GitHub gelöscht — Releases laufen nur noch über Tags auf `main`.
- **Release-Routine bei jedem Tag `v*`:** vor dem Tag zuerst `scripts/set_release_version.sh vX.Y[-unstable.N]`
  ausführen, die Versions-Literale (`releaseVersionCodeFallback`/`releaseVersionNameFallback` in
  `app/build.gradle.kts`) **committen** und den Tag auf DIESEN Commit setzen — so stimmen die Literale
  exakt mit der CI-Version überein und F-Droid kann sie per `UpdateCheckData`-Regex auslesen
  (`docs/store/fdroid/dev.susertux.fernweh.yml`). Dann `:app:testDebugUnitTest` grün **und**
  manueller Widget-Check am echten Gerät — mit der **signierten Release-APK** (`assembleRelease`,
  Keystore nötig), nie mit der Debug-APK: die Obtainium-Installation ist release-signiert, ein
  Signatur-Wechsel erzwingt Deinstallation (Reisen/Widget-Daten weg). Debug-APK nur auf einem
  separaten Testgerät. (adb install, Widget platzieren inkl. Config-Dialog, Countdown/
  Rückflug/Count-Up per Screenshot prüfen) → Tag pushen →
  CI-Release-Asset abwarten →
  Reproducible Build prüfen (echter Tag-Clone, nicht Worktree! lokaler
  `:app:assembleRelease`-Build vs. CI-Asset via `scripts/compare_apks.ps1` (Windows/pwsh)
  bzw. `scripts/compare_apks.sh` (WSL/Linux), erwartet: bit-identical) → Ergebnis in
  docs/DEVELOPMENT.md „Reproducible Build" dokumentieren
  (Verifiziert-Liste + Footer).
- **F-Droid bei grünem Release:** Sind Release-CI, Checks und Reproducible-Build grün, die
  Metadaten mit `fdroid lint` und `fdroid checkupdates` prüfen, danach im eigenen Repo
  `susertux/fernweh-fdroid` `scripts/publish.sh` ausführen sowie `public/` committen und pushen.
  Dafür ist **keine separate Freigabe erforderlich** (Nutzerentscheidung 2026-12-29).
- **GitHub-Cleanup (regelmäßig, z. B. nach jedem stable Release):** alte Pre-Release-Einträge
  löschen (`gh release delete vX.Y-unstable.N --yes`, nur den neuesten behalten) und alte
  Workflow-Runs aufräumen (`gh api repos/susertux/fernweh/actions/runs` → alle bis auf die
  letzten ~10 per `DELETE .../actions/runs/<id>`). **Tags nie löschen** (Ruleset schützt sie;
  `versionCode` zählt sie). Releases: stable v1.1…latest + neuestes unstable behalten.

## Umgebungs-Check (regelmäßig durchführen, nur stable)

Die Entwicklungsumgebung regelmäßig (z. B. monatlich, siehe Agent-Schedule) auf
**aktuelle stabile** Versionen prüfen und bei Bedarf aktualisieren:

- JDK (neueste 21 LTS), Gradle Wrapper gegen `https://services.gradle.org/versions/current`
- AGP: neueste **stable** laut Google Maven
  (`https://dl.google.com/dl/android/maven2/com/android/application/com.android.application.gradle.plugin/maven-metadata.xml`)
  — alpha/beta/rc zählen NICHT als stable (Stand Dez. 2026: 9.5.3 stable, 9.6.0 nur alpha08)
- SDK-Komponenten: **ausschließlich** über das **`android` CLI** verwalten
  (`android sdk list [--all] [pattern]`, `android sdk install <pkg>[@<version>]`,
  `android sdk update`) — `sdkmanager` hängt lokal am Lizenzprompt. **Niemals per pip**
  installieren oder aktualisieren, auch nicht das PyPI-Paket `sdkmanager`, das fdroidserver
  als Dependency deklariert: fdroidserver ist hier per `sdk_path` (config.yml) auf das
  vorhandene SDK konfiguriert, SDK-Pakete kommen ausschließlich über das `android` CLI
  ins System. Verfügbar vs. installiert: platforms (neueste stable, z. B. android-37.2),
  build-tools, platform-tools, cmdline-tools. Canary/Beta NICHT nehmen (z. B. platform-tools
  37.0.4 ist canary → stable 37.0.3). Manuell entpackte Pakete ohne `package.xml` erkennt
  das CLI nicht — Pakete immer über `android sdk install` einspielen.
- Dependencies gegen die jeweilige `maven-metadata.xml` (dl.google.com bzw. repo1.maven.org):
  androidx.core:core-ktx, androidx.activity:activity-ktx, org.json (testOnly), junit
- Nie pre-releases (alpha/beta/rc) pinnen.
- Nach jedem Pin-Wechsel verifizieren: `.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest`
  (Windows) bzw. `./gradlew :app:assembleDebug :app:testDebugUnitTest` (WSL/Linux)
  (Tests müssen grün sein) und APK per `aapt dump badging` prüfen (minSdk/targetSdk/versionName).
- Ergebnis als kurze Tabelle (Komponente / lokal / neueste stable / Status) berichten.

## Konventionen & Stolperfallen

- **GitHub-Zugriff aus der CLI**: `git` (Fetch/Push/Tags) und `gh` CLI verwenden — lokal als
  `susertux` eingeloggt (Scopes `repo`, `workflow`). **Nicht** den MCP-Connector
  `connector_github_app` nutzen: der kann zwar PRs/Check-Runs, aber keine
  Branch-Protection/Rulesets/Repo-Settings/Workflow-Runs — dafür `gh api` /
  `gh run list --repo susertux/fernweh ...`. Releases draften: `gh api -X PATCH
  repos/susertux/fernweh/releases/<id> -F draft=true` (kleines `-F`, sonst bleibt draft=false).
- **applicationId**: `dev.susertux.fernweh` (umgestellt von `com.example.reisecountdown` —
  neue App-Identität: alte Installation vorher deinstallieren, Widget-/Reise-Daten gehen
  verloren). Kotlin-`package`/`namespace` sind seit Dez 2026 ebenfalls `dev.susertux.fernweh`
  (Refactor für saubere F-Droid-Einreichung; ProGuard-Keep-Regeln entsprechend angepasst).
  Achtung: Dadurch ändern sich die Widget-ComponentNames — bestehende Widgets müssen nach
  dem Update einmal neu platziert werden (App-Daten/Reisen bleiben erhalten).
  Custom-Action-Strings und die signature-Permission heißen `dev.susertux.fernweh.*`.
- **Obtainium**: Die App landet auf dem Gerät über Obtainium aus den GitHub Releases
  (stable = latest release; `vX.Y-unstable.N`-Tags als pre-release). Release-APKs **immer mit dem
  gleichen Keystore** signieren (keystore/ + keystore.properties extern sichern!) — anderer Keystore
  heißt Deinstallation mit Datenverlust. `versionCode` steigt automatisch pro Tag (Tag-Schema oben),
  sonst erkennt Obtainium kein Update.
- **Eigenes F-Droid-Repo** (live seit 2026-12-23): `https://fdroid.haustein.cc/repo`,
  Repo `susertux/fernweh-fdroid` (Cloudflare Pages, Git-Integration, Output `public/`).
  Publish pro Release: im fdroid-Repo `scripts/publish.sh` laufen lassen, dann
  `git add public && git commit && git push` — Pages deployed automatisch.
  Repo-Signing-Key liegt unter `~/.fernweh-fdroid/` (NIE committen, extern gesichert).
  Haupt-Repo-MR !63810 bleibt bis 2027-06-08 geschlossen (Policy Quality Punkt 6).
- **Widget-Rendering nur mit RemoteViews-kompatiblen Views** (FrameLayout,
  LinearLayout, TextView, ImageView — keine Custom Views, kein RecyclerView).
- **Reiseliste**: `TripStorage` speichert JSON unter dem Prefs-Key `trips_json`
  (SharedPreferences-XML, NICHT rohes JSON in die Datei schreiben!). Das Widget
  zeigt `getNextTrip()` = kleinste Abflugzeit in der Zukunft (sonst zuletzt
  vergangene für „Los geht's!"). Feld `notify_days_before` im Trip-JSON steuert
  die Abflug-Erinnerung (-1 = aus, 0 = am Abflugtag, sonst Tage vorher).
- **Widget-Bitmap klein halten**: max. 480 px (Binder-Limit), siehe
  `CountdownWidgetProvider.decodeScaled`. Das gespeicherte Foto wird auf 1280 px
  skaliert (`MainActivity`).
- **Countdown-Anzeige minutengenau** („Noch X Tage · HH:MM"), Update-Intervall
  30 s in `WidgetScheduler.INTERVAL_MILLIS`. Kleine Widgets (minWidth < 200 dp)
  zeigen nur den Tages-Countdown (`onAppWidgetOptionsChanged`).
- UI-Texte liegen zentral in `app/src/main/res/values/strings.xml` (Deutsch,
  Plurals für „Tag/Tage" via `<plurals name="days">`).
- Theme ist `Theme.Material.Light.NoActionBar` — das Layout hat eigenes Titel-TextView;
  ActionBar NICHT wieder aktivieren (überlagert sonst den „+ Neue Reise"-Button).
- Pro-Reise-Bild: Datei `files/trip_bg_<tripId>.jpg`, Flag `has_image` im Trip-JSON.
- `local.properties` ist maschinen-spezifisch → nicht committen (siehe .gitignore).
- **Reproducible Build**: gleicher Tag-Commit + gepinnte Toolchain => bit-identische
  APK-Inhalte (verifiziert). Details + Prüf-Skript: docs/DEVELOPMENT.md-Abschnitt
  „Reproducible Build" und `scripts/compare_apks.ps1`. Beim Bauen aus dem Git-Checkout
  des Tags bleiben; `.gitattributes` (eol=lf) nicht anfassen.

## Dateien im Überblick

| Datei | Zweck |
|---|---|
| `.../CountdownWidgetProvider.kt` | AppWidgetProvider: RemoteViews befüllen, Countdown berechnen |
| `.../WidgetScheduler.kt` | AlarmManager-Kette (30 s), BOOT_COMPLETED-Handling |
| `.../TripStorage.kt` | Reiseliste (JSON in SharedPreferences, `getNextTrip()`/`pickTripForWidget()`) + Bild-Datei + Widget-Zuordnung |
| `.../MainActivity.kt` | Reiseliste (anlegen/bearbeiten/löschen, Abflug + optionaler Rückflug) + Bild-Auswahl |
| `.../WidgetConfigActivity.kt` | Config-Dialog beim Widget-Platzieren: feste Reise pro Widget-ID |
| `app/src/main/res/layout/widget_countdown.xml` | Widget-Layout (ImageView-Hintergrund + Scrim + Texte) |
| `app/src/main/res/xml/widget_info.xml` | AppWidget-Provider-Metadaten |
| `app/src/main/AndroidManifest.xml` | Permissions, Activity, Receiver |

## Test am echten Gerät (adb)

Alle manuellen Widget-Tests laufen auf einem **echten Gerät** (USB-Debugging oder
WLAN-adb, von Windows und WSL aus per `adb` erreichbar):

```powershell
# Windows (PowerShell) bzw. WSL/Linux
adb devices                                                    # echtes Gerät muss gelistet sein
adb install -r app\build\outputs\apk\debug\app-debug.apk       # WSL: app/build/...
```

Ablauf: App öffnen, Reise(n) anlegen (inkl. optionalem Rückflug), Widget platzieren
(Homescreen long-press → Widgets → „Fernweh“ → Vorschau ziehen; dabei Config-Dialog:
welche Reise dieses Widget fest zeigen soll), Countdown / „Vor Ort“-Rückflug-Countdown /
Count-Up nach Abflug per Screenshot prüfen. Debug-Daten (Demo-Reise) via
`adb shell run-as dev.susertux.fernweh ...`.

Hinweis: `adb shell run-as <pkg> sh -c '...'` läuft mit cwd `/` — immer absolute
Pfade unter `/data/user/0/dev.susertux.fernweh/` verwenden.
