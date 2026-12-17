# ae2 (Applied Energistics 2) — MC 26.4

- **Modrinth slug:** `ae2` (Modrinth lists `LicenseRef-Multiple`; repo `LICENSE` is **GNU LGPL v3.0**)
- **Upstream repo:** `https://github.com/AppliedEnergistics/Applied-Energistics-2`
- **Branch / Commit:** `26.4` @ `f8d3f78`
- **Outcome:** `PASS` (built directly from official `26.4` branch with **zero patches**)
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\appliedenergistics2-26.4.0-homebaked.jar` (8,426,468 bytes)
- **Build environment:** Temurin JDK 25 (`25.0.5.1+2`), Gradle `9.9.4`, upstream pinned `neoforge_version=26.4.0.21-beta`, `guideme_version=26.4.1-alpha`, `jei_version=32.3.0.7`
- **Build command:** `gradle jar --no-daemon --no-configuration-cache "-Pversion=26.4.0-homebaked"`
- **Result:** `BUILD SUCCESSFUL in 6m 47s` (0 errors; 7 deprecation/removal warnings in `:compileJava`, 5 in `:compileClientJava`)
- **Bytecode GL/GLFW scan:**
  - `org/lwjgl/opengl/`: `0`
  - `GlStateManager`: `0`
  - `org/lwjgl/glfw/`: `0`
  - `RenderSystem`: `1` (`appeng/client/renderer/spatialstorage/SpatialStorageSkyRenderer.class`, MC 26.4 native API)
- **Notes:**
  - No source modifications required; no `changes.patch.txt` needed.
  - Note: built against upstream `neoforge_version=26.4.0.21-beta` (runtime server/client test against `26.4.0.32-beta` still recommended).
