# Datenschutzerklärung — Fernweh

**Stand: 2026-12-10**

Fernweh erhebt, übermittelt und speichert **keine personenbezogenen Daten**.

- Die App besitzt **kein INTERNET-Permission** und führt keine Netzwerkzugriffe aus
  (zusätzlich `network_security_config.xml` mit `cleartextTrafficPermitted="false"`).
- Reiseliste (Name, Abflugzeitpunkt, Erinnerung) und Hintergrundbilder bleiben
  **lokal auf dem Gerät** (SharedPreferences bzw. interne Dateien).
- `android:allowBackup="false"`: keine Cloud-Sicherung der App-Daten.
- Benachrichtigungen (Abflug-Erinnerung) werden **lokal** über `AlarmManager`
  erzeugt — kein Push-Dienst, keine Server.
- Es gibt keine Analyse, Werbung, Tracker oder Crash-Reports von Drittanbietern.

Veröffentlicht unter: <https://github.com/susertux/fernweh/blob/main/docs/privacy.md>
(GitHub Pages ist im aktuellen Repo-Plan nicht verfügbar — die Blob-/Raw-URL
`https://raw.githubusercontent.com/susertux/fernweh/main/docs/privacy.md` ist
für Play/F-Droid als Policy-URL ausreichend.)

Kontakt: siehe Repo-Profil (github.com/susertux/fernweh).
