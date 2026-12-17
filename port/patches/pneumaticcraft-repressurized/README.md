# PneumaticCraft: Repressurized — MC 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream repository:** `TeamPneumatic/pnc-repressurized` (`26.1.2` branch, base commit `4a9e6c40884f08b7d197f2dd78a2cdf874665b66`)
- **License:** GPL-3.0 / LGPL-2.1-only (per upstream `build.gradle` / `neoforge.mods.toml`)
- **Target environment:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, ModDevGradle `2.0.150`, Java `25`, Gradle `9.4.1`

## Summary of Port Changes

1. **Build & Dependencies (`build.gradle`, `gradle.properties`)**
   - Updated target coordinates for Minecraft `26.4`, NeoForge `26.4.0.32-beta`, pack format `84`, and Java `25` toolchain.
   - Wired pack-local `compileOnly` compatibility dependencies (`jei`, `Jade`, `Mekanism-Suite`, `AE2-Suite`, `curios`, `cc-tweaked`, `ftb-teams-neoforge`, `ftb-library-neoforge`).
   - Kept unported/absent optional third-party integrations in `disabledIntegrations` (`botania`, `coldsweat`, `crafttweaker`, `create`, `ffs`, `gamestages`, `immersiveengineering`, `patchouli`, `theoneprobe`).

2. **Rendering & Client GUI (`client/**`, shaders, overlays)**
   - Updated `ModRenderTypes` (`core/text` with `AFFECTED_BY_FOG_AND_LIGHT`, `core/rendertype_lines`, `core/position_color`, `RenderSetup`, `CompareOp.GREATER_THAN_OR_EQUAL`, removed deprecated `.bufferSize(...)`) and `assets/pneumaticcraft/shaders/core/position_color_lightmap.*` for RenderPearl.
   - Migrated 3D geometry/outline/text rendering (`HUDHandler`, `AreaRenderer`, `AreaRenderManager`, `RenderBlockTarget`, `RenderCoordWireframe`, `RenderDroneAI`, `RenderEntityTarget`, `RenderNavigator`, `EntityTrackEntryDrone`, armor client handlers including `SearchClientHandler`) to `SubmitNodeCollector`, `SubmitCustomGeometryEvent`, `submitShapeOutline`, `submitText`, and `submitCustomGeometry` with `(pose, builder)` matrix snapshots.
   - Updated model/renderer calls (`submitModel`, `submitModelPart`, `submitCrumblingOverlay`, `submitMovingBlock`), `GuiGraphicsExtractor` 1-arg extraction, `GuiVertexRenderState` (`DefaultVertexFormat.UV0_SEMANTIC_NAME`), `WidgetButtonExtended.withChromeVisible`, `WidgetTextField` custom `setFilter`, `EntityPortraitWidget.extractEntityInInventoryFollowsMouse`, `LightCoordsUtil.getLightCoords`, `InputConstants`, `Camera.getFogType()`, `Minecraft#gui`, and removed dead upstream `TooltipAccess` mixin from `mixins.pneumaticcraft.json` (unused, targeted removed `Tooltip#message` field).

3. **Drones, Pressure, Transfer, Fluids, & Common Gameplay (`common/**`, `api/**`, `mixin/**`)**
   - Ported fluid registration (`ModFluids`, `Fluid*`), fluid bucket/block placement (`FluidUtils`, `AbstractPneumaticCraftBlock` `FluidState`/`SimpleWaterloggedBlock`), and `BucketItem.getContent()`.
   - Updated `BlockEntity.getUpdateTag(HolderGetter.Provider)` and `playerDestroy(ServerLevel, ServerPlayer, ...)`.
   - Ported `SavedDataType` codecs (`ValueIOBridge`, `GlobalVariableManager`, `HackTickTracker`, `HeatExtractionTracker`), `ModConfig.Type.LOCAL` (for `CommonConfig` entries with `gameRestart()`/`worldRestart()`), `ItemLaunching` (`TypedEntityData`, `AbstractMinecart.createMinecart`, removed obsolete `MinecartItemAccess`), `DroneDispenseBehavior`, `DroneAIEditSign` (`SignText.Mutable`), `ModCommands` (`SerializableArgument.ContextFree`, `Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)`, all `.suggests(...)` wrapped with `SuggestionProviders.serverOnly(...)`, all MC `SerializableArgument` types including `IntegerArgument`, `StringArgument`, `BooleanArgument`, `BlockPosArgument`, `EntityArgument`, `IdentifierArgument`, `ItemArgument`), `OilLakeFilter` (`PlacementFilter` interface), `PNCDungeonLootModifier`, and `AmadronOfferManager` (`TradeSet.trades()`).

4. **Mod Integrations (`common/thirdparty/**`)**
   - Ported Mekanism heat/radiation integration (`MekanismIntegration`, `PNC2MekHeatAdapter`, `Mek2PNCHeatAdapter`, `RadiationShieldingProvider`).
   - Ported Curios item capability/slot handling (`CuriosUtils`, `AerialInterfaceBlockEntity`, `MemoryStickItem`).
   - Ported JEI category rendering (`JEIRefineryCategory`, `JEISpawnerExtractionCategory`, `JEIThermopneumaticProcessingPlantCategory`), ComputerCraft (`DroneInterfaceBlockEntity`), and AE2 (`ImplicitInit`).

5. **Datagen (`datagen/**`)**
   - Migrated `DataGenerators` to `GatherDataRegistryEntriesEvent` and `DataGenerators.ClientDataGenerators` (`Dist.CLIENT`) to `GatherDataEvent.Client`.
   - Updated tags providers (`ModBlockTagsProvider`, `ModItemTagsProvider` without `BlockTagCopyingItemTagProvider`, `ModFluidTagsProvider`, `ModEntityTypeTagsProvider`, `ModPoiTypeTagsProvider`, `ModVillagerTradeTagsProvider`, etc.) and `Tags.BlockItems` / `BlockItemTags` / `WeatheringCopperCollection`.
   - Ported `ModLootTablesProvider` (`LootTableSubProvider.Context`, `UniformContainerBase`, `ints.ConstantValue`, `ints.UniformGenerator`), `ModAdvancementProvider` (`AdvancementSubProvider` + `rootDisplay`/`display`), `ModRecipeProvider` (`BootstrapContext<Recipe<?>>`), `ModVillagerTradeProvider`, `ModWorldGenProvider` (`Registries.FEATURE`, `LakeFeature`), `ModModelProvider`, `ModEquipmentAssetProvider`, and `ModGLMProvider`.

   - Regenerated `src/generated/resources` via `./gradlew runData` on MC `26.4` (`worldgen/feature/oil_lake.json`, 45 advancements without non-root `display.background`, 317 `recipe_unlocked` criteria using `"recipes"`, 26.4 `loot_table` modifiers, integer `villager_trade`/`trade_set` fields, and 26.4 recipes).

## Verification

- `./gradlew runData` (with JDK 25 / Gradle 9.4.1): succeeded (`1648` files generated, `1` stale file removed).
- `./gradlew build` (with JDK 25 / Gradle 9.4.1): succeeded with 0 compilation errors.
- `scan_gl.py` on `pneumaticcraft-repressurized-8.2.25+mc26.4.jar`: `GL_SCAN=0/0/0/0/0 GL11=0`.
