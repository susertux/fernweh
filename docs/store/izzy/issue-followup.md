# IzzyOnDroid — Folgetext für neues App-Inclusion-Issue

Issue #1084 wurde geschlossen mit dem Hinweis, das dedizierte Template
„App Inclusion Request" zu verwenden (`.forgejo/issue_template/app-inclusion-request.yaml`),
inkl. AI-Disclosure und Fastlane-Ordner (jetzt im Repo: `fastlane/metadata/android/{de-DE,en-US}/`).

Neues Issue anlegen: https://codeberg.org/IzzyOnDroid/repodata/issues/new?template=app-inclusion-request.yaml
Titel: `[AppRequest] Fernweh`

## Ausgefülltes Template

**Guidelines**
- [x] I am the developer of the app.
- [x] The app complies with the App Inclusion Policy (MIT, FOSS, no non-free deps; AI usage disclosed below).
- [x] The app is not already listed in the repo or issue tracker. (erstes Issue #1084 wurde geschlossen — nur Template-Wechsel)
- [x] The Fastlane folder is available in the app's repo: `fastlane/metadata/android/{de-DE,en-US}/` (title, short/full description, icon, phone + 7" screenshots)

**App meta-data**
- Link to the source code: https://github.com/susertux/fernweh
- Link to app in another app store: — (noch nicht; GitHub Releases: https://github.com/susertux/fernweh/releases)
- License used: MIT
- Categories: Time
- Summary: Reise-Countdown als Home-Screen-Widget: „Noch X Tage · HH:MM“ bis zum Abflug, mit Foto des Reiseziels als Hintergrund. 100 % lokal, keine Tracker.
- Description: Android-App (Kotlin) mit Home-Screen-Widget für den Countdown bis zur nächsten Reise (Tage + HH:MM, Abflugzeit, Hintergrundbild pro Reise). Mehrere Reisen verwaltbar, Abflug-Erinnerung als lokale Notification (konfigurierbar), Live-Update alle 30 s. Demo-Reise „Mallorca 2099“ wird beim ersten Start automatisch angelegt. Kein INTERNET-Permission, keine Dritt-SDKs, `allowBackup=false`. Reproducible Builds (CI vs. lokal bit-identical verifiziert). Signierte Releases (APK + AAB) bei jedem GitHub-Tag v*.

**Technical instructions**
- Build instructions:
  ```
  git clone https://github.com/susertux/fernweh.git && cd fernweh
  # JDK 17+, Android SDK (platform android-37.2, build-tools 37.0.0 via local.properties sdk.dir)
  ./gradlew :app:assembleRelease        # -> app/build/outputs/apk/release/app-release.apk (unsigned ohne keystore.properties)
  ./gradlew :app:bundleRelease          # -> app/build/outputs/bundle/release/app-release.aab
  ./gradlew :app:testDebugUnitTest      # Unit-Tests
  ```
  CI (GitHub Actions) baut bei Tag v* signierte APK + AAB: `.github/workflows/release.yml`

**AI Tools Usage**
- Assistance Level: **Dominant – Most code or content was "AI"-generated**
- "AI" Tool(s): Mistral Vibe (vibe@mistral.ai)
- What did the tools help with: Full app development (Kotlin code, Gradle config, CI workflow, docs, tests), code review, emulator test automation, reproducible-build verification. The human developer reviewed and edited all AI-generated outputs and ran manual tests (unit tests, lint, emulator runs on phone + tablet, tag-clone reproducibility checks) and manually verified all changes.
- AI Accountability: [x] human reviewed/edited all AI outputs; [x] human ran manual tests and verified all changes

**Further Notices**
- Erstes Issue #1084 (plain text) wurde geschlossen, weil das Template fehlte — dieses Issue folgt dem offiziellen Template.
- Fertige fdroid-Metadata liegt bei: `docs/store/izzy/dev.susertux.fernweh.yml` (github-release method, AllowedAPKSigningKeys = 221ccf45f1f12cce90167b6da759b8d43c31ee2e6ac6d710963d7242cce54e51)
