# cratedelight (26.4 NeoForge Port)

- **Origin:** `Axperty/CrateDelight-NeoForge` (`26.3-neoforge`, `MIT`)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`, MDG `2.0.150`
- **Output:** `_build/port-26-jars/cratedelight-26.09.15-26.4-neoforge.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Summary of Port Changes
- Updated `build.gradle` and `gradle.properties` for MC `26.4` + NeoForge `26.4.0.32-beta` + MDG `2.0.150`.
- Registered `PEANUT_CRATE` and `GROUND_CINNAMON_BAG` in `BlockRegistry`, `ItemRegistry`, and `CreativeTabRegistry` (`expandeddelight` compat) matching existing block/item models, textures, and `loot_table/blocks/*.json`.
