# Changelog — Fernweh

## v2.0.2 — 2026-12-29 (versionCode 35)
- Audit-Befunde F1–F16 aufgearbeitet: Legacy-Reisenmigration inklusive Bild, transaktionale
  Bildverwaltung sowie größen-, schema- und wertvalidierter JSON-Import mit Export.
- Activities und Widget-Intents gehärtet; externe Trip-IDs werden validiert, Listen-Fill-in
  und WidgetConfig sind gegen unzulässige Aufrufe abgesichert.
- Countdown-/Widget-Status vereinheitlicht sowie Alarm- und Snooze-Logik mit eindeutigen
  PendingIntents korrigiert; Legacy-Alarme werden beim Cancel entfernt.
- 63 JUnit-/Robolectric-Tests in 14 Klassen sowie Debug-, Release-, AAB- und Lint-Build grün.
  Reale Gerätetests unter anderem zu Legacy-Migration, ID-1-Schutz, Import/Export,
  WidgetConfig, Notification/Snooze, Rückflug-Countdown und Count-Up.
- Reproducible Build verifiziert: Tag-Clone `ccd724a` (vc 35) vs. CI-Release-Asset mit
  **597/597 ZIP-Einträgen bit-identical**; auch die gesamten APK-Dateien haben denselben
  SHA-256 `d9543ea712d76e16764eb3f5b57d07751bad6127338064e45b7b99631857866e`.
- Doku des Required Checks auf den tatsächlichen Namen `build` korrigiert.

