# Aether Villages (`aether_villages`) — MC 26.4 Port

- **Source Artifact:** `AetherVillages-1.21.1-1.0.8-neoforge.jar` (decompiled via `vineflower.jar` in private LAN workspace)
- **License:** `All Rights Reserved` — **no `changes.patch.txt` committed in repo**
- **Target Platform:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JDK `25`
- **Build Artifact:** `AetherVillages-26.4-1.0.8-neoforge.jar` (`644,662` B)
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` Bytecode Scan:** `0/0/0/0/0` (`GL11=0`)
- **Status:** Built via `:jar` (`BUILD SUCCESSFUL`), GL/Vulkan scan passed, all `13` JSON datapack resources validated (`0` errors); pending R3 live MC 26.4 server boot verification.

## Port Summary
- Rebuilt standalone ModDevGradle `2.0.150` project (`AetherVillagesNeoForge` / `AetherVillagesMain` on `@Mod("aether_villages")`), targeting NeoForge `26.4.0.32-beta`, MC `[26.4]`, and `aether` `[1.5.10,)` in `META-INF/neoforge.mods.toml`.
- Updated `pack.mcmeta` to `min_format: 104`, `max_format: 129`, marked optional external biome references (`aether_redux:*`, `#ancient_aether:is_ancient_aether_biome`) as `"required": false` in `tags/worldgen/biome/collections/{aether_redux,ancient_aether}_biomes.json`, migrated Olympic Citadel loot tables (`"type": "minecraft:uniform"` + `"modifier"`), and validated Olympic Citadel structure, template pools, and `deep_aether_biomes`.
