# re-avaritia — MC 26.4 Port

- **Modrinth slug:** `re-avaritia`
- **License:** `MIT`
- **Upstream repo:** `https://github.com/Nova-Committee/Re-Avaritia`
- **Branch / Commit:** `neo/26.3` @ `ef72cd5`
- **Outcome:** **`BLOCKED (>100 compile errors)`** — hit `javac` 100-error cap across `32` files during `:compileJava` on MC 26.4 / NeoForge `26.4.0.32-beta` (`createMinecraftArtifacts` succeeded cleanly in `80.62s`).
- **Build environment target:** Temurin JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Patch:** `changes.patch.txt` (`1,527 B`, UTF-8 no BOM, `NUL=False`, relative paths — pre-bumped build config only)
- **Summary of prepared changes:**
  1. `gradle.properties`: bumped `minecraft_version` `26.3` -> `26.4`, `minecraft_version_range` `[26.4,26.5)`, `neo_version` `26.3.0.45-beta` -> `26.4.0.32-beta`, `neo_version_range` `[26.4.0.32-beta,)`.
  2. `gradle/libs.versions.toml`: bumped `minecraft` -> `26.4`, `neoforge` -> `26.4.0.32-beta`, `moddevgradle` `2.0.148` -> `2.0.150`.
  3. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.1.0` -> `9.9.4`.
- **Exact MC 26.4 compile blockers (first 100 errors, 32 files):**
  - `RenderPipeline` (22x) & `RenderPipelines` (18x): `com.mojang.renderpearl.api.pipeline.RenderPipeline` / `net.minecraft.client.renderer.RenderPipelines` missing -> migrate to MC 26.4 `GuiPipeline` / new render pipeline API.
  - `VertexFormat` (18x) & `VertexFormatElement` (2x) & `package com.mojang.renderpearl.api.vertex does not exist` (8x): custom vertex/model/shader helpers (`CachedFormat`, `IVertexConsumer`, `Quad`, `AvaritiaRenderTypes`, `AvaritiaRenderTypeHelper`) need full rewrite for 26.4.
  - `net.minecraft.world.level.block.SoundType` (19x): removed in 26.4 -> migrate to `BlockSoundSets`.
  - Removed NeoForge 26.3 client registration events (`RegisterGuiLayersEvent`, `RegisterItemModelsEvent`, `RegisterMenuScreensEvent`, `RegisterParticleProvidersEvent`, `RegisterSpecialModelRendererEvent`, `VanillaGuiLayers`, `RegisterRenderers`, `ItemTintSources`) -> migrate to `RegisterEvent` + `ClientRegistries` (guarded by `Dist.CLIENT`) and `RegisterHudLayersEvent`.
- **Note:** `libs.versions.toml` also pins `26.3` optional deps (`jei`, `jade`, `curios`, `kubejs`, `rhino`, `equivox`) that will need 26.4 updates or stubbing when porting.