## v2.0.1 — 2026-12-23 (versionCode 34)
- Fix für F-Droid `check apk` („Found Dependency metadata", minor): AGP-Dependency-Metadaten im
  APK-Signing-Block deaktiviert (`android.dependenciesInfo.includeInApk/includeInBundle = false`).
  fdroidserver-Scanner lokal gegen die Release-APK: keine Findings. Keine funktionalen Änderungen.

## v2.0 — 2026-12-23 (versionCode 33)
- Release verifiziert: CI-Run grün, Release-Assets `app-release.apk` + `app-release.aab`; Reproducible Build geprüft — Tag-Clone `d53d903` (lokal `-PreleaseVersionName=2.0 -PreleaseVersionCode=33`) vs. CI-Asset: **597/597 ZIP-Einträge bit-identical**
- fdroiddata-Metadaten zeigen auf Tag-Commit `d53d903` (vc 33 / 2.0)
- **Doku aufgeteilt (App geht public)**: README.md ist reine User-Doku (Download/Installation,
  Funktionen, Nutzung, Datenschutz, Lizenz); alles Technische (Build, Release-Schema,
  Reproducible Build, adb-Gerätetest, Architektur, Projektstruktur, Roadmap, F-Droid-Status)
  liegt in `docs/DEVELOPMENT.md`. Querverweise in AGENTS.md/AUDIT.md angepasst.
- **Namespace-Refactor**: Kotlin-`package`/`namespace` `com.example.reisecountdown` →
  `dev.susertux.fernweh` (applicationId war bereits `dev.susertux.fernweh`, bleibt unverändert —
  App-Daten/Reisen bleiben erhalten). Umfasst Source-/Test-Dirs, `package`-Deklarationen,
  `android:configure` in `widget_info.xml`, ProGuard-Keep-Regeln. **Hinweis**: Widget-ComponentNames
  ändern sich dadurch — bestehende Widgets nach dem Update neu platzieren.
- **Versions-Literale als F-Droid-Fallback** (`app/build.gradle.kts`): `releaseVersionCodeFallback` /
  `releaseVersionNameFallback` (aktuell 28 / „1.9“ = letzter stabiler Tag v1.9). Vor jedem Tag v*
  per `scripts/set_release_version.sh` aktualisieren und committen (Release-Routine in AGENTS.md);
  CI bleibt authoritative via `-PreleaseVersionName`/`-PreleaseVersionCode` (Werte identisch).
  F-Droid liest die Literale per `UpdateCheckData`-Regex (checkupdates führt keinen Gradle-Code aus)
  und der F-Droid-Build am Tag-Commit produziert exakt den CI-versionCode. Lokal verifiziert:
  `fdroid lint` clean, `fdroid checkupdates` findet die Version via Regex, `fdroid build
  dev.susertux.fernweh:28` erfolgreich (unsigned APK, vc-Prüfung bestanden).
- **Reproducible Build lokal im F-Droid-Sinne bewiesen**: signierter Tag-Clone-Build vs.
  fdroidserver-Rebuild (unsigned) am selben Commit — 597/597 ZIP-Einträge bit-identical
  (`scripts/compare_apks.sh`); Referenz-APK verifiziert mit V2-Signatur (Zertifikat =
  `AllowedAPKSigningKeys`). Metadaten ergänzt um `Binaries:` (GitHub-Release-APK `…/download/v%v/app-release.apk`)
  → F-Droid veröffentlicht die Upstream-signierte APK nach erfolgreicher Rebuild-Verifikation.
- **F-Droid-Metadaten vorbereitet**: `docs/store/fdroid/dev.susertux.fernweh.yml`
  (CurrentVersion 1.9 / vc 27 / Tag-Commit `76eb6a8`) + Einreichungsanleitung
  `docs/store/fdroid/README.md` (MR-Ziel `gitlab.com/fdroid/fdroiddata`,
  `metadata/dev.susertux.fernweh.yml`). Unsigned-Build ohne `keystore.properties` war bereits
  vorgesehen (F-Droid signiert selbst). **MR noch nicht eröffnet** — Verteilung bleibt bis
  dahin GitHub Releases + Obtainium.

## v1.8 — 2026-12-11 (versionCode 13)
- Optionales **Rückflugdatum** pro Reise (Formular + Validierung); Widget zeigt vor Ort Countdown bis Rückflug („Rückflug: …“), danach Count-Up „Seit X Tagen zurück“
- Ohne Rückflug: nach Abflug erst „Los geht's!“ (24 h), dann Count-Up „Seit X Tagen unterwegs“
- **Config-Dialog beim Widget-Platzieren** (`WidgetConfigActivity`, `android:configure`): feste Reise pro Widget-ID wählbar — mehrere Widgets = mehrere Reisen
- Demo-Reise „Mallorca 2099“ jetzt mit Rückflug 08.05.2099, 18:00 Uhr
- `Trip`-Modell um `returnMillis` (JSON rückwärtskompatibel via `optLong`); Unit-Tests 15/15 grün (Count-Up, `pickTripForWidget`, JSON-Legacy)
- Test-Workflow: manueller Widget-Test am **echten Gerät** per adb mit signierter Release-APK (AVD-Emulator auf Windows-Host bootet nicht zuverlässig); Release-Routine: Gerätetest vor jedem Tag `v*`
- Obtainium: Updates nur mit gleichem Keystore signieren; nie Debug-APK über die Obtainium-Installation; Vorab-Test über Pre-Release-Tag (`v1.8-unstable.1` = vc 12, getestet, dann `v1.8` = vc 13)
- Reproducible Build verifiziert: Tag-Clone `813d3c0` vs. CI-Asset — 53/53 ZIP-Einträge bit-identical

## v1.6 — 2026-12-10 (versionCode 7)
- **Demo-Reise ab erstem Start**: „Mallorca 2099" (Abflug 01.05.2099, 07:00 Uhr lokal,
  Erinnerung 3 Tage vorher) mit Mallorca-Flagge als Widget-Hintergrund
  (Public Domain, `res/raw/demo_mallorca.jpg`); wird einmalig automatisch angelegt
  (`TripStorage.ensureDemoTrip`), löschbar/bearbeitbar wie jede Reise
- Play-Vorbereitung: CI baut zusätzlich AAB (`app-release.aab`) bei Tag v*; Store-Assets
  `assets/store/icon-512.png` + `feature-graphic-1024x500.png` + 5 Emulator-Screenshots pro
  Gerät (`screenshots/phone/`, `screenshots/tablet/`, Android 17); Checkliste + Listing-Texte
  in `docs/store/play.md`
