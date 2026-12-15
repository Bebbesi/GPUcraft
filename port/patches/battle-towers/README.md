# Battle Towers (`battle-towers`)

- **Upstream MC:** `26.2` (`battle-towers-1.3.0.jar`, `modId=mr_battle_towers`)
- **Target MC:** `26.4` / NeoForge `26.4.0.32-beta`
- **License:** `GPL-2.0-or-later`
- **Source:** https://github.com/n643064/BattleTowers
- **Built jar:** `battle-towers-1.3.0+26.4-neoforge.jar` (58,819 bytes)
- **Bytecode GL/GLFW scan:** `0` `.class` files (pure datapack mod — **PASS**)
- **Status:** **BUILT**

Repackaged from the official Modrinth `26.2` datapack mod (`0` Java classes, `modLoader = 'javafml'`, `loaderVersion = '[1,)'`, `pack_format = 107.1`, no upper MC version lock in `META-INF/neoforge.mods.toml`). The GitHub `master` branch still uses `1.20.x` plural folder names (`functions`, `loot_tables`, `structures`), whereas the Modrinth `26.2` jar already uses `26.x` datapack layout.

## Wave 8 Fix (MC 26.4 processor_list schema)
- Converted `output_state` in `data/battle_towers/worldgen/processor_list/remove_barriers.json` and `tower_flavor.json` from pre-26.4 `{"Name": "..."}` to MC 26.4 block-state string format (`"minecraft:air"`, `"minecraft:mossy_cobblestone"`) per `BlockState.CODEC`.
