# almostunified — MC 26.4 Port

- **Modrinth slug:** `almostunified`
- **Upstream repo:** `https://github.com/AlmostReliable/almostunified`
- **Branch / Commit:** `26.1` @ `f85de38`
- **License:** All Rights Reserved (PR-ready patch for upstream repository only — do not redistribute modified jar/assets)
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\almostunified-neoforge-26.4-0.0.0.jar` (265,703 bytes)
- **Build environment:** Temurin JDK 25, Gradle `9.2.1` (wrapper), NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JEI API `32.4.0.8`
- **Result:** `BUILD SUCCESSFUL in 1m 11s` (0 errors)
- **Bytecode GL/GLFW scan:** 150 classes scanned, **0 hits** (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`).
- **Patch:** `changes.patch.txt` (10,860 bytes, UTF-8 without BOM, `NUL=False`, relative paths only — `git apply` ready for upstream fork)
- **Summary of changes:**
  1. `build.gradle.kts`: bumped ModDevGradle `2.0.141` -> `2.0.150`.
  2. `gradle.properties`: `minecraftVersion = 26.4`, `neoforgeVersion = 26.4.0.32-beta`, `almostgradle.recipeViewers.jei.version = 32.4.0.8`, `almostgradle.recipeViewers.jei.minecraftVersion = 26.4`.
  3. `AlmostJEI.java`: `GuiGraphics` -> `GuiGraphicsExtractor`.
  4. `RecipeIndicator.java`: `GuiGraphics` -> `GuiGraphicsExtractor`, `blit(GuiPipeline.TEXTURED, ...)`, removed dead commented-out tooltip code referencing removed `mc.screen`.
  5. `OreConfigurationAccessor.java`: `@Mixin(AbstractOreFeature.class)`, `List<BlockReplacement> targetStates`, added `almostunified$getTargets()` getter for protected field.
  6. `WorldGenUnifier.java`: migrated from removed `ConfiguredFeature`/`OreConfiguration`/`Registries.CONFIGURED_FEATURE` to flattened MC 26.4 `Feature`/`AbstractOreFeature`/`BlockReplacement`/`Registries.FEATURE`.
  7. `WorldGenBiomeModifier.java`: updated `modify(...)` signature to include the new leading `RegistryAccess` parameter required by NeoForge 26.4 `BiomeModifier`.