- F-Droid (fdroiddata-MR) und IzzyOnDroid (Issue #1084, geschlossen wegen Template-/LLM-Policy)
  wurden geprüft und **verworfen** — Verteilung bleibt GitHub Releases + Obtainium + Play.
  Fastlane-Tree `fastlane/metadata/android/{de-DE,en-US}/` bleibt (Play-kompatibel)
- Lizenz gewechselt: PolyForm-Noncommercial-1.0.0 → **MIT** (OSI/FOSS)
- Datenschutzerklärung `docs/privacy.md`; Edge-to-edge in `MainActivity`; `allowBackup=false`
- Release-Signing nur mit keystore.properties (F-Droid/Izzy bauen unsigned und signieren selbst)
- README: Download-Bereich mit Badges (GitHub Release, APK-Downloads, Obtainium-Button via
  HTTPS-Redirect), Screenshots, Roadmap; SECURITY.md + CONTRIBUTING.md; Doku public-ready


## v1.5 — 2026-12-10 (versionCode 6)
- applicationId umgestellt auf `dev.susertux.fernweh` (neue App-Identität — alte Installation deinstallieren, Widget/Reisen gehen verloren; Kotlin-Package/namespace und ProGuard-Keep-Regeln bleiben `com.example.reisecountdown`)
- targetSdk 37 (Android 17)
- Toolchain/Dependencies: Gradle Wrapper 9.9.4, androidx.core-ktx 1.19.1, androidx.activity-ktx 1.13.0, org.json 20260814 (testOnly)
- Neues Release-Keystore (RSA-4096, Alias `fernweh`) mit 40-stelligem Zufallspasswort — nur lokal in `keystore/` + `keystore.properties` (gitignored); CI-Secrets aktualisiert
- Lint & Compiler clean: PropertyEscape (gitignored local.properties) per lint-disable, monochrome Icon-Layer, mipmap-anydpi (statt -v26), KTX `edit {}`, String-Ressourcen statt Konkatenation, PendingIntent?-Nullability, Autofill-Opt-out

## v1.4 — 2026-12-09 (versionCode 5)
- Network-Security-Config: `cleartextTrafficPermitted="false"` global (APK-Auditor-Finding `no_nsc`; App hat ohnehin kein INTERNET-Permission — Defense-in-Depth)
- Disposition der APK-Auditor-Findings (allow_backup, exported Launcher) in `docs/AUDIT.md` §4 dokumentiert

## v1.3 — 2026-12-09 (versionCode 4)
- Abflug-Erinnerung: je Reise konfigurierbar (aus / am Abflugtag / 1–3 Tage / 1 Woche vorher);
  Notification über `NotificationChannel`, exakter Alarm, POST_NOTIFICATIONS-Laufzeitfreigabe
- Widget-Größen-Varianten: kleine Widgets (minWidth < 200 dp) zeigen nur den Tages-Countdown
  (ohne Name/Datum/Bild), Umschalten via `onAppWidgetOptionsChanged`
- Unit-Tests (JUnit) für Countdown-Logik und TripStorage-JSON (`:app:testDebugUnitTest`);
  Countdown-Auswahl und JSON-(De)Serialisierung als testbare Pure Functions extrahiert
- `Trip`-Modell um `notify_days_before` erweitert (rückwärtskompatibel, Default „aus")

## v1.2 — 2026-12-08 (versionCode 3)
- Pro Reise eigenes Hintergrundbild (`files/trip_bg_<id>.jpg`, Flag `has_image` im Trip-JSON); Widget zeigt das Bild der nächsten Reise
- „+ Neue Reise"-Button mit aufklappbarem Formular (Speichern/Aktualisieren/Abbrechen)
- Migration: altes globales Hintergrundbild wird der migrierten Reise zugeordnet
- Fix: Theme auf `NoActionBar` (ActionBar überlagerte zuvor den Button)
- Release v1.2 verifiziert reproduzierbar (lokale vs. CI-Builds bit-identical)

## v1.1 — 2026-12-08 (versionCode 2)
- Mehrere Reisen: Reiseliste in der App (anlegen/bearbeiten/löschen); Widget wählt automatisch die nächste anstehende Reise (`getNextTrip()`)
- Sekunden aus dem Widget entfernt („Noch X Tage · HH:MM"), Update-Intervall 30 s
- Release-Signing (Keystore, gitignored), minify + shrinkResources
- GitHub Actions: signierte APK als Release-Asset bei Tag `v*` (Sideload-Clients, F-Droid-Autoupdate)
- Doku: README, AGENTS.md, .gitignore, .gitattributes (eol=lf)

## v1.0 — 2026-12-08 (versionCode 1)
- Initiales Widget: Countdown bis zur Reise (sekündlich), globales Hintergrundbild, Einstellungs-App
