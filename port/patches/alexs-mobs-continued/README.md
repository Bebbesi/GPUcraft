# alexs-mobs-continued

- **Upstream**: https://github.com/Codx-org/AlexsMobsContinued
- **Branch/Base**: `main` @ `e0dda18` (v2.2.3, Stonecutter `0.9.2` multi-version tree)
- **License**: `GPL-3.0-only` (Modrinth metadata; `stonecutter.properties.toml` notes `LGPL-3.0`)
- **Target**: Minecraft `26.4`, NeoForge `26.4.0.32-beta`, JDK `25` (`codx:codxlib:1.6.1-neoforge+26.4` from `mavenLocal()`)
- **Status**: `BUILT_CLEAN_GL_0_0_0_0_0` (jar staged at `_build/port-26-jars/alexsmobs-2.2.3-neoforge+26.4.jar`, awaiting R3 live server boot)

## Port Summary (MC 26.3 -> 26.4)
- **Build & Stonecutter**:
  - Updated `gradle.properties` (`-Xmx1536m`, removed hardcoded `org.gradle.java.home`) and `gradle/libs.versions.toml` (`neoforge-moddev = "2.0.150"`).
  - Added `neoforge("26.4")` in `settings.gradle.kts` (with optional `-Ponly264` fast-path), `[neoforge."26.4"]` (`deps.neoforge = "26.4.0.32-beta"`) in `stonecutter.properties.toml`, `NFRT 2.0.31` guard for `26.4` and `codx:codxlib:1.6.1-neoforge+26.4` wiring in `build.neoforge.gradle.kts`, and `"26.4" -> 129` in `build-logic/src/main/kotlin/ModPlatformPlugin.kt`.
  - Updated `stonecutter.gradle.kts` `ValueInput#lookup()` return type to `HolderGetter.Provider` on `>=26.4`.
- **Client Registration, Rendering & GUI**:
  - `ClientProxy.java`: Migrated entity renderers, block entity renderers, menu screens, special model renderers, item tint sources, and particle providers to `RegisterEvent` over `ClientRegistries.*` (`ParticleResources.instantiateSpriteParticleRegistration` for sprite particles), and HUD overlay registration to `RegisterHudLayersEvent` / `VanillaHudLayers.CAMERA_OVERLAYS` (also parenthesized `(neoforge && >=1.20.5) || (forge && >=1.20.5 && <1.21)` so `bus.addListener(ClientProxy::onRegisterGuiLayers)` is actually emitted in `26.4` bytecode).
  - `AMRenderCompat.java` & `AMItemstackRenderer.java`: Migrated `DyeColor` RGB lookup, `GuiGraphicsExtractor.blit(GuiPipeline.TEXTURED, ...)`, and `MouseHandler#getScaledXPos`/`getScaledYPos`; updated `OctopusColorRegistry` to `getOriginalImage()`.
  - `GUITransmutationTable.java`, `ButtonTransmute.java`, `GuiBasicBook.java`, `BookPageButton.java`, `EntityLinkButton.java`, `LinkButton.java`: Added 1-arg `extractRenderState(GuiGraphicsExtractor)`, `extractLabels(GuiGraphicsExtractor)`, `extractBackground(GuiGraphicsExtractor)`, and `extractContents(GuiGraphicsExtractor)` forwarding real `graphics.mouseX()`/`mouseY()`/`partialTicks()`, plus `Button.setVisible(...)`, `isHovered() || isFocused()`, `SimpleSoundInstance.forUI(..., 0.25F)`, and `InputWithModifiers` in `ButtonTransmute#onPress`.
- **Blocks, Sounds, Fluids & World**:
  - Migrated block `SoundType.*` -> `BlockSoundSets.*` and `AMCompat.blockSound(level, key, kind)` across blocks, entities, items, and AI tasks.
  - Migrated `Fluids.WATER.getSource(false)` -> `Fluids.WATER.getSource()`, `Fluids.FLOWING_LAVA`/`FLOWING_WATER` checks to `Fluids.LAVA`/`WATER`, `Camera#getFluidInCamera()` -> `getFogType()`, and `EntityRaccoon`/`EntitySkelewag` `canBeRiddenUnderFluidType` -> `dismountsUnderFluid(Holder<Fluid>, Entity) { return false; }`.
  - Migrated `BiomeModifier#modify` / `StructureModifier#modify` to accept `RegistryAccess`, `StructureStart#isValid()` -> `canBeReferenced()`, and `AMWorldData` `iterateNoiseColumn` -> `getBaseColumn` (with null-safe `IS_WATER` predicate for MC 26.4's `NoiseColumn.SOLID == null` and `col.minBlockY()..col.topBlockY()` clamping).
- **Items, Dispensers, Entities & Recipes**:
  - Replaced `Mth.clamp` with `AMCompat.clamp`, `Entity#is` self-checks with `==`, `EntityType.Builder#setTrackingRange`/`setUpdateInterval` with `clientTrackingRange`/`updateInterval` (gating `setShouldReceiveVelocityUpdates`), `CatSoundVariants`/`CowSoundVariants` optional holders, `SpawnEggItem` via `Item.Properties#spawns(...).dispensed(DispenseBehaviorIds.SPAWN_EGG)`, and `AMItemHandlers` `ResourceHandler<ItemResource>` + `Prediction.PREDICTED`.
  - Preserved all dispenser behaviors on `26.4` via `Item.Properties#dispensed(...)`: `DispenseBehaviorIds.FILLED_BUCKET` on `ItemModFishBucket` and `ItemCatfishBucket`, `DispenseBehaviorIds.DEFAULT_PROJECTILE` + `ProjectileItem` on `ItemModArrow`, `ItemAnimalEgg`, and `ANCIENT_DART`, and `DispenseBehaviorIds.FIREWORK_ROCKET` + `ProjectileItem` on `ItemEnderiophageRocket`.
  - Excluded `**/worldgen/configured_feature/**` on `>=26.3` in `ModPlatformPlugin.kt` (keeping flattened `worldgen/feature/leafcutter_anthill.json`), and migrated `AMShieldPoseCommand.java` from Brigadier `FloatArgumentType` to `net.minecraft.commands.arguments.FloatArgument`.
  - Mixins & Commands (R3 live boot fixes): Retargeted `ItemPropertiesMixin` to `Item.Properties#itemIdOrThrow` on `>=26.4`; renamed vendored `ICitadelDataEntity` methods (`getAmCitadelEntityData`/`setAmCitadelEntityData`) across `ICitadelDataEntity`, `CitadelEntityData`, `LivingEntityMixin`, and `AMCompat` to avoid colliding with `citadel`'s `LivingEntityMixin`; excluded/pruned dead `client.GuiMixin` on `>=26`; updated `AMConfigCommand` `.requires(...)` to `CodxSettingsCommand.operatorPermission()` (`PermissionProviderCheck`).

## Verification
- Built `:26.4-neoforge:jar` with `MOD_IS_RELEASE=true` (`-Ponly264`) -> `BUILD SUCCESSFUL` (`0` errors).
- Bytecode Vulkan/GL scan (`scan_gl.py`): `alexsmobs-2.2.3-neoforge+26.4.jar: GL_SCAN=0/0/0/0/0 GL11=0`.
- Exported patch: `port/patches/alexs-mobs-continued/changes.patch.txt` (`177` files, `401,882` bytes, UTF-8 no-BOM, LF, `CR=0`, `NUL=0`, relative paths).
