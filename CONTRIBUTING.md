# Beitragen zu Fernweh

Issues und Pull Requests sind willkommen.

Bitte beachte:

- **Lizenz**: Beiträge stehen unter [Apache-2.0](LICENSE) (SPDX-Header `Apache-2.0` in eigenen Kotlin-Quelldateien); Drittcode behält seine jeweilige Lizenz.
- **Regeln für Agents/Sessions**: [AGENTS.md](AGENTS.md) — Build-/Test-Kommandos,
  Konventionen, Release-Routine.
- **UI-Texte** liegen zentral und deutsch in `app/src/main/res/values/strings.xml`.
- **Tests**: Logikänderungen bitte mit Unit-Tests
  (`./gradlew :app:testDebugUnitTest` bzw. `.\gradlew.bat :app:testDebugUnitTest`).
- **Widget-Rendering** nur mit RemoteViews-kompatiblen Views (siehe AGENTS.md).
- **Keine Secrets committen**: `keystore.properties`, `keystore/`, `local.properties`
  sind gitignored.
- **Sicherheitslücken** bitte nicht öffentlich melden — siehe [SECURITY.md](SECURITY.md).
