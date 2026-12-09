# Changelog — Fernweh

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
- GitHub Actions: signierte APK als Release-Asset bei Tag `v*` (für Obtainium)
- Doku: README, AGENTS.md, .gitignore, .gitattributes (eol=lf)

## v1.0 — 2026-12-08 (versionCode 1)
- Initiales Widget: Countdown bis zur Reise (sekündlich), globales Hintergrundbild, Einstellungs-App
