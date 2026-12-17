# lets-do-bloomingnature — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Status:** PORTED & BUILT LOCALLY (not redistributed in git due to `LicenseRef-Custom` / `All Rights Reserved` license)
- **Source:** `https://github.com/Let-s-Do-Collection/BloomingNature`
- **License:** `LicenseRef-Custom` (`All Rights Reserved` in `neoforge.mods.toml`)
- **Output JAR (staged in `_build/port-26-jars/`):** `letsdo-bloomingnature-neoforge-26.4-1.1.15.jar`
- **Workspace:** `_build/port-src-lan/projects/lets-do-bloomingnature`
- **GL Scan:** `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Port Changes
- Ported to Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Architectury `[23.0,)`, and `foundation` `[1.1.0,)`.
- Updated `GroundLitterConfiguration` to `BlockStateProvider.DIRECT_CODEC`, updated `CragstoneRepair` to `net.minecraft.commands.arguments.IntegerArgument`, migrated all worldgen `feature` & `placed_feature` definitions (`random_patch`/`flower` converted to `placed_feature` `count`+`offset`+`block_predicate_filter`, `simple_state_provider`/`weighted_state_provider`/`noise_provider`/`tree` updated to `26.4` formats), migrated 5 `structure/*.json` `SpawnerData` (`minCount`/`maxCount` -> `count`), generated `assets/bloomingnature/items/*.json` (421 items with grass/foliage tints where applicable), updated all 516 recipes (`Ingredient` syntax + 11 `minecraft:chain` -> `minecraft:iron_chain`), and updated 154 `recipe_unlocked` advancement criteria (`"recipe"` -> `"recipes"`).
- No source code, patches, or JAR artifacts are committed to this repository due to `ARR` / `Custom` licensing.


### Live R3 Boot & 26.4 Schema Fixes
- `ObjectRegistry`: Passed `blockCopy(...)` (`.setId(...)`) to `BAOBAB` leaves/sapling and `FAN_PALM` leaves.
- `CragstoneRepair`: Migrated `.requires(...)` check to `Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER))`.
- `client/GuiMixin`: Retargeted `@Mixin(Gui.class)` `renderCameraOverlays` to `@Mixin(Hud.class)` `extractCameraOverlays(GuiGraphicsExtractor)`.
- Advancements (`blooming_horizons.json`): Unwrapped `player` `LootItemCondition` lists and migrated `location` -> `minecraft:location`.

### Live REBOOT_W31_BATCH2 Fixes
- `BloomingNature.registerRarities` & `TabRegistry`: Added `Consumer<ItemLike>` (`acceptTimberItems`, `acceptStoneItems`, `acceptMeadowItems`) so `FMLCommonSetupEvent` registers rarities without constructing `ItemStack` before components bind.

### Live REBOOT_W31_BATCH3 Fixes
- `worldgen/feature/vegetation/river_seagrass.json`: Migrated removed `minecraft:seagrass` feature type to `minecraft:weighted_random_selector` with `minecraft:simple_block` (`tall_seagrass` / `seagrass`) matching MC `26.4` `AquaticFeatures.seagrass`.
- `worldgen/placed_feature/**/*.json` (`7` files): Migrated `minecraft:random_offset` (`xz_spread`, `y_spread`) to `minecraft:offset` (`x`, `y`, `z`).
- `neoforge/biome_modifier/removals_forest.json`: Updated `minecraft:trees_birch_and_oak` to `minecraft:trees_birch_and_oak_leaf_litter`.

## Batch 4 Runtime Repair (2026-12-16)
- `data/bloomingnature/worldgen/feature/vegetation/river_seagrass.json`: changed `"type": "minecraft:simple_state_provider"` to MC 26.4 `"type": "minecraft:simple"` (`BlockStateProviderTypes.bootstrap`, keeping `"state": {"id": "..."}` per MC 26.4 `BlockState.FULL_CODEC`).

## Client Vulkan Boot Fix (2026-12-17)
- `BloomingNatureClientNeoForge.beforeClientSetup(RegisterEvent)`: guarded on `Registries.BLOCK` so `preInitClient()` registers entity renderers, model layers, and particle providers once instead of re-registering duplicate `ClientRegistryEntries` on every `RegisterEvent`.
