# Fernweh

Android-App mit Home-Screen-Widget, das den Countdown bis zur nächsten Reise anzeigt —
inklusive Hintergrundbild des Reiseziels.

## Funktionen

- **Mehrere Reisen verwalten**: Reiseliste in der App (anlegen, bearbeiten, löschen).
  Das Widget wählt automatisch die **nächste anstehende Reise**.
- **Home-Screen-Widget** (4x2 Zellen, skalierbar): zeigt Reiseziel, Countdown
  („Noch X Tage · HH:MM") und Abflugzeitpunkt ("Abflug: dd.MM.yyyy, HH:mm").
- **Hintergrundbild**: Foto des Reiseziels aus der Galerie als Widget-Hintergrund
  (mit dunklem Scrim für lesbaren Text). Ohne Bild: blauer Verlauf.
- **Einstellungs-App**: Reiseziel-Name, Abflugdatum/-uhrzeit (DatePicker + TimePicker),
  Hintergrundbild wählen, speichern. Tippen auf das Widget öffnet die App.
- **Live-Update**: alle 30 s über eine kettengesetzte `AlarmManager`-Alarmkette
  (minutengenaue Anzeige), neu gestartet nach Geräte-Neustart (`BOOT_COMPLETED`).
- **Zustände**: keine Reise konfiguriert → Hinweis „In der App einrichten";
  Abflugzeit erreicht → „Los geht's!".

## Voraussetzungen

- JDK 17+ (getestet mit Temurin 21)
- Android SDK mit Platform `android-37.2` und Build-Tools `37.0.0`
  (Pfad in `local.properties` als `sdk.dir` eintragen, z. B.
  `sdk.dir=C:\Users\<user>\AppData\Local\Android\Sdk`)
- Gradle über den Wrapper (`gradlew.bat` / `gradlew`), keine lokale Gradle-Installation nötig

## Build & Installation

```powershell
# Debug-APK bauen
.\gradlew.bat :app:assembleDebug        # Windows
./gradlew :app:assembleDebug             # Linux/macOS

# APK liegt dann hier:
app\build\outputs\apk\debug\app-debug.apk

# Auf Gerät/Emulator installieren
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

### Release-Build (signiert, minifiziert) — zum direkten Teilen

```powershell
# Keystore liegt unter keystore/fernweh-release.jks, Zugangsdaten in
# keystore.properties (gitignored — Keystore extern sichern, ohne ihn sind
# keine App-Updates möglich!)
.\gradlew.bat :app:assembleRelease   # app/build/outputs/apk/release/app-release.apk
```

Release-APK ist mit dem Keystore signiert (V2), `minifyEnabled` + `shrinkResources`
aktiv. Aktuelle Version: **1.1 (versionCode 2)**.
Verteilung ohne Store: APK direkt weitergeben und per `adb install -r` oder durch
Öffnen der Datei auf dem Gerät installieren.

### Reproduzierbare Builds

**Stand: App-Inhalt ist reproduzierbar, die APK-Datei als Ganzes nicht bit-identical.**

Verifiziert (Commit `88992f9`, lokaler Build Windows/JDK 21 vs. CI Ubuntu/JDK 17):
- Alle ZIP-Einträge der APK (classes.dex, Ressourcen, Manifest, sogar
  `META-INF/version-control-info.textproto` mit der Commit-SHA) sind **bit-identical**
- AGP setzt feste ZIP-Zeitstempel (1981-01-01) und sortiert die Einträge
- Nur der **APK-Signing-Block** (V2-Signatur) unterscheidet sich byte-weise —
  das Zertifikat ist identisch (gleicher Keystore)

Voraussetzungen für reproduzierbare Inhalte:
- Build immer aus einem **Git-Checkout des getagten Commits** (sonst steht in
  `version-control-info.textproto` statt der SHA `NO_SUPPORTED_VCS_FOUND`)
- Gepinnte Toolchain: Gradle 9.9.3 (Wrapper), AGP 9.5.3, feste Dependency-Versionen,
  `compileSdk 37.2` / `buildTools 37.0.0` — alles im Repo gepinnt
- `.gitattributes` erzwingt LF-Zeilenenden auf allen OS

Prüfung: `app-release.apk` lokal bauen und pro Eintrag hashen, mit dem Release-Asset
vergleichen (ZIP-Einträge vergleichen, nicht die Gesamtdatei — Signing-Block variiert).

### Emulator (Beispiel Pixel 8 Pro)

```powershell
avdmanager create avd -n Pixel8Pro -k "system-images;android-37.0;google_apis_playstore;x86_64" -d pixel_8_pro --force
emulator -avd Pixel8Pro
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

## Nutzung

1. App **Fernweh** öffnen.
2. Reiseziel eingeben (z. B. „Mallorca 2027").
3. „Abflugdatum & -uhrzeit wählen" → Datum und Uhrzeit festlegen.
4. „Hintergrundbild wählen" → Foto aus der Galerie (Vorschau erscheint in der App).
5. „Speichern" → Widget aktualisiert sich sofort.
6. Widget platzieren: Homescreen lange drücken → „Widgets" → „Fernweh" → Vorschau
   auf den Homescreen ziehen.

## Technik

- **Stack**: Kotlin, Android Gradle Plugin 9.5.3 (Kotlin built-in, kein separates
  Kotlin-Gradle-Plugin), Gradle Wrapper 9.9.3
- **SDK-Level**: `minSdk 26`, `targetSdk 36`, `compileSdk 37` mit `compileSdkMinor 2`
- **Package**: `com.example.reisecountdown` (applicationId — bewusst stabil halten,
  sonst verliert ein platziertes Widget die Bindung)
- **Widget**: `AppWidgetProvider` mit `RemoteViews` (`res/layout/widget_countdown.xml`),
  Provider-Info in `res/xml/widget_info.xml`
- **Aktualisierung**: `WidgetScheduler` — `setExactAndAllowWhileIdle` alle 30 s,
  Permissions `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM`, Fallback über
  `canScheduleExactAlarms()`; Neustart der Kette über `BOOT_COMPLETED`
- **Daten**: Reiseliste als JSON in SharedPreferences (`trips_json` in
  `reise_countdown.xml`, Modell: `Trip(id, name, departureMillis)`); Migration des
  alten Einzel-Reise-Formats automatisch; Bild als JPEG (max. 1280 px) im internen
  Speicher (`files/trip_bg.jpg`); Widget-Bitmap wird auf max. 560 px skaliert
  (Binder-Transaktionslimit)
- **UI-Sprache**: Deutsch (`res/values/strings.xml`)

## Projektstruktur

```
Fernweh/
├── settings.gradle.kts / build.gradle.kts / gradle.properties / gradlew.bat
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/reisecountdown/
│       │   ├── MainActivity.kt               # Einstellungs-UI
│       │   ├── CountdownWidgetProvider.kt    # Widget-Rendering (RemoteViews)
│       │   ├── WidgetScheduler.kt            # 30-s-Alarm-Kette
│       │   └── TripStorage.kt                # SharedPreferences + Bild-Datei
│       └── res/
│           ├── layout/activity_main.xml      # App-UI
│           ├── layout/widget_countdown.xml   # Widget-Layout
│           ├── xml/widget_info.xml           # AppWidget-Provider-Info
│           ├── drawable/                     # Scrim, Default-Hintergrund, Icon
│           ├── mipmap-anydpi-v26/ic_launcher.xml
│           └── values/strings.xml, colors.xml
```

## Bekannte Einschränkungen

- Das **Hintergrundbild ist global** (gilt für die jeweils nächste Reise) —
  pro-Reise-Bilder sind als Erweiterung vorgesehen.
- Das Widget aktualisiert alle 30 s — die Minutenanzeige kann daher bis zu 30 s
  „nachhängen".
- Exakte Alarme benötigen `SCHEDULE_EXACT_ALARM` (beim Sideloading automatisch
  gewährt); ohne Permission fällt der Scheduler auf `setAndAllowWhileIdle` zurück.
