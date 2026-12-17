# Immersive Machinery (`immersive-machinery`)

- **Upstream MC:** `26.2` (`Luke100000/ImmersiveMachinery`, branch `26.2`)
- **Target MC:** `26.4` / NeoForge `26.4.0.32-beta` / JDK 25 / Gradle `9.9.4` / ModDevGradle `2.0.150`
- **License:** `GPL-3.0-or-later`
- **Static GL/GLFW source scan:** **0 hits** (`KeyBindings.java`: `GLFW.GLFW_KEY_H` -> `InputConstants.KEY_H`)
- **Status:** **MIGRATED / READY TO BUILD** — stopped on coordinator ping (#94) before running `:neoforge:build`.
- **Changes staged:**
  - `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `common/src/main/java/immersive_machinery/client/KeyBindings.java`.
  - `settings.gradle`: removed `fabric` from `include(...)`.
  - `common/build.gradle` & `neoforge/build.gradle`: wired `immersive_aircraft` to `files(rootProject.file("../../port-26-jars/immersive_aircraft-neoforge-26.4-SNAPSHOT.jar"))`.
- **Patch:** `changes.patch.txt` (3,253 bytes, UTF-8 no BOM, `NUL=False`, `abs_hdr=0`).
