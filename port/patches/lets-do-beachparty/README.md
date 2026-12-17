# lets-do-beachparty — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Status:** PORTED & BUILT LOCALLY (not redistributed in git due to `LicenseRef-custom` / `All Rights Reserved` license)
- **Source:** `https://github.com/Let-s-Do-Collection/Beachparty`
- **License:** `LicenseRef-custom` (`All Rights Reserved` in `neoforge.mods.toml`)
- **Output JAR (staged in `_build/port-26-jars/`):** `letsdo-beachparty-neoforge-26.4-2.1.7.jar`
- **Workspace:** `_build/port-src-lan/projects/lets-do-beachparty`
- **GL Scan:** `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Port Changes
- Ported to Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Architectury `[23.0,)`, and `foundation` `[1.1.0,)` (with optional `curios` `[18.0,)`).
- Migrated entity/block renderers (`OrderedSubmitNodeCollector`, `RenderTypes`, `BlockTintSource` for `DyeableFurniture`), wearables/curios integration, worldgen `feature`/`placed_feature` (`26.4` `BlockState` & `BlockStateProvider` schemas), `assets/beachparty/items/*.json` (80 item client definitions), all 50 recipe `Ingredient` definitions (plus `minecraft:chain` -> `minecraft:iron_chain`), and 27 `recipe_unlocked` advancement criteria (`"recipe"` -> `"recipes"`) to MC `26.4` format.
- No source code, patches, or JAR artifacts are committed to this repository due to `ARR` / `Custom` licensing.


### Live R3 Boot & 26.4 Schema Fixes
- `neoforge.mods.toml`: Relaxed optional `curios` `versionRange` from `[18.0,)` to `[18.0.0-alpha,)` to match `18.0.0-beta.2+26.4`.
- `ObjectRegistry`: Added `blockCopy("coconut_cocktail", ...)` (`.setId(...)`) for `COCONUT_COCKTAIL`.
- Custom recipes (`MiniFridgeRecipe`, `PalmBarRecipe`): Migrated `Codec`/`StreamCodec` from `ItemStack` to `ItemStackTemplate`, creating `ItemStack` instances via `.create()` on demand.
- Advancements (`common/src/main/resources/data/beachparty/advancement/main/*.json`): Migrated `location`/`player` arrays to single `LootItemCondition` / `all_of` objects, `block_state_property` -> `match_block`, `biome` -> `biomes`, `nbt` potion matcher -> `components` (`minecraft:potion_contents`), and `root.json` `minecraft:location` `position` into `player.predicate.minecraft:location`.

### Live REBOOT_W31_BATCH2 Fixes
- Loot tables (`data/beachparty/loot_table/gameplay/seashell.json`): Added `"type": "minecraft:uniform"` to `rolls` and `count` `NumberProvider` ranges (`min`/`max`).

### Live REBOOT_W31_BATCH3 Fixes
- `advancement/recipes/*.json`: Fixed unbound recipe IDs in `palm_tall_torch.json` (`-> beachparty:tall_tiki_torch`), `palm_torch.json` (`-> beachparty:palm_torch_item`), `sand_bucket_block.json` (`-> beachparty:empty_sand_bucket`), and `beach_chair.json` (`rewards.recipes -> beachparty:beach_chair`).

## Client Vulkan Boot Fix (2026-12-17)
- `BeachpartyClientNeoForge.beforeClientSetup(RegisterEvent)`: guarded on `Registries.BLOCK` so `preInitClient()` registers entity renderers and model layers once instead of re-registering duplicate `ClientRegistryEntries` on every `RegisterEvent`.

## Client HumanoidModel `hat` Layer Fix (2026-12-17)
- `BeachHatModel`, `BikiniModel`, `CrocsModel`, `RubberRingAxolotlModel`, `RubberRingColoredModel`, `RubberRingPelicanModel`, `SunglassesModel`, `SwimWingsModel`, `TrunksModel`: moved `"hat"` child definition in `createBodyLayer()` from `root` onto `head` (`head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO)`) to satisfy MC 26.4 `HumanoidModel.<init>` (`this.head.getChild("hat")`).
