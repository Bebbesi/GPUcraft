# lets-do-vinery — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Status:** PORTED & BUILT LOCALLY (not redistributed in git due to `LicenseRef-custom` / `All Rights Reserved` license)
- **Source:** `https://github.com/Let-s-Do-Collection/Vinery`
- **License:** `LicenseRef-custom` (`All Rights Reserved` in `neoforge.mods.toml`)
- **Output JAR (staged in `_build/port-26-jars/`):** `letsdo-vinery-neoforge-26.4-1.5.6.jar`
- **Workspace:** `_build/port-src-lan/projects/lets-do-vinery`
- **GL Scan:** `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Port Changes
- Ported to Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Architectury `[23.0,)`, and `foundation` `[1.1.0,)`.
- Migrated winery entities (`MuleRenderer`), fermentation/press screens & renderers, updated `VineryCommands` & `WineCommands` to `net.minecraft.commands.arguments.IntegerArgument`/`StringArgument`, migrated `worldgen/configured_feature` -> `worldgen/feature` (`tree`, `random_patch`, `vinery:jungle_grape_feature` updated to `26.4` `BlockState` / `BlockStateProvider` schemas), generated `assets/vinery/items/*.json` (168 items including grass-tinted `grass_slab`), updated all 148 recipes (including `apple_fermenting`, `apple_mashing`, `wine_fermentation`, and `minecraft:chain` -> `minecraft:iron_chain`), and updated 56 `recipe_unlocked` advancement criteria (`"recipe"` -> `"recipes"`).
- No source code, patches, or JAR artifacts are committed to this repository due to `ARR` / `Custom` licensing.


### Live R3 Boot & 26.4 Schema Fixes
- `LivingEntityMixin` & `ConsumableMixin`: Moved food-effect hook from removed `LivingEntity.eat(...)` to `@Mixin(Consumable.class)` `onConsume(Level, LivingEntity, ItemStack)`.
- `BushBlockMixin`: Retargeted `@Mixin(BushBlock.class)` to `@Mixin(VegetationBlock.class)`.
- `ObjectRegistry`: Added `.setId(blockKey(...))` / `.setId(itemKey(...))` across all block, item, wine, log, grapevine, and sign/boat registrations (`getWineSettings`, `getLogBlockSettings`, `getGrapevineSettings`, and `LibUtil::logBlock` replacements).
- Custom recipes (`ApplePressFermentingRecipe`, `ApplePressMashingRecipe`, `FermentationBarrelRecipe`): Migrated `Codec`/`StreamCodec` from `ItemStack` to `ItemStackTemplate`.
- Advancements: Unwrapped `location`/`player` arrays, migrated `block_state_property` -> `match_block`, `location` -> `minecraft:location`, and stripped legacy `nbt` from `vintage_perfection.json`.

### Live REBOOT_W31_BATCH2 Fixes
- `DrinkBlockItem` & `ClientLevelHelper`: Moved `Minecraft.getInstance().level` access into `net.satisfy.vinery.client.ClientLevelHelper` guarded by `Platform.getEnvironment() == Env.CLIENT` so `DrinkBlockItem` loads cleanly on dedicated servers without `ClientLevel`.
- `VineryCommands`: Wrapped `.suggests(...)` callbacks in `SuggestionProviders.serverOnly(...)`.
- Loot tables (`blocks/grass_slab.json`): Added `"type": "minecraft:uniform"` to `set_count` `NumberProvider` ranges.

### Live REBOOT_W31_BATCH3 Fixes
- `recipe/apple_fermenting/*.json` & `recipe/apple_mashing/*.json`: Updated serializer `type` from `vinery:apple_fermenting` / `vinery:apple_mashing` to registered `vinery:apple_press_fermenting` / `vinery:apple_press_mashing`.
- `recipe/`, `loot_table/blocks/`, & `advancement/recipes/`: Removed dead upstream 1.4 leftovers referencing non-existent blocks/recipes (`loam`, `loam_slab`, `loam_stairs`, `flower_box`, `flower_pot_big`, `basket`, `vinemaker_*`, `grapevine_lattice`, `apple_press`) and remapped `big_table` / `dark_cherry_shelf` advancements to `vinery:dark_cherry_big_table` / `vinery:dark_cherry_shelf`.

## Client HumanoidModel `hat` Layer Fix (2026-12-17)
- `StrawHatModel`, `WinemakerBootsModel`, `WinemakerChestplateModel`, `WinemakerLeggingsModel`: moved `"hat"` child definition in `createBodyLayer()` from `root` onto `head` (`head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO)`) to satisfy MC 26.4 `HumanoidModel.<init>` (`this.head.getChild("hat")`).
