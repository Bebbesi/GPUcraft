# Twilight Treehouses (`twilight_treehouses`) — MC 26.4 Private LAN Port

- **Upstream Jar:** `TwilightTreehouses-1.0.2-1.21.1-neoforge.jar` (Modrinth `lkU3QIjf`, version `1.0.2`)
- **License:** `LicenseRef-All-Rights-Reserved` (ARR; private LAN decompile & rebuild only — no `changes.patch.txt` or decompiled code committed)
- **Target Platform:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JDK `25`
- **Build Artifact:** `TwilightTreehouses-1.0.2-26.4-neoforge.jar` (`226,163` B)
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` Bytecode Scan:** `0/0/0/0/0` (`GL11=0`)
- **Status:** Compiled (`0` javac errors), JSON/datapack verified & GL/Vulkan scan passed; pending R3 live MC 26.4 server boot verification.

## Technical Notes
- Decompiled `TwilightTreehouses-1.0.2-1.21.1-neoforge.jar` via Vineflower into private `port-src-lan` workspace and reconstructed as a standalone ModDevGradle `2.0.150` project targeting NeoForge `26.4.0.32-beta` / JDK `25`.
- Updated `META-INF/neoforge.mods.toml` dependency ranges (`neoforge [26.4.0.32-beta,)`, `minecraft [26.4,26.5)`, `twilightforest [4.11,)`) and removed the empty `twilight_treehouses.mixins.json` reference.
- Updated `pack.mcmeta` from legacy `pack_format: 48` to MC `26.4` `min_format: 88` / `max_format: 107`.
- Verified all `data/twilight_treehouses/` loot tables (`4` chest tables), worldgen structures (`4` jigsaw structures, `1` structure set, `4` template pools, `1` biome tag referencing 8 valid `twilightforest:*` biomes), and structure `.nbt` files (`treehouse_abode_0`, `treehouse_cabin_0`, `treehouse_chalet_0`, `treehouse_lodge_0`) against Twilight Forest `4.12` (`twilightforest:tf_chest` is handled by TF's `TFRemapper` alias to `twilightforest:chest`, and `minecraft:chain` is handled by vanilla `DataFixTypes.STRUCTURE`).
