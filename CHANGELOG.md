# Changelog — Fernweh

## v1.6 — 2026-12-10 (versionCode 7)
- **Demo-Reise ab erstem Start**: „Mallorca 2099" (Abflug 01.05.2099, 07:00 Uhr lokal,
  Erinnerung 3 Tage vorher) mit Mallorca-Flagge als Widget-Hintergrund
  (Public Domain, `res/raw/demo_mallorca.jpg`); wird einmalig automatisch angelegt
  (`TripStorage.ensureDemoTrip`), löschbar/bearbeitbar wie jede Reise
- Play-Vorbereitung: CI baut zusätzlich AAB (`app-release.aab`) bei Tag v*; Store-Assets
  `assets/store/icon-512.png` + `feature-graphic-1024x500.png` + 5 Emulator-Screenshots pro
  Gerät (`screenshots/phone/`, `screenshots/tablet/`, Android 17); Checkliste + Listing-Texte
  in `docs/store/play.md`
- IzzyOnDroid: Issue #1084 geschlossen (Template-Pflicht) — Folge-Issue vorbereitet in
  `docs/store/izzy/issue-followup.md` (App-Inclusion-Template + AI-Disclosure); Fastlane-Tree
  `fastlane/metadata/android/{de-DE,en-US}/` angelegt; Metadata `docs/store/izzy/dev.susertux.fernweh.yml`
- F-Droid (fdroiddata-MR) wurde geprüft und verworfen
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
