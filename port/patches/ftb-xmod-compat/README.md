# FTB XMod Compat — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream repo:** `https://github.com/FTBTeam/FTB-XMod-Compat`
- **Base branch:** `1.21.11/dev` (`90cf197`)
- **License:** All Rights Reserved (**`README.md` only** — no ARR code, patches, or jars committed)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Java `25`, Gradle `9.4.1`, ModDevGradle `2.0.150`
- **Status:** **COMPILED / GL_SCAN PASS** (awaiting Wave 3 live server integration boot)
- **Output jar:** `ftb-xmod-compat-neoforge-26.4.0.jar` (`86,754` B, `56` classes, staged outside repo)
- **Bytecode GL/Vulkan scan:** `GL_SCAN=0/0/0/0/0 GL11=0` (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`, `GL11`)

## Summary of Changes (Local LAN Build Only)

1. **Build toolchain conversion (Architectury Loom -> ModDevGradle `2.0.150`):**
   - Converted `settings.gradle`, `build.gradle`, `gradle.properties`, and `neoforge/build.gradle` to standalone NeoForge ModDevGradle `2.0.150` on Gradle `9.4.1` and JDK `25`.
   - Wired `dev.ftb.mods:ftb-library-neoforge:26.4.0.1-SNAPSHOT`, `dev.ftb.mods:ftb-teams-neoforge:26.4.0.5-SNAPSHOT`, and `dev.ftb.mods:ftb-quests-neoforge:26.4.0.10-SNAPSHOT` from `mavenLocal()`, plus `compileOnly` against live MC `26.4` pack jars (`jei-26.4-neoforge-32.4.0.8.jar`, `kubejs-neoforge-26.4-8.0.6.jar`, `rhino-2101.2.8-local.1797283071.jar`, `Jade-mc26.4-NeoForge-26.4.1.jar`, `curios-neoforge-18.0.0-beta.2+26.4.jar`, `waystones-neoforge-26.4-26.4.0.1.jar`, `balm-neoforge-26.4-26.4.0.3.jar`).
   - Dropped Architectury runtime dependency (matching `ftb-library`, `ftb-teams`, and `ftb-quests` `26.4`), migrating `Platform.isModLoaded` to `dev.ftb.mods.ftblibrary.platform.Platform.get().isModLoaded(...)`, `LifecycleEvent.SETUP` to `FMLCommonSetupEvent`, and `@ExpectPlatform` in `StagesSetup` to direct NeoForge `StagesSetupImpl` invocation.
   - Updated `META-INF/neoforge.mods.toml` dependency ranges to match live 26.4 mod versions (`ftblibrary [26.4.0.1,)`, optional `ftbquests [26.4.0,)`, `ftbteams [26.4.0,)`, `jei [32.4,)`, `kubejs [26.4,)`, `jade [26.4,)`).
2. **Active Pack Compat Modules Preserved Intact:**
   - **FTB Quests <-> JEI (`ftbquests/jei/*`, `ftbquests/recipemod_common/*`):** Updated `QuestCategory`, `LootCrateCategory`, and `LootCrateTextRenderer` from `GuiGraphics` / `drawString` to MC `26.4` `GuiGraphicsExtractor` / `text`; updated `ItemIcon.getStack()` (`ItemStackTemplate`) `.copy()` calls in `WrappedQuest` and `WrappedLootCrate` to `.create()`; fixed `QuestRecipeManagerPlugin` and `LootCrateRecipeManagerPlugin` `IRecipeType` matching (`recipeCategory.equals(JEIRecipeTypes.QUEST / LOOT_CRATE)` instead of `instanceof` category).
   - **FTB Quests <-> Jade (`generic/jade/JadePlugin`, `ftbquests/jade/*`):** Compiled intact against `Jade-mc26.4-NeoForge-26.4.1.jar`.
   - **FTB Quests <-> KubeJS (`neoforge/ftbquests/kubejs/*`):** Migrated `FTBQuestsKubeJSPlugin` and event wrappers (`CustomTaskKubeEvent`, `CustomRewardKubeEvent`, `CustomFilterItemKubeEvent`, `QuestObjectCompletedKubeEvent`, `QuestObjectStartedKubeEvent`) from Architectury events to NeoForge `FTBQuestsEvent.{CustomTask,CustomReward,TaskProgress,QuestProgress,ChapterProgress,FileProgress}` and `FTBQuestsClientEvent.CustomFilterDisplayItems`; guarded `FTBQuestsKubeJSWrapper.getData(Level, UUID)` against null team lookup.
   - **FTB Teams <-> KubeJS (`neoforge/ftbteams/kubejs/*`):** Migrated `FTBTeamsKubeJSPlugin` to `FTBTeamsEvent.{PlayerJoinedPartyTeam,PlayerLeftPartyTeam}` (guarding nullable `data.player()` on party leave).
   - **FTB Library <-> KubeJS Stages (`generic/gamestages/neoforge/KubeJSStageProvider`):** Compiled intact against `kubejs-neoforge-26.4-8.0.6.jar` (`PlayerKJS`).
3. **Optional Soft-Hooks Excluded (Target Mods Not Present on MC 26.4 or in Pack):**
   - Upstream `FTBXModCompat` gates every third-party integration as optional (`Platform.isModLoaded(...)`, `type = "optional"` in `neoforge.mods.toml`, and `kubejs.plugins.txt` mod-ID gating). The following optional soft-hooks have no MC 26.4 target mod (and are not in the OalgoCraft pack) and were excluded at compile time without altering core pack compat:
     - `ftbchunks` (including `ftbchunks/waystones` minimap icons, `ftbchunks/ftbessentials`, `ftbchunks/ftbranks`, and `FTBChunksKubeJSPlugin`)
     - `ftbranks`, `ftbessentials`, `ftbfiltersystem` (and `FFSKubeJSPlugin`)
     - `roughlyenoughitems` (`REI`)
     - `magic_coins`, `gamestages` (already commented out upstream in `1.21.11/dev`), `luckperms`, `itemfilters` (already commented out upstream)
   - Note: `waystones` integration in `ftb-xmod-compat` consists solely of FTB Chunks map/minimap waystone icons (`WaystoneMapIcon extends StaticMapIcon`, `MapIconEvent`), so it is inactive without `ftbchunks`; `curios` has no Java references in `1.21.11/dev`.
