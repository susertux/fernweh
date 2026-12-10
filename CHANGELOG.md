# Changelog — Fernweh

## v1.6 (in Vorbereitung)
- Lizenz gewechselt: PolyForm-Noncommercial-1.0.0 → **MIT** (OSI/FOSS) — Voraussetzung für F-Droid und Play; SPDX-Header in allen Kotlin-Dateien, LICENSE, README
- Datenschutzerklärung in `docs/privacy.md` — Policy-URL für Play:
  `https://github.com/susertux/fernweh/blob/main/docs/privacy.md` (GitHub Pages im
  aktuellen Plan nicht verfügbar; Blob-URL genügt)
- Edge-to-edge in `MainActivity` (`enableEdgeToEdge()` + System-Bar-Insets) — ab targetSdk 35 erzwungen, Play pre-launch report / adaptive-quality (April 2027)
- `android:allowBackup="false"` (Play Data Safety; Daten nicht backup-kritisch)
- Doku public-ready: `SECURITY.md` + `CONTRIBUTING.md` neu, Roadmap gekürzt,
  Datenschutz-Link in README, interne Referenzen (Obtainium/privates Repo) neutralisiert,
  Repro-Beispiel auf v1.5 aktualisiert
- README: Download-Bereich mit grafischen Badges (GitHub Release-Version, APK-Downloads,
  offizieller Obtainium-Button mit `obtainium://add/`-Deep-Link) + Hinweis applicationId-Wechsel;
  Obtainium-Badge self-hosted in `assets/obtainium-badge.png`, alle Buttons einheitlich 40 px hoch
- Release-Signing nur mit keystore.properties (F-Droid/IzzyOnDroid bauen unsigned und signieren selbst)
- Play-Vorbereitung: CI baut zusätzlich AAB (`app-release.aab`) bei Tag v*; Store-Assets
  `assets/store/icon-512.png` + `feature-graphic-1024x500.png` + Emulator-Screenshots
  (`screenshots/phone-de.png` 1344×2992, `screenshots/tablet-10-de.png` 2560×1600, Android 17);
  Checkliste + Listing-Texte in `docs/store/play.md`
- IzzyOnDroid: Metadata `docs/store/izzy/dev.susertux.fernweh.yml` (github-release-Methode,
  AllowedAPKSigningKeys = Zertifikat-SHA256) **eingereicht als Issue
  [codeberg.org/IzzyOnDroid/repodata#1084](https://codeberg.org/IzzyOnDroid/repodata/issues/1084)**
  — Status 2026-12-10: open, wartet auf Review; nach Merge Repo `https://apt.izzysoft.de/fdroid/`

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
