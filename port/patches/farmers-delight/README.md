# farmers-delight

- **Upstream**: https://github.com/vectorwing/FarmersDelight
- **Branch/Base**: `26.1` (MC `26.1.2`, NeoForge `26.1.2.30-beta`, 259 Java files)
- **License**: `MIT` (verified locally)
- **Status**: `FAILED_COMPILE` (large API delta between 26.1.2 branch and NeoForge 26.4.0.32-beta)

## Build attempt
- Updated `gradle.properties`: `minecraft_version=26.4`, `neo_version=26.4.0.32-beta`, `jei_minecraft=26.4`, `jei_version=32.4.0.8` (BlameJared Maven), `appleskin_version=mc26.3-3.0.10` (`compileOnly`).
- Updated `build.gradle`: `net.neoforged.moddev` `2.0.150`.
- Built with JDK 25 (`Temurin 25.0.5.1`) + Gradle `9.9.0`.
- Result: **100+ compile errors, 4 warnings** (note: `net.neoforged.moddev` / `createMinecraftArtifacts` succeeded cleanly).

## Exact API blockers found in NeoForge 26.4.0.32-beta
- `net.neoforged.neoforge.items` package removed (`IItemHandler`, `ItemStackHandler`, wrappers) — replaced by NeoForge transfer API.
- `ClientSetupEvents`: `RegisterGuiLayersEvent`, `EntityRenderersEvent.RegisterRenderers`, `RegisterMenuScreensEvent`, `RegisterParticleProvidersEvent` missing/moved.
- `BlockEntityRenderer` / `MultiBufferSource` / `SignRenderer.SignModel` changed (render state pipeline).
- `RecipeBookMenu` no longer takes type parameters.
- `net.minecraft.advancements.Criterion` missing/moved.
- `DeferredRegister.create(Registry<T>, String)` deprecated for removal.

## Recommendation
Wait for upstream `vectorwing/FarmersDelight` 26.2+/26.3/26.4 branch or allocate a dedicated multi-file migration pass after `create` / `core` APIs are mapped.
