# Google Play — Einreichung Fernweh (`dev.susertux.fernweh`)

**Status: VERWORFEN (Dez 2026)** — Google Play bleibt außen vor; Fernweh ist konsequent FOSS
(GitHub Releases + Obtainium + eigenes F-Droid-Repo `fdroid.haustein.cc/repo`). Begründung: Pflicht für neue Privatkonten, vor Production einen
Closed Test mit ≥12 Testern über 14 Tage lückenlos opted-in zu fahren (Play Console Help 14151465)
— der Aufwand lohnt sich für ein Hobby-Projekt nicht. Diese Datei + `assets/store/` +
`fastlane/` bleiben als fertige Vorlage liegen, falls Play doch irgendwann kommt.

Stand der Vorbereitung: 2026-12-10 — Assets/Listing komplett, Console-Account nie angelegt.

## Voraussetzungen (erfüllt)
- targetSdk 37 (Play-Pflicht erst Aug 2027) ✓ · minSdk 26 ✓ · 16-KB-Page-Size ✓ (keine nativen Libs)
- Edge-to-edge ✓ (seit v1.6-Vorbereitung) · large-screen-resizable ✓ (kein orientation lock; Play-Qualität ab April 2027)
- MIT-Lizenz (OSI) ✓ · Datenschutzerklärung: https://github.com/susertux/fernweh/blob/main/docs/privacy.md ✓
- `allowBackup=false` → Data Safety: „keine Daten erhoben" ✓ · kein INTERNET-Permission ✓
- Reproducible Builds ✓ (CI vs. lokal bit-identical)

## Console-Schritte
1. Developer-Account: **privat (Individuum)** — 25 USD einmalig + Identitätsverifizierung (Ausweis)
   — https://play.google.com/console. Konsequenz: closed testing mit **≥12 Testern, die 14 Tage
   lückenlos opted-in sind**, vor Production-Rollout (Pflicht bei Privatkonten, die nach dem
   13.11.2023 angelegt wurden; Schwelle im Dez. 2024 von 20 auf 12 gesenkt —
   Quelle: https://support.google.com/googleplay/android-developer/answer/14151465)
2. App anlegen: applicationId `dev.susertux.fernweh`, Name „Fernweh", Kategorie „Reisen" (Travel), kostenlos
3. **Play App Signing** (Empfehlung): Upload-Key = unser bestehender Release-Keystore
   (`keystore/fernweh-release.jks`, gitignored; CI-Secrets gesetzt) — die CI-AABs sind damit direkt
   upload-fähig. App-Signing-Key von Google verwalten lassen.
   **Konsequenz**: Play-signierte APKs haben eine andere Signatur als die GitHub-Sideload-APKs →
   zwei getrennte Installationen (kein Update Sideload→Play; Deinstallation nötig). Im README
   dokumentieren: „Entweder Play ODER GitHub/Sideload installieren".
4. **AAB hochladen**: CI baut bei Tag `v*` automatisch `app/build/outputs/bundle/release/app-release.aab`
   (Release-Asset `app-release.aab`, siehe `.github/workflows/release.yml`); lokal: `.\gradlew.bat :app:bundleRelease`
5. **Data Safety**: „No data collected"; Backup: deaktiviert (`allowBackup=false`)
6. **Berechtigungen deklarieren**: `SCHEDULE_EXACT_ALARM` als Reminder/Countdown-App deklarieren
   (Fallback auf `setAndAllowWhileIdle` ist implementiert); `POST_NOTIFICATIONS` (Laufzeitfreigabe) ; `RECEIVE_BOOT_COMPLETED`
7. Tracks: internal → **closed testing (≥12 Tester, 14 aufeinanderfolgende Tage opted-in — Pflicht bei
   Privatkonto; Opt-out startet die 14 Tage neu, Tester sollen die App installiert und genutzt haben)** →
   pre-launch report (checkt edge-to-edge/large-screen) → production (staged rollout, z. B. 10 % → 100 %;
   versionCode jeweils erhöhen — nächster Release versionCode 8 / v1.7)

## Store-Assets (fertig in `assets/store/`)
- `icon-512.png` — 512×512 PNG (aus App-Icon gerendert)
- `feature-graphic-1024x500.png` — 1024×500 PNG
- Screenshots (echtes Gerät, Android 17 — Liste mit Demo-Reise, Formular, ausgefülltes
  Formular, DatePicker, Widgets und Widget-Konfiguration):
  - `screenshots/phone/01..07-*.png` — 1080×2400 (POCO X3 Pro, crDroid 13.2, v2.0.2;
    Gerät/OS/Launcher: [`docs/DEVICE.md`](../DEVICE.md))
  - Tablet-Shots (2560×1600, ehemals `screenshots/tablet/`) wurden 2026-12 entfernt — bei Bedarf neu aufnehmen
  - EN-Varianten: gleiche Shots genügen (UI ist deutsch; Listing-Texte siehe unten)
- **Fastlane-Listing** `fastlane/metadata/android/{de-DE,en-US}/`: title (29/28 Zeichen, Limit 30),
  short_description (58/64, Limit 80), full_description, `images/icon.png` (512×512),
  `images/featureGraphic.png` (1024×500), `images/phoneScreenshots/` (7× 1080×2400).
  Tablet-Shots (`tenInchScreenshots/`) entfernt.

## Store-Listing

**DE Titel** (30): Fernweh — Reise-Countdown
**DE Kurzbeschreibung** (80): Countdown bis zur nächsten Reise — direkt auf dem Homescreen.
**DE Langbeschreibung** (Auszug):
> Fernweh zeigt auf deinem Android-Homescreen einen Countdown bis zur nächsten Reise:
> „Noch X Tage · HH:MM“ plus Abflugzeit — mit Foto des Reiseziels als Widget-Hintergrund.
>
> • Mehrere Reisen verwalten, Widget wählt automatisch die nächste
> • Abflug-Erinnerung als lokale Benachrichtigung (aus / am Abflugtag / 1–7 Tage vorher)
> • Live-Update alle 30 Sekunden, auch nach Neustart
> • 100 % lokal & datensparsam: kein INTERNET-Zugriff, keine Tracker, kein Konto

**EN Title**: Fernweh — Travel Countdown
**EN Short**: Countdown to your next trip — right on your home screen.
**EN Long**: see German (translate) — widget countdown, per-trip photo, local notifications, fully offline.

## Nach dem Release
Badge: `https://img.shields.io/badge/Google_Play-...` bzw. offizielles Play-Badge
(https://play.google.com/intl/en_us/badges/) in README + Profil-README einbauen.
