# Alex's Caves 2.0.4 (Minecraft 26.4 / NeoForge 26.4.0.32-beta)

- **Upstream:** `AlexModGuy/AlexsCaves` (`2.0.4`, commit `3d137ee7`)
- **License:** LGPL-3.0-only
- **Dependency:** `com.github.alexthe666.citadel:citadel-26.4:2.7.1` (from `mavenLocal()`)
- **Artifact:** `alexscaves-2.0.4.jar` (`75,171,059` bytes)
- **Toolchain:** NeoForge ModDevGradle `2.0.150`, Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Java `25`

## Port Summary
- **Core, Blocks, Fluids, Entities, Items & JEI:** Migrated all registries (`ACRegistryIdTracker`, `ItemPropertiesMixin`, `BlockBehaviourPropertiesMixin`, `ACItemRegistry`, `ACBlockRegistry`, `ACFluidRegistry`, `ACEntityRegistry`, `ACFrogRegistry`), `ValueInput`/`ValueOutput` BlockEntity and Entity serialization, `ServerExplosion` (`FrostmintExplosion`, `MineExplosion`, `TephraExplosion`), `EquipmentSlot` & `ArmorType` / `ACArmorMaterial`, `DataComponents` (`FOOD`, `CONSUMABLE`, `REPAIRABLE`), `BonemealSource`, `Item.TooltipContext` / `TooltipDisplay` tooltips, entity `hurtServer`, boat types, and JEI 26.4 (`GuiPipeline`, `ACRecipeMaker`, `AlexsCavesPlugin`) without stubbing features.
- **RenderPearl Client Rendering & Shaders:** Ported all custom entity/blockentity/item/armor renderers, particles, `CaveBookPipRenderer`, `ACItemstackRenderer`, `ACItemTintSource`, `ACItemRangeProperty` (registered via `DeferredRegister` on `ClientRegistries` + `RegisterClientPayloadHandlersEvent` for bidirectional `update_item_tag`), `ACRenderTypes` (`RenderPipeline` / `RenderSetup`), `ClientProxy` extensions/fluid models, and `#version 330` shaders & `post_effect/*.json`. Zero GL11/OpenGL calls (`scan_gl.py` = `0/0/0/0/0 GL11=0`).
- **Assets & Datapacks (26.4 Schema):** Generated all `481` `assets/alexscaves/items/*.json` item model definitions (custom ISTER items, tinted `cave_info`/`gazing_pearl`/`jelly_bean`/`biome_treat`, `item_range` variants, 43 spawn eggs with dedicated `template_spawn_egg` textures & original color tints); migrated all `6` cave biomes to MC `26.4` `attributes`/`carvers`, all `76` `worldgen/feature/` definitions (`random_patch` -> `simple_block` + placement), `placed_feature/` (`random_offset` -> `offset`), `stonecutting` / `smithing_trim` / `crafting` / `furnace` recipes (`466` updated, `57` data-driven `brewing` recipes verified).
