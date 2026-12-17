# get-it-together-drops — MC 26.4 Port

- **Modrinth slug:** `get-it-together-drops`
- **License:** `MIT` (verified in repo `LICENSE.md`)
- **Upstream repo:** `https://github.com/bl4ckscor3/GetItTogetherDrops`
- **Branch / Commit:** `neoforge/26.1.1` @ `18578b4`
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\getittogetherdrops-neoforge-26.4-1.4.jar`
- **Build environment:** Temurin JDK 25 (`25.0.5.1+2`), Gradle `9.9.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Result:** `BUILD SUCCESSFUL in 20s` (0 errors, 0 warnings)
- **Bytecode GL/GLFW/RenderSystem scan:** `CLEAN (0 hits)`
- **Patch:** `changes.patch.txt` (UTF-8, relative paths)
- **Summary of changes:**
  1. `build.gradle`: bumped ModDevGradle `2.0.141` -> `2.0.150`, NeoForge `26.1.1.8-beta` -> `26.4.0.32-beta`, `archivesName` -> `getittogetherdrops-neoforge-26.4`.
  2. `gradle.properties`: set `org.gradle.daemon=false`.
  3. `GetItTogetherDrops.java`: `ModConfig.Type.SERVER` -> `ModConfig.Type.SYNCED` (renamed in FML `13.0.0`).
