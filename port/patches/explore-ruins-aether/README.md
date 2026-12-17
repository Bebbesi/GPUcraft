# Explore Ruins Aether (`explore_ruins_aether`) — MC 26.4 Port

- **Source Artifact:** `explore_ruins_aether-1.0.0-neoforge-1.21.1.jar` (decompiled via `vineflower.jar` in private LAN workspace)
- **License:** `All Rights Reserved` — **no `changes.patch.txt` committed in repo**
- **Target Platform:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JDK `25`
- **Build Artifact:** `explore_ruins_aether-1.0.0-neoforge-26.4.jar` (`149,477` B)
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` Bytecode Scan:** `0/0/0/0/0` (`GL11=0`)
- **Status:** Built via `:jar` (`BUILD SUCCESSFUL`), GL/Vulkan scan passed, all `27` JSON resource/datapack files validated (`0` errors); pending R3 live MC 26.4 server boot verification.

## Port Summary
- Rebuilt standalone ModDevGradle `2.0.150` project (`ExploreRuinsAetherMod` on `@Mod("explore_ruins_aether")`), targeting NeoForge `26.4.0.32-beta`, MC `[26.4]`, and `aether` `[1.5.10,)` in `META-INF/neoforge.mods.toml`.
- Updated `pack.mcmeta` to `min_format: 104`, `max_format: 129`, migrated `7` `worldgen/processor_list/*.json` BlockStates (`"Name"`/`"Properties"` -> `"id"`/`"properties"`), updated all `4` chest loot tables (`cockatrice_nest`, `moa_nest`, `sky_lake`, `small_hellfire_dungeon`) with `"type": "minecraft:uniform"` on `NumberProvider`s + `"modifier"`, and validated all `7` Aether ruin structures (`moa_nest`, `sky_lake`, `holystone_circle`, `holy_shrine`, `valkyrie_ship`, `valkyrie_library`, `small_hellfire_dungeon`), template pools, and structure set (`explore_ruins_aether:aether_structures`).
