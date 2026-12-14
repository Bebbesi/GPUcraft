# attributes — MC 26.4 Port

- **Modrinth slug:** `attributes` (`puffish_attributes`)
- **License:** `LGPL-3.0-only` (verified in repo `LICENSE.txt`)
- **Upstream repo:** `https://github.com/pufmat/attributesmod`
- **Branch / Commit:** `26.1` @ `109835f`
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\puffish_attributes-0.8.3-26.4-neoforge.jar`
- **Build environment:** Temurin JDK 25, Gradle `9.4.0` (wrapper), NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Result:** `BUILD SUCCESSFUL in 37s` (0 errors, `checkstyleMain` passed)
- **Patch:** `changes.patch.txt` (UTF-8, relative paths)
- **Summary of changes:**
  1. `settings.gradle.kts`: bumped ModDevGradle `2.0.140` -> `2.0.150`, scoped build to `include("NeoForge")` (avoiding Fabric Loom).
  2. `gradle.properties`: `minecraft_version=26.4`, added `org.gradle.daemon=false`.
  3. `NeoForge/gradle.properties`: `neoforge_version=26.4.0.32-beta`.
  4. `NeoForge/build.gradle.kts`: upgraded Java target to `25`, inlined `generateAttributes` task and `Common/src/main/{java,resources}`.
  5. `Common/src/main/java/net/puffish/attributesmod/mixin/ApplyBonusCountMixin.java`: `context.getOptionalParameter(...)` -> `context.getOptional(...)`.
