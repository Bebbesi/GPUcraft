# Buzzier Bees — MC 26.4 Port Notes

- **Slug:** `buzzier-bees`
- **Upstream Source:** Team Abnormals `buzzier-bees` (`7.0.1` / MC `1.21.1`)
- **License:** `LicenseRef-Abnormals-License` (restricted; source and patch files are kept out of the public `port/` repository tree; local build workspace lives in `_build/port-src-lan/projects/buzzier-bees/`)
- **Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / ModDevGradle `2.0.150` / JDK `25`
- **Depends On:** `blueprint` (`26.4-8.2.6`)
- **Output Artifact:** `buzzier_bees-26.4-7.0.1.jar`

## Port Summary
- Updated build configuration to ModDevGradle `2.0.150` / JDK `25` and NeoForge `26.4.0.32-beta`, excluding datagen-only `core/data/**` sources.
- Migrated all blocks, items (`BugBottleItem`, `CuringItem`, spawn eggs, banner patterns), potion effects/potions (`BBMobEffects` + 24 data-driven `recipe/brewing/*.json` mixes), entities (`GrizzlyBear`, `Moobloom`, `Bottleable`, `BeeMixin`/`EndermiteMixin`/`SilverfishMixin`/`MobEntityMixin`), and dispenser/trader integrations (`BBCompat`, `BBTrades`) to MC 26.4 APIs.
- Migrated entity/particle rendering (`GrizzlyBearRenderer`, `GrizzlyBearModel`, `GrizzlyBearHeldItemLayer`, `GrizzlyBearHoneyLayer`, `MoobloomRenderer`, `MoobloomFlowerLayer`, `ButtercupBloomParticle`, `AngryBeeBottleProperty`) to MC 26.4 RenderState / `SubmitNodeCollector` / `SingleQuadParticle` APIs.
- Migrated generated JSON schemas (`worldgen/feature`, inline `BlockStateProvider` `{"id": ...}` objects, `neoforge/biome_modifier` flat `Weighted<SpawnerData>` `type`/`count`/`weight`, `recipe` ingredients, `39` `recipe_unlocked` `"recipe"` -> `"recipes"`, `neoforge:add_spawns`) and generated `assets/buzzier_bees/items/*.json`.
- Verified `GL_SCAN=0/0/0/0/0 GL11=0` via `scan_gl.py` and validated all datapack JSONs against MC `26.4` `RegistryDataLoader` codecs (`0` schema errors).
- Batch 8 Tier-2 data repair: migrated `3` advancements (`use_glazed_porkchop.json`, `use_honey_apple.json`, `use_honey_bread.json`) from `"player": [...]` arrays to single-object `LootItemCondition` (`"type": "minecraft:entity_properties"`), and migrated `23` loot tables (`"condition"`, `"modifier"`, `"match_block"`). Verified `0` schema/reference errors via MC 26.4 `DataCodecAudit` and `GL_SCAN=0/0/0/0/0 GL11=0`.
