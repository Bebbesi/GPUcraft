# libipn — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

- **Source:** `https://codeberg.org/Inventory-Profiles-Next-Mod/libIPN` (`master`, native `libIPN:neoforge-26.4`)
- **License:** `AGPL-3.0-or-later`
- **Side:** Client-only
- **Status:** **BUILT & GL-CLEAN** (with JDK 25 / Gradle `9.9.3` / NeoForge `26.4.0.32-beta`, default `~/.gradle` cache)
- **Jar:** `_build/port-26-jars/libIPN-neoforge-26.4-6.10.0-SNAPSHOT.jar` (copied from `libIPN-neoforge-26.4-6.10.0-SNAPSHOT-shaded.jar`, `7,837,526 B`, `327` classes, `0` GL / `0` GLFW / `0` `GlStateManager` hits; bundles Kotlin `2.4.20` + coroutines + serialization via `META-INF/jarjar/`)
- **Patch:** `changes.patch.txt` (`1,959 B`, UTF-8 no BOM, `NUL=False`, relative paths)
- **Build notes:**
  - Bumped `mod.neoforge.build.version` `26.4.0.10-beta` -> `26.4.0.32-beta`, `-Xmx16732M` -> `-Xmx4G`, trimmed `settings.gradle.kts` to `:libIPN:neoforge-26.4`.
  - `:libIPN:neoforge-26.4:assemble` and `:shadowJar` succeeded with 0 compile errors; only optional `:easyMod-JarPostProcess` failed because `advzip` is not installed.
