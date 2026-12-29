# Datenschutzerklärung — Fernweh

**Stand: 2026-12-29**

Fernweh arbeitet ohne eigene Server und überträgt **keine personenbezogenen Daten im Hintergrund**.

- Die App besitzt **kein INTERNET-Permission** und führt keine Netzwerkzugriffe aus
  (zusätzlich `network_security_config.xml` mit `cleartextTrafficPermitted="false"`).
- Reiseliste (Name, Abflugzeitpunkt, Erinnerung) und Hintergrundbilder werden standardmäßig
  **lokal auf dem Gerät** gespeichert (SharedPreferences bzw. interne Dateien).
- Nur wenn du ausdrücklich **„Liste exportieren“** aufrufst, wird die JSON-Liste in den
  Download-Ordner geschrieben oder über den Teilen-Dialog an eine von dir gewählte App
  übergeben. Dabei verlässt sie den privaten App-Speicher. Hintergrundbilder werden nicht
  exportiert. Beim Import liest die App eine von dir ausgewählte JSON-Datei und fragt vor
  dem Ersetzen der vorhandenen Liste nach einer Bestätigung.
- `android:allowBackup="false"`: keine Cloud-Sicherung der App-Daten.
- Benachrichtigungen (Abflug-Erinnerung) werden **lokal** über `AlarmManager`
  erzeugt — kein Push-Dienst, keine Server.
- Es gibt keine Analyse, Werbung, Tracker oder Crash-Reports von Drittanbietern.

Veröffentlicht unter: <https://github.com/susertux/fernweh/blob/main/docs/privacy.md>
(GitHub Pages ist im aktuellen Repo-Plan nicht verfügbar — die Blob-/Raw-URL
`https://raw.githubusercontent.com/susertux/fernweh/main/docs/privacy.md` ist
für Play/F-Droid als Policy-URL ausreichend.)

Kontakt: siehe Repo-Profil (github.com/susertux/fernweh).
