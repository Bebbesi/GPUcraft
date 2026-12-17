# chefs-delight (26.4 NeoForge Port)

- **Origin:** `chefsdelight-1.0.6.jar` (`MIT`, 1.21 NeoForge; no public 26.x NeoForge branch)
- **Decompilation:** `vineflower.jar` into non-repo workspace (`_build/port-src-lan/decompiled/chefs-delight`)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Output:** `_build/port-26-jars/chefsdelight-26.4-1.0.6.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle`, `gradle.properties`, and `neoforge.mods.toml` for MC `26.4` (`versionRange="[26.4,)"`) + NeoForge `26.4.0.32-beta` + MDG `2.0.150` + `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`.
- Updated `ChefsDelight.java` (`ModConfig.Type.SYNCED`), `Config.java` (`@SuppressWarnings`), and `VillageStructures.java` (`Identifier` / MC 26.4 `StructureTemplatePool` + `Registry<StructureProcessorList>` access).
- Migrated `ModVillagers.java` to `Registries.POINT_OF_INTEREST_TYPE` / `Registries.VILLAGER_PROFESSION` with MC 26.4 `tradeSetsByLevel` (`chefsdelight:chef/level_1..5` and `chefsdelight:cook/level_1..5`), and replaced the removed `VillagerTradesEvent` handler (`ModEvents.java`) with complete MC 26.4 datapack `trade_set`, `tags/villager_trade`, and `villager_trade` JSONs (41 total Chef & Cook trades preserved faithfully).

- **Batch2 (`REBOOT_W31_BATCH2`):** Fixed `loot_table/chests/cooker.json` (`"type": "minecraft:uniform"` added to `"rolls"`).
- **Batch3 (`REBOOT_W31_BATCH3`):** Guarded `Config.onLoad(ModConfigEvent)` against `ModConfigEvent.Unloading` so server shutdown does not throw `Cannot get config value before config is loaded`.

> Per decompiled-origin policy, no decompiled source or diffs are committed to this repository.
