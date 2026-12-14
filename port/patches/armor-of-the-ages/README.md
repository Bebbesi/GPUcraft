# armor-of-the-ages — MC 26.4 Port

- **Modrinth slug:** `armor-of-the-ages` (`armoroftheages`)
- **License:** `MIT` (verified in repo `LICENSE.md`)
- **Upstream repo:** `https://github.com/Dawn-of-Time-Project/armoroftheages`
- **Branch / Commit:** `26.3` @ `fd48e2e`
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\armoroftheages-neoforge-26.4-1.8.0.jar`
- **Build environment:** Temurin JDK 25, Gradle `9.6.0` (wrapper), NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, ModDevGradle `2.0.150`
- **Result:** `BUILD SUCCESSFUL in 26s` (0 errors, javadoc warnings only)
- **Patch:** `changes.patch.txt` (UTF-8, relative paths)
- **Summary of changes:**
  1. `build.gradle`: bumped ModDevGradle `2.0.148` -> `2.0.150`, removed `:fabric` from `configure([...])`.
  2. `settings.gradle`: commented out `include("fabric")`.
  3. `gradle.properties`: bumped MC/NeoForge/NeoForm to `26.4`, `26.4.0.32-beta`, `26.4-1`.
  4. `neoforge/.../ArmorOfTheAgesForge.java`: `event.createProvider(LootModifierProvider::new)` -> `event.addProvider(output -> new LootModifierProvider(output, event.registries()))`.
  5. `neoforge/.../ArmorOfTheAgesLootModifier.java`: `Mth.clamp(...)` -> `Math.clamp(...)`.
  6. `neoforge/.../LootModifierProvider.java`: `super(output, registries, Constants.MOD_ID)` -> `super(output, registries)`.
