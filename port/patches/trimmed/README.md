# trimmed (Trimmed)

- **Upstream**: https://github.com/dhyces/trimmed
- **Branch/Base**: `1.21.3` (commit `31ed30b`, `common` + `neo` `api`/`main` merged into standalone ModDevGradle project, 105 Java files, **0/0/0/0/0 GL/GLES/GLFW/GSM/B3D calls**)
- **License**: `MIT` (verified locally from repo `LICENSE`)
- **Status**: `COMPILED_0_ERR` (**0 javac errors**, jar emitted and scanned `0/0/0/0/0` GL; awaiting R3 live server/client integration)

## Build
- Standalone project: `port-src/trimmed-nf26.4/`
- Output artifact: `trimmed-neoforge-26.4-4.0.1+mc26.4-neoforge.jar`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.4.1`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Build command: `build --no-daemon -Dorg.gradle.jvmargs=-Xmx1536m -Dorg.gradle.workers.max=2`
- Result: `EXIT=0` — **0 errors**, `GL_SCAN=0/0/0/0/0 GL11=0`
- Diff patch: [changes.patch.txt](changes.patch.txt)

## Port Changes Applied (Wave 29 + T1.5)
- **Item model & override pipeline rewrite onto MC 26.4 `ItemModel` / `ItemModelResolver`**:
  - Replaced `BakedOverridesMixin` with `ItemModelResolverMixin` (`appendItemLayers` HEAD injection) and added `ModelManagerAccessor` (`bakedItemStackModels`).
  - Migrated `ItemOverrideProvider`, `SimpleItemOverrideProvider`, `AnyTrimItemOverrideProvider`, `ComponentItemOverrideProvider`, `ItemOverrideRegistry`, `ModelHelper`, `ModelHelperImpl`, `ClientHelper`, and `NeoClientHelper` from `BakedModel`/`ModelResourceLocation` to `ItemModel`/`Identifier`.
  - Migrated `NeoTrimmedClient` to `ModelEvent.RegisterStandalone` + `StandaloneModelKey` (`SimpleUnbakedStandaloneModel`-style `UnbakedStandaloneModel` baking generated `TrimModelSource` models into `CuboidItemModelWrapper`), `RegisterEvent` (`ClientRegistries.SPRITE_SOURCE_TYPE`), `AddClientReloadListenersEvent` (`VanillaClientListeners.FIRST` ordering for `ClientTagManager` and `ClientMapManager`), and `TagsUpdatedEvent.getRegistries()`.
  - Updated `AnyTrimItemOverrideProvider` to resolve `ArmorTrim` -> `TrimMaterial.paletteId()` and `Equippable.assetId()` darker overrides via `ClientMapKeys.TRIM_MATERIAL_OVERRIDES` / `MATERIAL_SUFFIXES`, and updated `ComponentItemOverrideProvider` to `DataComponentPatch.keySet()` / `isPatched()` / `getPatch()`.
  - Removed duplicate `client.ModelManagerMixin` entry from `trimmed.neo.mixins.json`.
- **Texture atlas & palette migration**:
  - Migrated `TrimmedSpriteSourceTypes` to `MapCodec<? extends SpriteSource>`, `TrimModelSource` to `UnbakedModelParser.parse(...)`, and `OpenPalettedPermutations` to support both MC 26.4 `Palette.ID_CONVERTER` (`textures/palettes/...`) and legacy `trims/color_palettes/...` paths.
  - Moved item trim overlay atlas definition from `assets/minecraft/atlases/blocks.json` to `assets/minecraft/atlases/items.json` (`minecraft:trim_base`), removed obsolete `armor_trims.json`, and updated `material_suffixes.json`, `darker_material_suffixes.json`, and `trim_material_overrides/*.json` to MC 26.4 `minecraft:trim/*` palette IDs.
- **Datagen API migration**:
  - Removed `ExistingFileHelper` across `ModelSourceDataProvider`, `NeoBaseMapDataProvider`, `NeoClientMapDataProvider`, `ClientMapDataProvider`, `ClientRegistryMapDataProvider`, `ClientIntrinsicRegistryMapDataProvider`, `NeoBaseClientTagDataProvider`, `ClientTagDataProvider`, `ClientRegistryTagDataProvider`, `ClientIntrinsicRegistryTagDataProvider`, and `TrimDatagenSuite`.
  - Migrated `BaseTrimDatagenSuite` and `TrimDatagenSuite` to MC 26.4 `TrimPattern`/`TrimMaterial` constructors, `RecipeProvider.asBootstrap(...)` multi-registry bootstrap, `net.minecraft.util.Util`, `net.minecraft.advancements.triggers.InventoryChangeTrigger`, `GatherDataEvent.Server` / `GatherDataEvent.Client`, and `net.neoforged.neoforge.common.data.ItemTagsProvider` (`TagAppender.addAll`).
- **Misc fixes**:
  - Fixed `KeyResolvers` (`net.minecraft.world.entity.decoration.painting.PaintingVariant`), `MapHandler` (`net.minecraft.util.Util`), `RegistryMapAppender` (`ResourceKey::identifier`), `CodecUtil.MODEL_IDENTIFIER_CODEC` (`Codec<Identifier>` with `#variant` fallback), `ClientUtil` (`AtlasManager.getAtlasOrThrow` + `ResourceManager` trim check), and `InfoToast` (`extractRenderState(GuiGraphicsExtractor, Font, long)`).
  - Fixed `ClientMapManager` reload deadlock with mods wrapping `ModelManager.reload` (e.g., `athena`): moved `completable = new CompletableFuture<>()` reset out of `finishReload()` into `prepareSharedState(SharedState)` and completed the captured `reloadFuture` via `.whenComplete(...)`, so `ClientMapManager.future()` stays completed after `ClientMapManager` finishes its barrier even when `ModelManager.reload` is deferred.
