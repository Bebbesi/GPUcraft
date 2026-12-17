# Autumnity — MC 26.4 Port Notes

- **Slug:** `autumnity`
- **Upstream Source:** Team Abnormals `autumnity` (`6.1.1` / MC `1.21.1`)
- **License:** `LicenseRef-Abnormals-License` (restricted; source and patch files are kept out of the public `port/` repository tree; local build workspace lives in `_build/port-src-lan/projects/autumnity/`)
- **Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / ModDevGradle `2.0.150` / JDK `25`
- **Depends On:** `blueprint` (`26.4-8.2.6`)
- **Output Artifact:** `autumnity-26.4-6.1.1.jar`

## Port Summary
- Updated build configuration to ModDevGradle `2.0.150` / JDK `25` and NeoForge `26.4.0.32-beta`, excluding datagen-only `core/data/**` and absent optional integration sources.
- Migrated all blocks (`AutumnityJackOLanternBlock`, `RedstoneJackOLanternBlock`, `AbstractLargePumpkinSliceBlock`, `LargePumpkinSliceBlock`, `CarvedLargePumpkinSliceBlock`, `MapleLogBlock`, `SappyLogBlock`, `MapleLeavesBlock`, `FoulBerryBushBlock`, `TallFoulBerryBushBlock`, `PancakeBlock`, `TurkeyBlock`, `SnailGooBlock`, `SnailGooFullBlock`, `SnailShellBlock`, maple chests), items (`SnailShellChestplateItem`, `AutumnityArmorMaterials` + `equipment/snail.json`, `TurkeyEggItem`, `SyrupBottleItem`, `TurkeyItem`, maple boats), and potions (`AutumnityPotions` + data-driven `recipe/brewing/*.json` mixes for `autumnity:extension`).
- Migrated entities (`Snail`, `Turkey`, `ThrownTurkeyEgg`, AI goals), worldgen features (`MapleTreeFeature`, `FallenLeavesFeature`, `NoiseSelectorFeature`, `PumpkinFieldsPumpkinFeature`, `FallenLeavesDecorator`), criteria triggers, compat, and mixins (`LakeFeatureMixin`, `ZombieMixin`, `FoxEatBerriesGoalMixin`) to MC 26.4 APIs.
- Migrated entity/particle rendering (`SnailRenderer`, `SnailModel`, `TurkeyRenderer`, `TurkeyModel`, `TurkeyEggRenderer`, `FallingMapleLeafParticle`) to MC 26.4 RenderState / `SubmitNodeCollector` / `SingleQuadParticle` APIs.
- Migrated generated & main JSON schemas (`worldgen/feature`, inline `BlockStateProvider` `{"id": ...}` objects, `worldgen/noise/*.json` `base_octave`/`base_amplitude`/`octave_count`/`amplitude_modifiers`, `wolf_variant/spicy.json` `assets`/`baby_assets`/`spawn_conditions`, `neoforge/biome_modifier` flat `Weighted<SpawnerData>` `type`/`count`/`weight`, `flower_maple_forest.json` inline `random_patch` unwrapping, `BlockState` `"Name"`/`"Properties"` in `placed_feature`/`processor_list`, `SpawnerData` `minCount`/`maxCount` -> `count` in `structure/maple_hut.json`, `worldgen/biome/*` `attributes`/`carvers`, `recipe` ingredients & `minecraft:chain` -> `minecraft:iron_chain`, `116` `recipe_unlocked` `"recipe"` -> `"recipes"`, `neoforge:add_spawns`) and generated `assets/autumnity/items/*.json`.
- Verified `GL_SCAN=0/0/0/0/0 GL11=0` via `scan_gl.py` and validated all datapack JSONs against MC `26.4` `RegistryDataLoader` codecs (`0` schema errors).
- Batch 8 Tier-2 data repair: migrated `9` `farmersdelight:cutting`/salvaging recipes to `"neoforge:ingredient_type": "neoforge:compound"`/`"farmersdelight:item_ability"`, migrated `1` advancement (`fungivore_diet.json`) to single-object `LootItemCondition` / `"entity_type"`, and migrated `81` loot tables (`"condition"`, `"modifier"`, `"match_block"`). Verified `0` schema/reference errors via MC 26.4 `DataCodecAudit` and `GL_SCAN=0/0/0/0/0 GL11=0`.
