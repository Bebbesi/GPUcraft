# lets-do-herbalbrews — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Status:** PORTED & BUILT LOCALLY (not redistributed in git due to `LicenseRef-custom` / `All Rights Reserved` license)
- **Source:** `https://github.com/Let-s-Do-Collection/HerbalBrews`
- **License:** `LicenseRef-custom` (`All Rights Reserved` in `neoforge.mods.toml`)
- **Output JAR (staged in `_build/port-26-jars/`):** `letsdo-herbalbrews-neoforge-26.4-1.1.4.jar`
- **Workspace:** `_build/port-src-lan/projects/lets-do-herbalbrews`
- **GL Scan:** `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Port Changes
- Ported to Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Architectury `[23.0,)`, and `foundation` `[1.1.0,)`.
- Migrated brewing station screens/renderers, moved `worldgen/configured_feature` -> `worldgen/feature` and expanded `random_patch` into `placed_feature` `26.4` schema, generated `assets/herbalbrews/items/*.json` (42 items including `flask` `custom_model_data` `range_dispatch`), updated all 33 vanilla & brewing recipes to MC `26.4` `Ingredient` syntax, and updated 10 `recipe_unlocked` advancement criteria (`"recipe"` -> `"recipes"`).
- No source code, patches, or JAR artifacts are committed to this repository due to `ARR` / `Custom` licensing.


### Live R3 Boot & 26.4 Schema Fixes
- Custom recipes (`CauldronRecipe`, `TeaKettleRecipe`): Migrated `Codec`/`StreamCodec` from `ItemStack` to `ItemStackTemplate` so `RegistryDataLoader` does not construct `ItemStack` instances before components bind.
- Advancements: Unwrapped `location` arrays to `LootItemCondition`/`all_of`, migrated `block_state_property` -> `match_block`, and replaced `all_effects.json` icon `nbt` (`CustomModelData`) with `components` (`minecraft:custom_model_data`).
