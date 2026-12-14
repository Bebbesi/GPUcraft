# Immersive Machinery (`immersive-machinery`)

- **Upstream MC:** `26.2` (`Luke100000/ImmersiveMachinery`, branch `26.2`)
- **Target MC:** `26.4` / NeoForge `26.4.0.32-beta` / JDK 25 / Gradle `9.9.4` / ModDevGradle `2.0.150`
- **License:** `GPL-3.0-or-later`
- **Static GL/GLFW scan:** **0 hits** (fixed `KeyBindings.java`: `GLFW.GLFW_KEY_H` -> `InputConstants.KEY_H`)
- **Status:** **MIGRATED / NOT YET BUILT**

Build files migrated and `GLFW` import removed from `common/src/main/java/immersive_machinery/client/KeyBindings.java`. `immersive_aircraft` (`immersive_aircraft-neoforge-26.4-SNAPSHOT.jar`) is now built by `w6-gameplay-263` (#76) so this mod can be wired via `files(...)` / `mavenLocal()` in the next pass. Patch saved in `changes.patch.txt`.
