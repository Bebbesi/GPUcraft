# Repurposed Structures - NeoForge (`repurposed-structures-forge`)

- **Upstream MC:** `26.3` (`TelepathicGrunt/RepurposedStructures`, branch `26.3`)
- **Target MC:** `26.4` / NeoForge `26.4.0.32-beta` / JDK 25 / Gradle `9.9.4` / ModDevGradle `2.0.150`
- **License:** `LGPL-3.0-only`
- **Static GL/GLFW scan:** **0 hits**
- **Status:** **MIGRATED / NOT YET BUILT**

Build files migrated (`gradle.properties`, `build.gradle`, `gradle-wrapper.properties`, disabled `:fabric` and `net.fabricmc.fabric-loom-companion` in `settings.gradle` / `common/build.gradle`). Final `:neoforge:build` was aborted on batch finalization after Gradle cache lock contention on the shared host. Patch saved in `changes.patch.txt`.
