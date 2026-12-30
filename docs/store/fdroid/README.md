# F-Droid-Einreichung — Fernweh (`dev.susertux.fernweh`)

Status: **MR geschlossen (fix-fertig)** — [fdroiddata !63810](https://gitlab.com/fdroid/fdroiddata/-/merge_requests/63810)
(Fork `susertux/fdroiddata`, Branch `dev.susertux.fernweh`, HEAD `5bba3975`,
Datei `metadata/dev.susertux.fernweh.yml` + Metadaten-Verzeichnis
`metadata/dev.susertux.fernweh/{en-US,de-DE}/`, Ziel `fdroid/fdroiddata:master`).
Maintainer (licaon-kter) hat geschlossen: (1) Metadaten-Struktur fehlte in fdroiddata,
(2) Bilder sollen in `metadata/dev.susertux.fernweh/en-US/images/` liegen,
(3) **Policy Quality Punkt 6** — 6 Monate öffentliche Entwicklung erst ab **2027-06-08**
(Repo öffentlich seit 2026-12-08; keine früheren öffentlichen Spuren, keine anderen
F-Droid-Apps des Autors, ~100 Release-Downloads). Behebung (1)+(2) ist als Commit
`5bba3975` auf dem Branch; MR wird nach dem 2027-06-08 (oder bei Anerkennung der
„some users"-Ausnahme) re-opened — Kommentar mit Begründung liegt auf dem MR.

**Eigenes F-Droid-Repo live seit 2026-12-23:** `https://fdroid.haustein.cc/repo`
(Repo `susertux/fernweh-fdroid`, Cloudflare Pages mit Git-Integration, Publish per
`scripts/publish.sh` im fdroid-Repo). Am Gerät verifiziert: Repo in F-Droid
hinzugefügt, Update v2.0 (33, Obtainium) → v2.0.1 (34) über das eigene Repo,
gleiche Signatur, keine Datenverluste, Widgets rendern weiter. Verteilung damit:
GitHub Releases + Obtainium + eigenes F-Droid-Repo.

## Vorbereitete Dateien

- `dev.susertux.fernweh.yml` — fertige fdroiddata-Metadaten (im Ziel-Repo abzulegen als
  `metadata/dev.susertux.fernweh.yml`)
- Metadaten-Verzeichnis für fdroiddata: `metadata/dev.susertux.fernweh/{en-US,de-DE}/`
  mit `title.txt`, `summary.txt`, `description.txt` (fdroiddata-Naming!),
  `images/icon.png`, `images/featureGraphic.png`, `images/phoneScreenshots/01–07.png`
  — identisch zu `fastlane/metadata/android/<locale>/` im App-Repo, dort heißen die
  Textdateien `short_description.txt`/`full_description.txt`

## Einreicheschritte

1. fdroiddata forken/clonen: <https://gitlab.com/fdroid/fdroiddata>
2. Branch anlegen, `dev.susertux.fernweh.yml` aus diesem Verzeichnis nach
   `metadata/dev.susertux.fernweh.yml` kopieren.
3. Lokal prüfen: `fdroid lint dev.susertux.fernweh` und `fdroid build -v dev.susertux.fernweh`
   (optional, falls fdroidserver lokal verfügbar).
4. Commit + Push auf den eigenen Fork, dann **Merge Request** gegen
   `fdroid/fdroiddata` (master) — siehe Quick-Start-Guide unten.
5. Auf Review warten; bei Build-Fehlern Logs des F-Droid-CI-Runners lesen und Metadaten
   korrigieren.

## Relevante F-Droid-Dokumentation

- Quick Start (App einreichen): <https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/>
- Build-Metadata-Referenz: <https://f-droid.org/docs/Build_Metadata_Reference/>
- fdroiddata-Repo: <https://gitlab.com/fdroid/fdroiddata>
- Eigene Metadaten-Datei (nach Merge): <https://gitlab.com/fdroid/fdroiddata/-/raw/master/metadata/dev.susertux.fernweh.yml>

## Projektseitige Voraussetzungen (Stand: Dez 2026)

Erfüllt gemäß Quick-Start-Guide (<https://f-droid.org/docs/Submitting_to_F-Droid_Quick_Start_Guide/>):

- **Öffentliches Quell-Repo + FOSS-Lizenz**: github.com/susertux/fernweh, Apache-2.0 (`LICENSE`)
- **Nur FOSS-Abhängigkeiten/Build-Tools**: androidx (Apache-2.0), junit, org.json (test);
  Gradle/AGP/Kotlin (Apache-2.0) — kein Firebase/GMS
- **Autor ist Einreicher** (susertux)
- **Upstream-Metadaten im App-Repo** (`fastlane/metadata/android/{de-DE,en-US}/`), geprüft gegen
  f-droid.org/docs/All_About_Descriptions_Graphics_and_Screenshots: `title.txt` (<50), 
  `short_description.txt` (<80, kein Punkt am Ende), `full_description.txt` (<4000, HTML erlaubt),
  `images/icon.png` 512×512, `images/featureGraphic.png` 1024×500, `images/phoneScreenshots/` 
  (7 frische v2.0-Shots 01–07; Tablet-Shots wurden entfernt — nur Phone), `changelogs/33.txt` 
  (<500 Zeichen, de+en; Dateiname = versionCode). Künftige Releases: `changelogs/<vc>.txt` ergänzen.
  Damit sind auch die „Neues"-Tab-Kriterien erfüllt (Name, Icon, Summary, Description, Lizenz,
  Changelog, Grafik, Übersetzung de+en). Achtung: `Summary`/`Description`/`AutoName` stehen
  NICHT mehr in der fdroiddata-yml — laut Vorrangregel gewinnt sonst die yml über den App-Repo-Dateien.
- **Tag pro Release-Commit**: `v*`-Tags, versionName = Tag ohne „v“
- **Unsigned-Build**: ohne `keystore.properties` (gitignored, liegt auf dem F-Droid-Buildserver
  nicht vor) baut `:app:assembleRelease` automatisch `app-release-unsigned.apk` — F-Droid
  signiert selbst (`app/build.gradle.kts`, signingConfig nur mit Keystore gesetzt).
- **versionCode/versionName**: Statische Literale in `app/build.gradle.kts`
  (`releaseVersionCodeFallback` / `releaseVersionNameFallback`), vor jedem Tag v* per
  `scripts/set_release_version.sh` gesetzt und committed — identisch zur CI-Ermittlung in
  `release.yml`. F-Droid liest sie per `UpdateCheckData`-Regex
  (`releaseVersionCodeFallback = (\d+)` bzw. `releaseVersionNameFallback = "([^"]+)"`),
  `fdroid build` am Tag-Commit produziert exakt den CI-versionCode (lokal verifiziert, s. u.).
  Achtung: Das Commit-Feld im initialen Build-Eintrag muss auf den Merge-Commit zeigen, der
  die Literale enthält (ältere Commits bauen noch vc 11).
- **Reproducible Build** (f-droid.org/docs/Reproducible_Builds): Kernkriterium lokal bewiesen —
  signierte Release-APK aus Tag-Clone vs. fdroidserver-Rebuild (unsigned) am selben Commit:
  **597/597 ZIP-Einträge bit-identical** (`scripts/compare_apks.sh`), Referenz-APK verifiziert
  per `apksigner verify` mit V2-Signatur. In den Metadaten: `Binaries:` (GitHub-Release-APK,
  `%v` = versionName) + `AllowedAPKSigningKeys` (Zertifikat-SHA-256) — F-Droid veröffentlicht
  die Upstream-signierte APK, sobald sie mit dem eigenen Rebuild übereinstimmt
  („Reproducibility Status“ auf der App-Seite). Gepinnt: buildTools 37.0.0 + compileSdk 37.2
  (prebuild), AGP zeroed ZIP-Timestamps, `.gitattributes` eol=lf, kein NDK (reines Kotlin).
- **Keine Anti-Features**: kein INTERNET-Permission, `cleartextTrafficPermitted="false"`,
  keine Tracker/Werbung, Apache-2.0-Lizenz, `allowBackup="false"`, Datenschutzerklärung unter
  <https://github.com/susertux/fernweh/blob/main/docs/privacy.md>
- **SDK**: `compileSdk 37.2` + build-tools 37.0.0 — per `prebuild` in den Metadaten
  nachinstalliert
- **ABI-Split**: nicht nötig (reines Kotlin/Java, keine nativen Libs → universelle APK)

## Lokaler Metadaten-Test (2026-12-23, host-mode statt Docker — hier kein Docker verfügbar)

Setup: fdroidserver 2.4.2 geklont von gitlab.com/fdroid/fdroidserver und per
`pip install --user` installiert; lokales fdroiddata-Arbeitsverzeichnis mit
`metadata/dev.susertux.fernweh.yml` + `config/categories.yml` (von fdroiddata master) +
Minimal-`config.yml` (sdk_path = lokales Android SDK, gradle 9.9.4, Test-Keystore).

Ergebnisse:

| Befehl | Ergebnis |
|---|---|
| `fdroid readmeta` | OK |
| `fdroid lint dev.susertux.fernweh` | **clean (exit 0)** — Achtung: Kategorie `Timer` ist laut aktueller `config/categories.yml` gültig (die alte eingebaute Liste kennt sie nicht; lokal categories.yml nachreichen) |
| `fdroid rewritemeta dev.susertux.fernweh` | OK (formatiert; Comments werden gestrippt — Repo-Datei behält Kommentare, lint ist trotzdem clean) |
| `fdroid checkupdates --allow-dirty dev.susertux.fernweh` | **OK nach Fix** — zuerst „keine Versionsinformationen“ (dynamischer vc nicht regex-extrahierbar); mit statischen Literalen + `UpdateCheckData` (Regex auf `releaseVersionCodeFallback`/`releaseVersionNameFallback`) wird der Tag korrekt erkannt: `UpdateCheckData found version 1.9 (28)` |
| `fdroid build dev.susertux.fernweh:28` | **ERFOLGREICH** — `assembleRelease` in `subdir: app`, unsigned APK, vc-Prüfung bestanden: APK = `dev.susertux.fernweh` vc **28** / versionName **1.9** / targetSdk 37 (SHA-256 `b89f86ec…`); signiertes Ergebnis unter `unsigned/dev.susertux.fernweh_28.apk` |

 Dabei zwei Metadaten-Korrekturen: `subdir: app` + `gradle: [yes]` (fdroidserver leitet daraus
 `assembleRelease` im Unterverzeichnis ab — `gradle: [yes, :app:assembleRelease]` wird als
 Flavor-Liste missverstanden) und `output` relativ zum subdir.

## Noch offen

1. MR !63810 bleibt bis **2027-06-08** geschlossen (Quality Punkt 6: 6 Monate öffentlich
   entwickelt seit 2026-12-08). Dann re-openen; vorher Fixes auf dem Branch nachziehen, falls
   sich fdroiddata-Konventionen ändern. CI auf Branch-Push läuft automatisch und validiert
   auch das Metadaten-Verzeichnis (lint).
2. Nach dem Merge: ~24–48 h bis zum Erscheinen im F-Droid-Hauptrepo (Build-Zyklus + Signing);
   „Reproducibility Status" auf der App-Seite prüfen.
3. Künftige Releases: `changelogs/<versionCode>.txt` (fastlane, de+en) ergänzen; Auto-Update
   läuft über `UpdateCheckMode: Tags` + `UpdateCheckData` (Literale sind regex-extrahierbar).
   Neue Screenshots sowohl in `fastlane/...` (upstream) als auch in fdroiddata
   (`metadata/dev.susertux.fernweh/<locale>/images/`) ablegen.

## Hinweise

- `AutoUpdateMode: Version v%v` + `UpdateCheckMode: Tags`: F-Droid baut jeden neuen `v*`-Tag.
  Pre-Release-Tags (`vX.Y-unstable.N`) landen damit ebenfalls im Haupt-Repo — falls nur
  stabile Releases gewünscht sind, `UpdateCheckMode: Tags` mit Regex auf `vX.Y` einschränken
  oder unstable-Tags vorerst nicht pushen.
- Nach dem Namespace-Refactor (`com.example.reisecountdown` → `dev.susertux.fernweh`) ändern
  sich die ComponentNames der Widget-Provider: bestehende Widgets müssen nach dem Update
  einmal neu platziert werden (App-Daten bleiben erhalten, applicationId ist unverändert).
