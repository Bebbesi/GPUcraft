# farmers-delight

- **Upstream**: https://github.com/BuaichiZY/FarmersDelight_26_Neo.ver (fork of `vectorwing/FarmersDelight`)
- **Branch/Base**: `26.2` (commit `00663981 Sync 26.2 sources to 1.3.3-fix8 with verified cutting board and resource fixes`, 0 GL/LWJGL calls)
- **License**: `MIT` (verified locally)
- **Status**: `COMPILED`

## Build
- Toolchain: JDK 25, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, `jei:32.4.0.8` (`compileOnly`)
- Output JAR: `FarmersDelight-26.4-1.3.3-fix8.jar`
- OpenGL calls: `0` (verified via `scan_gl_calls`)
- Excluded optional integrations/sources in `build.gradle`: `vectorwing/farmersdelight/integration/crafttweaker/**`, `vectorwing/farmersdelight/integration/emi/**`, and `vectorwing/farmersdelight/data/**` (when `enable_data_generators` is not set).
- Patch: `port/patches/farmers-delight/changes.patch.txt` (relative-path UTF-8 unified diff, 90 files changed against `00663981`)

## Patches applied (26.2 -> MC 26.4 / NeoForge 26.4)
- **Build config** (`build.gradle`, `gradle.properties`): updated to MC `26.4` (`[26.4]`), NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JEI `32.4.0.8`.
- **Transfer & Inventory API**:
  - Added `ResourceHandlerRecipeInput.java` and removed `LegacyItemHandlerResourceHandler.java`.
  - Migrated `BasketInvWrapper`, `CookingPotItemHandler`, `CookingPotBlockEntity`, `CuttingBoardBlockEntity`, `SkilletBlockEntity`, `AbstractStoveBlockEntity`, `CookingPotMenu`, `CookingPotMealSlot`, `CookingPotResultSlot`, `CookingPotRecipe`, `CuttingBoardRecipe`, `CuttingBoardDispenseBehavior`, `ItemUtils`, and `MathUtils` to MC/NeoForge 26.4 `ResourceHandler<ItemResource>` / `ItemStacksResourceHandler` / `ResourceHandlerRecipeInput`.
- **Client GUIs, Renderers, Particles & Events**:
  - `ClientSetupEvents`, `CanvasSignEditScreen`, `HangingCanvasSignEditScreen`, `CookingPotScreen`, `CookingPotRecipeBookComponent`, `HUDOverlays`, `StarParticle`, `CuttingBoardRenderer`, `DefaultStoveRenderer`, `SkilletItemRenderer`, `SkilletRenderer`: updated to MC 26.4 `GuiGraphicsExtractor`, `extractRenderState`, `RegisterHudLayersEvent`, and updated renderer/particle signatures.
- **Blocks, Items, Loot, Worldgen, Registry & Mixins**:
  - Updated `ModBlocks`, `ModItems`, `ModBiomeFeatures`, `ModPlacementModifiers`, block classes (`AbstractStoveBlock`, `BasketBlock`, `BuddingBushBlock`, `BuddingTomatoBlock`, `CabinetBlock`, `CookingPotBlock`, `CuttingBoardBlock`, `FeastBlock`, `MushroomColonyBlock`, `RiceBaleBlock`, `RiceBlock`, `RichSoilBlock`, `RichSoilFarmlandBlock`, `RopeFenceBlock`, `SafetyNetBlock`, `SandyShrubBlock`, `SkilletBlock`, `StoveBlock`, `StrawBaleBlock`, `TatamiHalfMatBlock`, `TatamiMatBlock`, `TomatoBlock`, `WildCropBlock`, `WildRiceBlock`), `FuelBlockItem`, `FuelItem`, `SkilletItem`, `NourishmentEffect`, `CuttingBoardTrigger`, `CommonSetup`, `CommonModBusEvents`, `FarmersDelight`, loot functions/modifiers, worldgen features/configurations/modifiers (`WildCropGeneration`, `RandomPatchFeature`, `WildCropFeature`, `WildRiceFeature`, `BiomeTagFilter`, `AddFeaturesByFilterBiomeModifier`), and gametests (`AdvancementResourceGameTests`, `CoreGameTests`, `WorldgenGameTests`).
  - Removed obsolete `VillagerAccessor` mixin and updated `farmersdelight.mixins.json` and `CuttingBoardDispenserMixin`.
