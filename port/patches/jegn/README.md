# jegn (Overgunned / Just Enough Guns NeoForge)

- **Upstream**: https://github.com/maoruiQa/just-enough-guns-neoforge
- **Branch/Base**: `neoforge-26.4` (v1.8.5)
- **License**: `GPL-3.0-only` (`GNU General Public License v3.0`)
- **Status**: `BUILT_CLEAN_GL_0` (live R3 server boot green)

## Changes Applied (`changes.patch.txt`)
- Updated `gradle.properties`: `neo_version=26.4.0.32-beta` (aligned with pinned NeoForge `26.4.0.32-beta` / MC `26.4` / GeckoLib `5.6-alpha-1` / JDK 25).
- Replaced `org.lwjgl.opengl.GL` / `GL11.glFinish()` in `ttv.migami.jeg.client.GunClientEvents.flushRenderQueue()` with RenderPearl `RenderSystem.tryGetDevice()` + `GpuFence.awaitCompletion(1_000_000_000L)`.
- Migrated datapack `data/jeg/recipes` -> `recipe/` (MC 26.4 string/tag ingredient format) and `loot_tables` -> `loot_table/`, and fixed unregistered `jeg:*` item IDs in `faction_raid_reward.json`, `terror_phantom_reward.json`, and `terror_phantom_supply.json`.

## Verification
- `gradle jar check`: `BUILD SUCCESSFUL` (all 6 assertion suites passed: `checkExplosionShake`, `checkMagazineMode`, `checkRaidBalance`, `checkVehicleDamage`, `checkVehicleDamageModifiers`, `checkVehicleGeometry`).
- `scan_gl.py`: `jegn-1.8.5+neoforge26.4.jar: GL_SCAN=0/0/0/0/0 GL11=0`.
