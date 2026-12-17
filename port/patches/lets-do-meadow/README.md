# lets-do-meadow — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Status:** PORTED & BUILT LOCALLY (not redistributed in git due to `LicenseRef-custom` / `All Rights Reserved` license)
- **Source:** `https://github.com/Let-s-Do-Collection/Meadow`
- **License:** `LicenseRef-custom` (`All Rights Reserved` in `neoforge.mods.toml`)
- **Output JAR (staged in `_build/port-26-jars/`):** `letsdo-meadow-neoforge-26.4-1.4.12.jar`
- **Workspace:** `_build/port-src-lan/projects/lets-do-meadow`
- **GL Scan:** `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Port Changes
- Ported to Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Architectury `[23.0,)`, and `foundation` `[1.1.0,)`.
- Migrated entity/block renderers, woodcutter/fondue/cooking/cheese stations, `AddAnimalsBiomeModifier` + `SpawnPlacementsRegistry`, moved `configured_feature` -> `feature` across both `meadow` and `minecraft` namespaces (`random_patch`, `tree`, `noise_provider`, `ore` updated to `26.4` schemas), migrated 3 `structure/*.json` `SpawnerData` (`minCount`/`maxCount` -> `count`), generated `assets/meadow/items/*.json` (192 items including `watering_can` `damage` `range_dispatch`), updated all 215 recipes (including `woodcutting` `inputItem`, `cheese` `bucket`, and `minecraft:chain` -> `minecraft:iron_chain`), and updated 77 `recipe_unlocked` advancement criteria (`"recipe"` -> `"recipes"`).
- No source code, patches, or JAR artifacts are committed to this repository due to `ARR` / `Custom` licensing.


### Live R3 Boot & 26.4 Schema Fixes
- `CowMixin`: Retargeted `@Mixin(Cow.class)` to `@Mixin(AbstractCow.class)` where `mobInteract` is defined in MC `26.4`.
- Custom recipes (`CheeseFormRecipe`, `CookingCauldronRecipe`, `FeltingRecipe`, `WoodcuttingRecipe`): Migrated `Codec`/`StreamCodec` from `ItemStack` to `ItemStackTemplate` (using `Optional<ItemStackTemplate>` for optional `container`) and normalized bare-string `container` entries in `cooking_pot/*.json` to `{"id": "..."}`.
- Advancements: Unwrapped `location`/`player`/`entity` arrays, migrated `block_state_property` -> `match_block`, `location` -> `minecraft:location`, `type` -> `minecraft:entity_type`, and `type_specific` (`player`) -> `minecraft:type_specific/player`.

### Live REBOOT_W31_BATCH2 Fixes
- `MeadowNeoForge.patchFood`: Read `builder.build().get(DataComponents.FOOD)` inside `ModifyDefaultComponentsEvent` instead of calling `item.components()` before components bind.

### Live REBOOT_W31_BATCH3 Fixes
- `worldgen/placed_feature/terrain/limestone_boulder_placed.json`: Migrated `minecraft:random_offset` (`xz_spread`, `y_spread`) to `minecraft:offset` (`x`, `y`, `z`).
- `advancement/recipes/*.json`: Remapped renamed recipe IDs (`pine_bench`, `milk_can`, `pine_chair`, `pine_cheese_rack`, `climbing_rope_topmount`, `green_dye_from_small_fir`, `white_dye_from_eriophorum`, `limestone_brick_wall_from_limestone_bricks_stonecutting`, `mossy_limestone_bricks_from_moss_block`, `wood_cutter/reclaimed_pine/*`, `stove_tiles*`, `pine_table`, `pine_window`) and removed `7` obsolete recipe advancements for non-existent recipes.

## Batch 4 Runtime Repair (2026-12-16)
- `SurfaceSystemMixin`: added `cancellable = true` to `@Inject(method = "buildTerrain", at = @At("RETURN"), cancellable = true, require = 0)` so `cir.setReturnValue(...)` does not throw `CancellationException: The call buildTerrain is not cancellable.` during chunk terrain generation.

## Client HumanoidModel `hat` Layer Fix (2026-12-17)
- `FurBootsModel`, `FurChestplateModel`, `FurHelmetModel`, `FurLeggingsModel`: moved `"hat"` child definition in `createBodyLayer()` from `root` onto `head` (`head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO)`) to satisfy MC 26.4 `HumanoidModel.<init>` (`this.head.getChild("hat")`).
