# LUDO NIGHT - BY ROOHU

Everything is in this one folder (no sub-folders).

- `*.kt` source files (engine, UI, tests). Files ending in `Test.kt` / `TestSupport.kt` are unit tests.
- `AndroidManifest.xml`
- `<folder>__<name>.xml` = Android resource. `values__strings.xml` becomes `res/values/strings.xml`
  (`mipmap-anydpi-v26__ic_launcher.xml` -> `res/mipmap-anydpi-v26/ic_launcher.xml`). `build.gradle.kts` does this on every build.
- `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`

Build: open this folder in Android Studio (JDK 17) and Build > Build APK, or run `gradle assembleDebug` (Gradle 8.9+).
Modes: Quick Play, Pass & Play (2-4), Vs Computer (Easy/Medium/Hard). Offline only.
