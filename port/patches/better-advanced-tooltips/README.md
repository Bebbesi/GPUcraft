# better-advanced-tooltips — MC 26.4 Port

- **Modrinth slug:** `better-advanced-tooltips`
- **License:** `MIT` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/latvian-dev/better-advanced-tooltips`
- **Branch / Commit:** `2603` @ `bc60d25`
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\better-advanced-tooltips-2604.1.1-local.1797281639.jar`
- **Build environment:** Temurin JDK 25, Gradle `9.2.0` (wrapper), NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Result:** `BUILD SUCCESSFUL in 41s` (0 errors)
- **Patch:** `changes.patch.txt` (UTF-8, relative paths)
- **Summary of changes:**
  1. `build.gradle`: bumped ModDevGradle `2.0.148` -> `2.0.150`.
  2. `gradle.properties`: bumped `mod_version` `2603.1.1` -> `2604.1.1`, `neoforge_version` `26.3.0.76` -> `26.4.0.32-beta`.
  3. `BATClientEventHandler.java`: `bucket.content` -> `bucket.getContent()`, `SpawnEggItem.getType(stack)` -> `TypedEntityData.getType(stack)`.
