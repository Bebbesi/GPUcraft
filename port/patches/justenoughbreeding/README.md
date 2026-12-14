# justenoughbreeding — MC 26.4 Port

- **Modrinth slug:** `justenoughbreeding`
- **License:** `MIT` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/Christofmeg/JustEnoughBreeding`
- **Branch / Commit:** `26.3` @ `fb465b8`
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\justenoughbreeding-neoforge-26.4-3.4.1.jar`
- **Build environment:** Temurin JDK 25, Gradle `9.7.0` (wrapper), NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, ModDevGradle `2.0.150`
- **Result:** `BUILD SUCCESSFUL in 19s` (0 errors, 20 `EnvType.CLIENT` warnings from compileOnly REI annotations)
- **Patch:** `changes.patch.txt` (UTF-8, relative paths)
- **Summary of changes:**
  1. `build.gradle`: bumped ModDevGradle `2.0.148` -> `2.0.150`.
  2. `gradle.properties`: bumped MC/NeoForge/NeoForm to `26.4`, `26.4.0.32-beta`, `26.4-1`.
  3. `neoforge/gradle.properties`: bumped `jei_version` `31.+` -> `32.4.0.8`.
  4. `settings.gradle`: commented out `include('fabric')`.
  5. `common/.../CommonClientUtils.java`: `InventoryScreen.extractEntityInInventoryFollowsMouse` -> `EntityPortraitWidget.extractEntityInInventoryFollowsMouse` (8-arg signature).
  6. `neoforge/.../JEIUtils.java`: `DyeColor.BLACK.getTextColor()` -> `0xFF000000`.
  7. `neoforge/.../REIUtils.java`: added `@Override public void extractRenderState(GuiGraphicsExtractor)` forwarding to child buttons.
