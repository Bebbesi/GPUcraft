# supplementaries-squared — MC 26.4 Port Status

- **Upstream jar:** `suppsquared-neoforge-1.21-1.2.18.jar` (Modrinth / CurseForge)
- **License:** `Supplementaries Team License v.1.4` (custom ARR / non-redistribution license — **`README.md` only**, no `changes.patch.txt` or decompiled source committed)
- **Status:** **Compiled & Staged** (`suppsquared-neoforge-26.4-1.2.18.jar`, `744,241` B, `GL_SCAN=0/0/0/0/0 GL11=0`)
- **Target:** MC `26.4`, NeoForge `26.4.0.32-beta`, MDG `2.0.150`, JDK 25, `moonlight:26.1.2-4.4.3`, `supplementaries:26.1.2-4.0.3`
- **Source-Port Notes (`port-src-lan/projects/suppsquared/` via Vineflower decompile):**
  - `build.gradle`, `gradle.properties`, `settings.gradle`, `META-INF/neoforge.mods.toml`: configured standalone MDG `2.0.150` targeting NeoForge `26.4.0.32-beta`, JDK 25, `-Xmx1536m`, and `mavenLocal()` deps (`moonlight-{common,neoforge}:26.1.2-4.4.3`, `supplementaries-{common,neoforge}:26.1.2-4.0.3`); updated `neoforge.mods.toml` version ranges (`[26.4,)`).
  - `SuppSquared.java`: migrated `SoundType.*` -> `BlockSoundSets.*`, `Blocks.WHITE_WOOL` -> `Blocks.WOOL.white()`, `mapColor(DyeColor)` -> `MapColor.DYE_TO_DEFAULT_COLOR.pick(...)` / `MapColor.COLOR_GRAY` / `MapColor.COLOR_RED`, and `PushReaction.DESTROY` -> `PushReaction.POPPED`.
  - `ColoredSackBlock.java`: replaced `color.getMapColor().col` with `MapColor.DYE_TO_DEFAULT_COLOR.pick(color).col`.
  - `PlaqueBlock.java` & `PlaqueBlockTile.java`: migrated `DirectionProperty` -> `EnumProperty<Direction>` and `getUpdateTag(HolderGetter.Provider)`.
  - `PlaqueEditScreen.java` & `PlaqueTileRenderer.java`: migrated `poseStack.mulPose(...)` -> `poseStack.rotate(...)`.
  - `HeavyKeyItem.java`: replaced removed `verifyComponentsAfterLoad` with `ensureUuid` helper.
  - `data/suppsquared/loot_table/**/*.json` (`39` files, Batch 6): migrated all block loot tables to MC/NeoForge `26.4` schema (`"conditions"` -> singular `"condition"` / `minecraft:all_of`, `"functions"` -> `"modifier"` / inline list, `"condition"`/`"function"` -> `"type"`, `rolls`/`count` ints, and `"global_conditions"` / `"forge:mod_loaded"` -> `"neoforge:conditions"` / `"neoforge:mod_loaded"`).
- **Next step:** Runtime boot verification in W31 staging (`T3.1`) alongside `moonlight` and `supplementaries`.
