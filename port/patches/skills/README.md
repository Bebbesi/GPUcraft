# skills — MC 26.4 Port

- **Modrinth slug:** `skills` (`puffish_skills`)
- **Upstream repo:** `https://github.com/pufmat/skillsmod`
- **Branch / Commit:** `26.3` @ `159e607`
- **License:** All Rights Reserved (PR-ready patch for upstream repository only — do not redistribute modified jar/assets)
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\puffish_skills-0.19.2-26.4-neoforge.jar` (635,173 bytes)
- **Build environment:** Temurin JDK 25, Gradle `9.4.1` (wrapper), NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Result:** `BUILD SUCCESSFUL in 1m 7s` (0 errors, `checkstyleMain` passed)
- **Bytecode GL/GLFW scan:** 329 classes scanned, **0 hits** (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`).
- **Patch:** `changes.patch.txt` (46,763 bytes, UTF-8 without BOM, `NUL=False`, relative paths only — `git apply` ready for upstream fork)
- **Summary of changes:**
  1. `settings.gradle.kts`: bumped ModDevGradle `2.0.147` -> `2.0.150`, scoped build to `include("NeoForge")` (avoiding Fabric Loom on MC 26.4).
  2. `gradle.properties` / `NeoForge/gradle.properties`: `minecraft_version=26.4`, `neoforge_version=26.4.0.32-beta`.
  3. `NeoForge/build.gradle.kts`: wired `Common/src/main/{java,resources}` directly without evaluating `:Common`.
  4. `NeoForge/src/main/resources/META-INF/neoforge.mods.toml`: bumped `neoforge` `[26.4.0.32-beta,)` and `minecraft` `[26.4,)` ranges.
  5. `SkillsGameRules.java`: `BoolArgumentType.bool()` -> `BooleanArgument.INSTANCE` (`SerializableArgument.ContextFree<Boolean>`).
  6. `CategoryArgumentType.java`, `SkillArgumentType.java`, `SkillsArgumentTypes.java`, `ServerRegistrar.java`, `NeoForgeMain.java`: migrated from removed `ArgumentTypeInfo`/`ArgumentTypeInfos` to MC 26.4 `SerializableArgument.ContextFree` + `SerializableArgument.Type`, factory methods return `ArgumentType<...>` via `.toBrigadier()`.
  7. `CommandUtils.java`: `SharedSuggestionProvider` -> `SuggestionContext`.
  8. `CategoryCommand.java`, `ExperienceCommand.java`, `LevelCommand.java`, `OpenCommand.java`, `PointsCommand.java`, `SkillsCommand.java`: `Commands.LEVEL_GAMEMASTERS` -> `new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)`.
  9. `DefaultParser.java`: `Mth.clamp` -> `Math.clamp`.
  10. `TextureBatchedRenderer.java`, `ConnectionBatchedRenderer.java`: `RenderPipeline`/`RenderPipelines` -> `GuiPipeline` (`GuiPipeline.TEXTURED` / `GuiPipeline.DEFAULT`), `TextureHandle.getTextureView()` -> `textureView()`.
  11. `SkillsScreen.java`: `extractRenderState(GuiGraphicsExtractor)` (using `graphics.mouseX()`/`mouseY()`), `AbstractWidget.extractRenderState(graphics)`, `GuiPipeline.TEXTURED`, `Math.clamp`.
  12. `ClientBackgroundConfig.java`: simplified to rely on `TextureManager`'s resource-backed `TextureProvider2d` (static background textures work natively on Vulkan; animated `.png.mcmeta` background sprite ticking is deferred for follow-up).
- **Note:** Upstream PR should re-enable `Common` and `Fabric` subprojects in `settings.gradle.kts` / `FabricMain.java` once Fabric Loom supports MC 26.4.
