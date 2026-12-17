# Armor of the Ages (`1.8.0`) — MC 26.4 Global Loot Modifier Fix

- **Upstream / License:** `DawnOfTimeMC/armoroftheages` (`MIT`; `26.4` source branch unavailable upstream, decompiled via Vineflower into `port-src-lan/projects/armoroftheages/` for clean source-level rebuild)
- **Output Jar:** `armoroftheages-neoforge-26.4-1.8.0.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Root Cause & Source Changes
1. **Removed obsolete `data/neoforge/loot_modifiers/global_loot_modifiers.json`**:
   - In NeoForge `26.4.0.32-beta`, `LootModifierManager` discovers `data/*/loot_modifiers/*.json` via `FileToIdConverter.registry(loot_modifiers)` and parses every JSON file directly with `IGlobalLootModifier.DIRECT_CODEC` (matching `GlobalLootModifierProvider`, which no longer generates `global_loot_modifiers.json`).
   - All 14 `data/armoroftheages/loot_modifiers/*.json` entries already use the MC `26.4` `"type"` schema (`"type": "armoroftheages:add_item"`, `"condition": {"type": "minecraft:all_of", ...}`). Removing the stale `data/neoforge/loot_modifiers/global_loot_modifiers.json` (`{"entries": [...], "replace": false}`) eliminates the `No key type in MapLike[...]` parse error.
2. **Decompile Rebuild (`port-src-lan/projects/armoroftheages/`)**:
   - Rebuilt cleanly under ModDevGradle `2.0.150` / NeoForge `26.4.0.32-beta` / JDK 25 against `yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar`, resolving Vineflower YACL `Option.<T>createBuilder()`, `ImmutableMap.<String, Boolean>builder()`, and enum-array decompile artifacts.
