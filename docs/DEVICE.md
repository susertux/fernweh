# Geräte- und OS-Stand der Screenshots

Die Screenshots `01`–`07` wurden am **2026-12-30** direkt per `adb` auf einem
echten Gerät aufgenommen. Die folgenden Werte beschreiben den Stand zum
Aufnahmezeitpunkt, nicht eine dauerhaft feste ROM-Version.

## Gerät

| Merkmal | Ausgelesener Wert |
|---|---|
| Marktname | `POCO X3 Pro` (`ro.product.marketname`) |
| Modell | `M2102J20SG` |
| Hersteller / Marke | `Xiaomi` / `POCO` |
| Gerät / Produkt | `vayu` |
| Display | `1080x2400`, Dichte `410` |

## Installiertes ROM und Android

**crDroid ist aktiv.** crDroid-Release und Android-Basis werden über
unterschiedliche Properties ausgewiesen:

| Property | Wert | Bedeutung |
|---|---|---|
| `ro.crdroid.device` | `vayu` | crDroid-Gerätezweig |
| `ro.crdroid.version` | `17.0` | Android-Basis |
| `ro.crdroid.build.version` | `13.2` | crDroid-Release |
| `ro.crdroid.display.version` | `v13.2-20261222` | Installierter Build vom 22.12.2026 |
| `ro.build.version.release` | `17` | Installierte Android-Version |
| `ro.build.version.sdk` | `37` | Android-API-Level |
| `ro.build.version.security_patch` | `2026-12-01` | Sicherheitspatchstand |
| `ro.build.id` | `CP2A.260605.016` | Build-ID |
| `ro.build.display.id` | `CP2A.260605.016 release-keys` | Anzeige-Build-ID |
| `ro.build.version.incremental` | `48` | Inkrementeller Build-Zähler |
| `ro.build.date` | `Tue Dec 22 02:49:28 UTC 2026` | Build-Zeitpunkt |
| `ro.build.type` / `ro.build.tags` | `user` / `release-keys` | Build-Typ / Tags |

Kernel:

```text
Linux localhost 4.14.357-perf-g2a10d4902a4b #1 SMP PREEMPT Tue Dec 22 07:47:11 EET 2026 aarch64 Toybox
```

Fingerprint:

```text
POCO/vayu_global/vayu:13/RKQ1.200826.002/V14.0.3.0.TJUMIXM:user/release-keys
```

**Wichtig:** Der Fingerprint bezeichnet die POCO-/Vendor-Basis mit Android 13
und `V14.0.3.0.TJUMIXM`, nicht die installierte Android-Version. Maßgeblich
sind `ro.build.version.release=17` und die `ro.crdroid.*`-Werte oben.

## App und Launcher

| Komponente | Stand beim Aufnahmetermin |
|---|---|
| Fernweh | `dev.susertux.fernweh`, versionName `2.0.2`, versionCode `35`, minSdk `26`, targetSdk `37` |
| Launcher | `com.android.launcher3/.uioverrides.QuickstepLauncher` |
| Launcher-Version | versionName `17`, versionCode `37`, minSdk/targetSdk `37` |

## Screenshot-Serie

- Sieben unbearbeitete Original-PNGs in **1080×2400**, ohne Crop oder Composite.
- Ausschließlich Demo-Inhalte, insbesondere **„Mallorca 2099“**; keine echten
  Reisen, Termine, GPS-Daten oder Benachrichtigungen.
- Der Launcher war für die Aufnahmen aufgeräumt. Temporär ausgeblendete
  Statusleisten-Symbole wurden danach wieder aktiviert.
- `07-widget-konfig.png` zeigt den echten Dialog bei der **Ersteinrichtung**
  eines Widgets. Der Launcher zeigt dabei den noch nicht eingerichteten
  Widget-Platzhalter einschließlich Resize-Punkten. Ein späterer
  Reconfigure-Eintrag wird von diesem Launcher nicht angeboten.

## Offizielle Update-Quellen

- crDroid-Geräteseite für **POCO X3 Pro (vayu), crDroid 13 / Android 17**:
  https://crdroid.net/vayu/13
- Offizieller Dateiordner für `vayu/13.x`:
  https://sourceforge.net/projects/crdroid/files/vayu/13.x/
- Zum dokumentierten Stand passender Dateiname:
  `crDroidAndroid-17.0-20261222-vayu-v13.2.zip`

Künftige Builds sind dort anhand von Version und Datum im Dateinamen
nachprüfbar. Bei einer späteren Fehleranalyse den Ist-Zustand **erneut
auslesen**, statt anzunehmen, dass `v13.2-20261222` noch installiert ist.

## Erneut prüfen

```bash
adb shell getprop ro.product.marketname
adb shell getprop ro.product.model
adb shell getprop ro.crdroid.display.version
adb shell getprop ro.crdroid.build.version
adb shell getprop ro.crdroid.version
adb shell getprop ro.build.version.release
adb shell getprop ro.build.version.sdk
adb shell getprop ro.build.version.security_patch
adb shell getprop ro.build.date
adb shell getprop ro.build.fingerprint
adb shell uname -a
adb shell dumpsys package dev.susertux.fernweh
```
