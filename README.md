<p align="center">
  <a href="https://github.com/susertux/fernweh"><img src="assets/fernweh-banner.svg" alt="Fernweh" width="560"></a>
</p>

# Fernweh — Reise-Countdown fürs Home-Screen-Widget

Android-App (Kotlin) mit Home-Screen-Widget, das den Countdown bis zur nächsten Reise anzeigt
(„Noch X Tage · HH:MM") — inklusive Abflugzeit und Hintergrundbild des Reiseziels.
100 % lokal: kein INTERNET-Permission, kein Tracking. [Apache-2.0-Lizenz](LICENSE).

<p align="center">
  <a href="LICENSE"><img src="assets/badge-license.svg" alt="Lizenz: Apache-2.0" height="80"></a>&nbsp;&nbsp;
  <a href="https://github.com/susertux/fernweh/releases/latest"><img src="assets/badge-release.svg" alt="Release: v2.0.2" height="80"></a>&nbsp;&nbsp;
  <a href="https://github.com/susertux/fernweh/releases/latest"><img src="assets/badge-artifacts.svg" alt="Artefakte: APK und AAB" height="80"></a>
</p>

<p align="center">
  <a href="https://github.com/susertux/fernweh/releases/latest"><img src="assets/badge-github.svg" alt="Download from GitHub Releases" height="80"></a>&nbsp;&nbsp;
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/susertux/fernweh"><img src="assets/badge-obtainium.svg" alt="Fernweh mit Obtainium hinzufügen" height="80"></a>&nbsp;&nbsp;
  <a href="https://fdroid.link/#https://fdroid.haustein.cc/repo?fingerprint=06B735F0299A2A6B66717B9D9BF39A2A0507904BA539F1474C2FFB4958706F36"><img src="assets/badge-fdroid.svg" alt="Eigenes F-Droid-Repo hinzufügen" height="80"></a>
</p>

Signing-Zertifikat der Release-APKs (verify mit `apksigner verify --print-certs`):
`SHA-256: 221ccf45f1f12cce90167b6da759b8d43c31ee2e6ac6d710963d7242cce54e51`

<p align="center">
  <img src="assets/store/screenshots/phone/01-list.png" width="200" alt="Reiseliste">&nbsp;
  <img src="assets/store/screenshots/phone/03-form-filled.png" width="200" alt="Reise bearbeiten">&nbsp;
  <img src="assets/store/screenshots/phone/05-widget.png" width="200" alt="Countdown-Widget auf dem Homescreen">&nbsp;
  <img src="assets/store/screenshots/phone/06-beide-widgets.png" width="200" alt="Beide Widgets auf dem Homescreen">
</p>

## Download & Installation

- **APK direkt**: signierte `app-release.apk` unter [Releases](https://github.com/susertux/fernweh/releases/latest)
  herunterladen — installieren durch Öffnen der Datei auf dem Gerät (Sideload).
- **Automatische Updates mit [Obtainium](https://github.com/ImranR98/Obtainium)**: der Button oben
  (HTTPS-Redirect auf `obtainium://add/https://github.com/susertux/fernweh`; auf dem Handy mit installiertem
  Obtainium öffnet sich direkt „App hinzufügen", sonst landet man bei „Obtainium installieren") fügt dieses
  Repo in Obtainium hinzu — neue Releases werden automatisch erkannt und installiert. Direkter Deep-Link
  zum Kopieren: `obtainium://add/https://github.com/susertux/fernweh`
- **Eigenes F-Droid-Repo**: `https://fdroid.haustein.cc/repo` — in F-Droid unter
  **Einstellungen → Paketquellen → +** hinzufügen und den Fingerprint bestätigen:
  `SHA-256: 06:B7:35:F0:29:9A:2A:6B:66:71:7B:9D:9B:F3:9A:2A:05:07:90:4B:A5:39:F1:47:4C:2F:FB:49:58:70:6F:36`.
  Eigenes, nicht kuratiertes Repo des Autors (überbrückt die Wartezeit auf die
  Haupt-Repo-Aufnahme) — gleiche App-Signatur, Updates über alle Wege möglich.
  Auf dem Handy öffnet der **F-Droid-Button oben** (fdroid.link-Deep-Link) direkt den
  Dialog „Paketquelle hinzufügen" mit vorausgefülltem Fingerprint.
  Publish-Prozess und Repo-Doku: [`susertux/fernweh-fdroid`](https://github.com/susertux/fernweh-fdroid).
- **Wichtig bei Updates**: nur Releases derselben Signatur installieren (siehe Zertifikat oben) —
  wechselt die Signatur, muss die App deinstalliert werden und Reisen/Widget gehen verloren.
  Nie eine Debug-APK über eine bestehende Installation spielen.
- **Verteilung ausschließlich FOSS**: GitHub Releases + Obtainium + eigenes F-Droid-Repo
  (`fdroid.haustein.cc/repo`); Aufnahme ins F-Droid-Hauptrepo beantragt (frühestens 2027-06-08
  wegen der 6-Monats-Regel) — kein Google Play.
- Bei sehr alten Versionen (vor v1.5) einmalig deinstallieren und neu einrichten — Details siehe [CHANGELOG.md](CHANGELOG.md).

## Funktionen

- **Mehrere Reisen verwalten**: Reiseliste in der App; über den Button
  **„+ Neue Reise"** klappt das Formular zum Anlegen auf (Bearbeiten durch
  Antippen einer Reise, „Abbrechen" ohne Speichern).
  Das Widget wählt automatisch die **nächste anstehende Reise** — oder beim Platzieren
  im Config-Dialog eine **feste Reise pro Widget** (mehrere Widgets = mehrere Reisen).
- **Home-Screen-Widget** (4x2 Zellen, skalierbar): zeigt Reiseziel, Countdown
  („Noch X Tage · HH:MM") und Abflugzeitpunkt („Abflug: dd.MM.yyyy, HH:mm").
- **Pro Reise eigenes Hintergrundbild**: Foto pro Reise aus der Galerie als
  Widget-Hintergrund der jeweiligen Reise (mit dunklem Scrim für lesbaren Text).
  Ohne Bild: blauer Verlauf.
- **Einstellungs-App**: Reiseziel-Name, Abflugdatum/-uhrzeit (DatePicker + TimePicker),
  optional **Rückflugdatum**, Hintergrundbild wählen, speichern. Tippen auf das Widget
  öffnet die App.
- **Live-Update**: alle 30 s, auch nach Geräte-Neustart.
- **Zustände**: keine Reise konfiguriert → Hinweis „In der App einrichten";
  Abflug erreicht → „Los geht's!“ (erste 24 h), danach Count-Up „Seit X Tagen unterwegs“;
  mit Rückflugdatum: vor Ort Countdown bis Rückflug („Rückflug: dd.MM.yyyy, HH:mm“),
  danach „Seit X Tagen zurück“.
- **Abflug-Erinnerung** als lokale Benachrichtigung, je Reise konfigurierbar
  (aus / am Abflugtag / 1–7 Tage vorher).

## Screenshots

Alle Shots von einem echten Gerät (POCO X3 Pro, crDroid 13.2 / Android 17,
Fernweh v2.0.2) in `assets/store/screenshots/phone/`; Demo-Reise „Mallorca 2099"
mit Flaggen-Hintergrund. Gerät, OS, Launcher und Update-Quellen sind in
[docs/DEVICE.md](docs/DEVICE.md) dokumentiert.

<p align="center">
  <img src="assets/store/screenshots/phone/01-list.png" width="176" alt="Reiseliste">&nbsp;
  <img src="assets/store/screenshots/phone/02-form.png" width="176" alt="Neue Reise">&nbsp;
  <img src="assets/store/screenshots/phone/03-form-filled.png" width="176" alt="Formular ausgefüllt">&nbsp;
  <img src="assets/store/screenshots/phone/04-datepicker.png" width="176" alt="Datumsauswahl">
</p>
<p align="center">
  <img src="assets/store/screenshots/phone/05-widget.png" width="176" alt="Countdown-Widget auf dem Homescreen">&nbsp;
  <img src="assets/store/screenshots/phone/06-beide-widgets.png" width="176" alt="Beide Widgets (Countdown + Liste)">&nbsp;
  <img src="assets/store/screenshots/phone/07-widget-konfig.png" width="176" alt="Config-Dialog beim Widget-Platzieren">
</p>

**Demo-Reise:** Direkt nach der Installation ist „Mallorca 2099" angelegt
(Abflug 01.05.2099, 07:00 Uhr; Rückflug 08.05.2099, 18:00 Uhr; Erinnerung 3 Tage vorher).
Hintergrund ist das mitgelieferte Demo-Bild; Ländercode und Flaggen-Fallback sind
Spanien (`es`), Reiseziel Mallorca. Einfach löschen oder bearbeiten — sie wird nur
einmalig angelegt.

## Nutzung

1. App **Fernweh** öffnen.
2. Reiseziel eingeben (z. B. „Mallorca 2027").
3. „Abflugdatum & -uhrzeit wählen" → Datum und Uhrzeit festlegen.
4. „Hintergrundbild wählen" → Foto aus der Galerie (Vorschau erscheint in der App).
5. „Speichern" → Widget aktualisiert sich sofort.
6. Widget platzieren: Homescreen lange drücken → „Widgets" → „Fernweh" → Vorschau
   auf den Homescreen ziehen.

## Bekannte Einschränkungen

- Das Widget aktualisiert alle 30 s — die Minutenanzeige kann daher bis zu 30 s
  „nachhängen".
- Exakte Alarme benötigen `SCHEDULE_EXACT_ALARM` (beim Sideloading automatisch
  gewährt); ohne Permission fällt der Scheduler auf einen ungenaueren Alarm zurück.
- **Entfernte Regionalcodes in Bestandsdaten:** Es gibt kein automatisches Remapping und keinen
  stillen Codeverlust. Beim Bearbeiten erscheint zunächst „Kein Land“; ohne manuelle Änderung des
  Länder-Texts bleibt der alte Code beim Speichern erhalten. Eine manuelle Eingabe oder Auswahl von
  „Kein Land“ oder einem neuen Land ersetzt den Code, auch nach einer Recreation. Ein Fokuswechsel
  überschreibt einen manuell geänderten Länder-Text nicht. Ohne eigenes Bild fällt die Flagge auf
  `widget_bg_default` zurück. Die übrigen Reisedaten bleiben unverändert.

## Datenschutz

Datenschutzerklärung: [docs/privacy.md](docs/privacy.md) — die App erhebt keine Daten
(kein INTERNET-Permission, alles lokal). Öffentliche URL der Datenschutzerklärung:
`https://github.com/susertux/fernweh/blob/main/docs/privacy.md`

## KI-Transparenz

Diese App wurde **mit Unterstützung eines KI-Tools entwickelt** (Mistral Vibe) — Code,
Doku und Build-Automatisierung wurden KI-gestützt erstellt. Alle KI-Ausgaben wurden
vom menschlichen Entwickler geprüft, bearbeitet und getestet (Unit-Tests, Lint, manuelle Läufe auf
echtem Gerät (Phone + Tablet), Reproducible-Build-Checks).

**Hintergrund:** Ein werbefreier Reise-Countdown fürs Home-Screen-Widget war nicht
verfügbar — vergleichbare Apps finanzieren sich über Werbung, Tracking oder Konten.
Fernweh entstand aus diesem eigenen Bedarf. Entwicklung, Code-Verständnis, Tests und
Releases liegen beim Autor; die KI-Assistenz war dabei Werkzeug und ersetzt keine
eigene Verantwortung für Wartbarkeit und Qualität.

## Lizenz

**[Apache License 2.0](LICENSE)** (SPDX: `Apache-2.0`) — freie Nutzung,
Veränderung und Weitergabe, auch kommerziell, unter den Bedingungen der Lizenz.

### Bildquellen (Länderflaggen)

Die 273 Flaggen in `app/src/main/assets/flags/` stammen aus
[lipis/flag-icons](https://github.com/lipis/flag-icons) 7.10.0, Commit
`800b69b1fdc022f14592d15ee4335d1db3b0f723` (`flags/4x3/<code>.svg`).
Das Ausgangsmaterial steht unter MIT; der Volltext liegt unter
[`app/src/main/assets/licenses/lipis-MIT.txt`](app/src/main/assets/licenses/lipis-MIT.txt).
Die SVGs wurden lokal mit `resvg 0.46.0 --width 320 --height 240` als
RGBA-PNG mit 320×240 Pixeln konvertiert. Weitere Hinweise stehen in
[`app/src/main/assets/flags/LICENSE.txt`](app/src/main/assets/flags/LICENSE.txt).
Die Flaggen bleiben Drittmaterial unter MIT; der eigene App-Code steht unter Apache-2.0.

## Mitmachen & Entwickler-Doku

- [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) — Build, Release-Schema, Reproducible Build, Architektur, Tests, F-Droid-Vorbereitung
- [AGENTS.md](AGENTS.md) — verbindliche Regeln für Agents/Sessions
- [CHANGELOG.md](CHANGELOG.md) — Versionshistorie und Release-Details
- [CONTRIBUTING.md](CONTRIBUTING.md) — Beitragen; [SECURITY.md](SECURITY.md) — Sicherheitslücken melden
- Fragen/Fehler: [Issues](https://github.com/susertux/fernweh/issues)

---

*Dokumentation zuletzt aktualisiert: 2026-12-30*
*Versionshistorie und Release-Details: [CHANGELOG.md](CHANGELOG.md)*
