# OalgoCraft MC 26.4 — Wave 31 Integration Test Report (JDK 26 + AOT Cache + Native Vulkan on `drake666`)

> **Date:** 2026-12-17
> **Branch:** `agent/port-26` (base `c3adc60`)
> **Target:** Minecraft `26.4` · NeoForge `26.4.0.32-beta` · JDK `25.0.5.1+2` (build) · Java `26` (`26.0.2.1`, runtime + AOT) · Dedicated Server & Native Vulkan Client (`NVIDIA GeForce GTX 1080 Ti`, `drake666`)
> **Server Result (`w31_final3`):** **`296 / 296 = 100.0%` LIVE GREEN** (`QUAR=0`, `+114` new jars / `42` rebuilt W30 jars over W30's `183` backup, `364` distinct root `modId`s / `391` total incl. JiJ), `0` `RegistryDataLoader` errors, `SJR=0`, `SHUT=0`, `FATAL=0`, `25,949` advancements, `508` bulk compression chains (`12` overrides), `15` FTB quest Age unlocks, `4/4` smoke commands `OK` across **Cold**, **AOT Train**, and **Warm AOT Run** (`POSTCHECK_JAVA_PIDS=0`).
> **Client Vulkan Result (`w31_client_vulkan_final_296.log`):** **`296 / 296 = 100.0%` NATIVE VULKAN TITLE SCREEN** (`117.7s` incl. `15.2s` post-reload idle stability, `0` exclusions, `0` crashes, `296` outer + recursive JiJ `GL_SCAN=0/0/0/0/0 GL11=0`, `Using graphics backend Vulkan`, `NVIDIA GeForce GTX 1080 Ti`, `Vulkan 1.4.312 NVIDIA 582.78`, `LWJGL 3.4.3+4`, SDL `windows`, `OpenAL initialized`, `Sound engine started`, `22 / 22` `TextureAtlas`es created, `RealmsAvailability` reached, `0` `ShaderManager`/`PalettedPermutations`/`PostChain`/`clearResourcePacksOnError`/`rollbackResourcePacks` errors).

---

## 1. Executive Summary & Pre-Flight Verification

Wave 31 completes the full **296-jar** MC `26.4` / NeoForge `26.4.0.32-beta` / RenderPearl Native Vulkan port across both the dedicated server (`C:\oalgocraft-boot\server-w22-jdk26\`) and the native Vulkan client (`C:\oalgocraft-boot\client-w31-jdk26\`).

| Verification Gate | Result | Evidence / Scope |
|---|---|---|
| **Jar Staging & Deduplication** | **`296` outer jars (`0` dups)** | `129` W30 unmodified + `11` W30 identical in `port-26-jars` + `42` W30 rebuilt + `114` new W31 (`1` W30 superseded: `better-advanced-tooltips-2604.1.1-local.1797281639.jar`; `port-26-jars` = `167` jars, MD5-exact across server, client, and `game/mods`) |
| **Root & JiJ `modId` Graph** | **`0` dup / `0` missing deps** | `364` distinct root `modId`s, `391` total incl. JiJ (`98` JiJ selected by FML `JarInJarDependencyLocator`), `0` missing required server or client deps |
| **Bytecode GL / Vulkan Scan (`scan_gl.py`)** | **`296` outer + JiJ CLEAN (`BAD=0`)** | `296 / 296` outer + recursive nested JiJ jars = **`0/0/0/0/0 GL11=0`** |
| **Dedicated Server (`w31_final3`, `g1_tuned`)** | **`296 / 296 = 100.0%` PASS** | Cold `182.620s` (`mc_done=8.760s`), AOT Train `152.123s` (`347,406,336 B`), Warm AOT `148.274s` (`mc_done=1.099s`, `reg_errs=0`, `SJR=0`, `SHUT=0`, `FATAL=0`, `DM=22`, `4/4` cmds `OK`) |
| **Native Vulkan Client (`T3.3`)** | **`296 / 296 = 100.0%` PASS** | `TITLE_SCREEN_REACHED` in `117.7s` (`15.2s` post-reload idle, `0` excluded, `0` crashes, `OpenAL` + `Sound engine started`, `22/22` atlases incl. `blocks.png-atlas` `8192x8192x1` & `items.png-atlas` `8192x4096x0`, `RealmsAvailability`, `0` shader/palette/reload errors) |
| **Google Drive Parity (`01-ported-jars`)** | **`296 / 296` EXACT PARITY** | `DRIVE_TOTAL_FILES=296`, `DUPLICATES=0`, `MISSING=0`, `SIZE_MISMATCH=0`, `EXTRA_NON_PACK_ON_DRIVE=0` |

---

## 2. Summary of Wave 31 Ports, Rebuilds & Blocked Items

All builds used portable Temurin JDK `25.0.5.1+2` (`C:\oalgocraft\_build\jdk25`) and Gradle `9.4.1`, emitted to `C:\oalgocraft\_build\port-26-jars\` (`167` staged jars in total: `114` new W31 + `42` rebuilt W30 + `11` W30 unchanged), every single one verified at `0/0/0/0/0 GL11=0`.

### 2.1 Wave 1 — Foundation Libraries & R1 Standalone Ports (`11 / 11` GREEN)

| Task | Family / Mod | Final Jar(s) | Size (B) | GL Scan | Key Wave 31 Changes & Runtime Fixes |
|---|---|---|---:|---|---|
| **T1.1** | FarmersDelight + Ecologics | `FarmersDelight-26.4-1.3.0.jar`, `Ecologics-NeoFab-26.4-2.8.1.jar` | 2,958,116 / 2,215,050 | `0/0/0/0/0 GL11=0` | Un-stubbed `CuttingBoardDispenseBehavior`/`SafetyNetBlock`; migrated 302 recipes (`CuttingBoardRecipe` lazy items), 206 advancements, `create:*` compat recipes, particles (`STAR`/`STEAM`/`SPARKLE`), and `Ecologics` FD compat (`36` errors cleared). |
| **T1.2** | CodxLib + Alex's Mobs | `codxlib-1.6.1-neoforge+26.4.jar`, `alexsmobs-2.2.3-neoforge+26.4.jar` | 194,461 / 27,609,701 | `0/0/0/0/0 GL11=0` | Ported `codxlib` to 26.4; completed `alexsmobs` 26.4 entities, tick-1 AI/fluid fixes, loot/advancements, and client Vulkan render guards. |
| **T1.3** | Moonlight Lib | `moonlight-26.1.2-4.4.3-neoforge.jar` | 2,271,947 | `0/0/0/0/0 GL11=0` | Ported `:neoforge` + `:common` to 26.4 (`publishToMavenLocal`); disabled/replaced legacy GL paths and dynamic `light.glsl` `#version` override for native Vulkan (`ShaderManager.apply` `0` errors). |
| **T1.4** | Create + Catnip + Ponder + Flywheel | `create-26.4-6.0.11.jar`, `catnip-neoforge-1.0.99999+mc26.4.jar`, `ponder-neoforge-1.0.99999+mc26.4.jar`, `flywheel-neoforge-1.0.7-mc26.4.jar` | 19,078,741 / 624,095 / 331,193 / 421,540 | `0/0/0/0/0 GL11=0` | `Flywheel` Vulkan-safe OFF backend + `MinecraftMixin` `(GameLoadCookie, Throwable)`; `PaletteBlockPartial` `.setId`, `AnalogLeverBlock`, `CreateAdvancement` lazy icons, `RuntimeDataGenerator` (`169` JSONs), `LazyFluidResultList`/`SequencedAssemblyRecipe`, `AllCommands`/`CatnipCommands`/`PonderCommands` (`141` nodes), distinct `FluidParticleClientFactory` providers, lazy `PonderTagBuilder` `Supplier<ItemStack>`, `OpenCreateMenuButton` `areComponentsBound()` + `GuiPipeline.TEXTURED` `goggles.png` on `TitleScreen`, migrated trim atlases (`minecraft:trim_base`), synced embedded JiJ jars. |
| **T1.5** | Trimmed | `trimmed-neoforge-26.4-4.0.1+mc26.4-neoforge.jar` | 271,961 | `0/0/0/0/0 GL11=0` | Resolved 148 javac errors, migrated item model/override pipeline, `ClientMapManager` non-deadlocking reload, and datapack map codecs to MC 26.4. |
| **T1.6** | Platform | `Platform-neoforge-26.4-1.4.0.2640.1.jar` | 555,440 | `0/0/0/0/0 GL11=0` | Resolved 446 javac errors (`DynamicRecipeProvider`, client render decoupling, command/entity APIs). |
| **T1.7a** | MekaWeapons | `MekaWeapons-26.4-4.4.jar` | 256,235 | `0/0/0/0/0 GL11=0` | Wired against `Mekanism-Suite-26.4.jar`; fixed creative tab build and `mekaweapons` module registration. |
| **T1.7b** | Mekanism Lasers | `mekanism_lasers-1.1.10.3-c-prerelease.jar` | 193,468 | `0/0/0/0/0 GL11=0` | Rebuilt against `Mekanism-Suite-26.4.jar`; ARR source untouched in `changes.patch.txt` (`README.md` only). |
| **T1.7c** | Compact Mekanism Machines Plus | `CompactMekanismMachinesPlus-26.4-0.4.2.jar` | 121,491 | `0/0/0/0/0 GL11=0` | Ported 29 files against `Mekanism-Suite-26.4.jar`; verified clean block/tile/recipe registration. |
| **T1.8** | Building Gadgets 2 | `buildinggadgets2-26.4.0.1.jar` | 3,866,654 | `0/0/0/0/0 GL11=0` | Migrated MDG `2.0.150` project, `RenderType`/networking/menus/data components to 26.4 + Vulkan-safe rendering. |
| **T1.9** | Marieslib + Nourished | `marieslib-0.1.2-beta.3.jar`, `nourished-0.2.7-beta.5.jar` | 1,790,584 / 4,326,249 | `0/0/0/0/0 GL11=0` | Ported `marieslib` (`RegistryLifecycleManager`) and `nourished` (`5` nutrients, `7` tokens, `21` tag entries). |

### 2.2 Wave 2 — R2 Core Families, Addons & Dependencies (`22 / 22` Task Groups GREEN)

| Task | Family / Scope | Final Jar(s) | Total Family Size (B) | Key Wave 31 Fixes |
|---|---|---|---:|---|
| **T2.1** | Amendments | `amendments-26.1.2-3.1.1-neoforge.jar` | 1,248,103 | Updated to `moonlight` 26.4; fixed `dragon_fireball_trail` `PARTICLE_PROVIDER` & server mixins. |
| **T2.2** | Supplementaries + SuppSquared | `supplementaries-26.1.2-4.0.3-neoforge.jar`, `suppsquared-neoforge-26.4-1.2.18.jar` | 14,725,143 | `RedMerchantSpawnerMixin` `(LevelReader, BlockPos)`, `CompatFarmersDelightTomatoMixin`, `ash_from_burning_mobs.json`, 36 flute songs, `create:*` recipes, Vulkan `#include` shader & `trim_base` atlas migration. |
| **T2.3** | PlayerAnimationLib + Better Combat | `PlayerAnimationLib-1.3.1+mc.26.x-26.4-neoforge.jar`, `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar`, `bettercombat-neoforge-3.2.2+26.4.jar` | 2,677,234 | ZigyTheBird `player_animation_library` + KosmX `playeranimator` + `bettercombat` (`WeaponRegistry`, Vulkan-safe animation layers). |
| **T2.4** | CodeChickenLib + BrandonsCore + Draconic Evolution | `CodeChickenLib-26.4-4.6.1.1.jar`, `BrandonsCore-26.4-3.2.1.9999.jar`, `Draconic-Evolution-26.4-3.1.4.9999.jar` | 8,703,103 | Eliminated all 49 legacy GL calls (`0/0/0/0/0 GL11=0`); ported reactor/module/packet/recipe codecs, `DragonModel`/`EndCrystalModel`, `RenderTileStabilizedSpawner`, and lazy `ShieldHudElement`/`ClientEventHandler` `mc()` accessors to 26.4. |
| **T2.5** | ZeroCore2 + Extreme Reactors 2 | `ZeroCore2-26.4-2.4.21.jar`, `ExtremeReactors2-26.4-2.4.28.jar` | 3,887,406 | Ported multiblock core, turbine/reactor registries, recipes, and client screens without GL11. |
| **T2.6** | Aether Family (`4` jars) | `aether-26.4-1.5.10-neoforge.jar`, `deep_aether-26.4-1.1.5.1.jar`, `AetherVillages-26.4-1.0.8-neoforge.jar`, `explore_ruins_aether-1.0.0-neoforge-26.4.jar` | 85,971,083 | `META-INF/enumextensions.json` (`DEEP_AETHER_COMBINER`), `AltarRepairRecipe`/`CombinerRecipe` `ItemStackTemplate`, `SuggestionProviders.serverOnly`, `ValkyrieModel` `HumanoidModel` `hat` hierarchy, 15 GLMs + 509 LTs + `aether_redux`/`ancient_aether` optional biomes + `trim_base` atlases. |
| **T2.7** | Twilight Forest + Treehouses | `twilightforest-26.4.0-4.12-universal.jar`, `TwilightTreehouses-1.0.2-26.4-neoforge.jar` | 26,641,419 | Ported dimension/bosses/recipes/advancements/TF structure features cleanly to 26.4 (`textures/palettes/trim/`). |
| **T2.8a** | Citadel + Alex's Caves | `citadel-26.4-2.7.1.jar`, `alexscaves-2.0.4.jar` | 78,187,973 | `.delayedComponent(REPAIRABLE)` on `GalenaGauntletItem`/`ExtinctionSpearItem`/`PrimitiveClubItem`, obsolete GLM removal, `watcher_perspective.json` lowercase targets, `trim_base` atlas, `ACInternalShaders` / `CitadelInternalShaders` cleanups. |
| **T2.8b** | Mowzie's Mobs | `mowziesmobs-26.4-1.8.2.jar` | 36,087,699 | Ported boss entities, abilities, animation/GeckoLib bindings, and lazy `RenderWroughtnaut` Vulkan-safe renderers. |
| **T2.9** | Patchouli + Ars Nouveau Family (`5` jars) | `Patchouli-26.4-94-NEOFORGE.jar`, `ars_nouveau-26.4-5.14.0.jar`, `ars_additions-26.4-21.3.0.jar`, `ars_ocultas-26.4-2.6.2.jar`, `arseng-2.1.1-beta.jar` | 22,431,297 | `BookCrashHandler` null guard; `archwood_forest.json` step-9 feature cycle fix; `ChunkMapMixin`/`PaintingMixin`/`ANServerPlayerMixin`; `ToggleLightCommand`/`DebugLecternCommand` permissions; `DocumentationRegistry` lazy `Supplier<ItemStack>` + `client_reload` guard; loot/GLM/tag fixes. |
| **T2.10** | Iron's Spells + Cataclysm Family (`7` jars) | `irons_lib-26.4-2.4.0.jar`, `lionfishapi-26.4-3.1.jar`, `irons_spellbooks-26.4-3.16.4.jar`, `incantation-0.10.6+26.4-neoforge.jar`, `L_Enders_Cataclysm-26.4-3.33.jar`, `cataclysm_spellbooks-26.4-1.1.11.jar`, `aces_spell_utils-26.4-1.2.7.5.jar` | 115,519,026 | Removed obsolete GLMs, fixed `EntityRenderersMixin` (`SMALL_FIREBALL`/`FIREBALL`), `DevourJawModel`, `create:*` recipes, `irons_lib` `gui.json` palette path, Vosk JiJ in `incantation`, `lionfishapi` + `L_Enders_Cataclysm` (`The_Harbinger_Renderer`, `createPartLookup`) + `cataclysm_spellbooks` + `aces_spell_utils`. |
| **T2.11a** | Lodestone + Malum | `lodestone-26.4-1.8.2.jar`, `malum-26.4-1.8.2.jar` | 34,392,252 | Eliminated all 51 legacy GL calls; fixed SPIR-V `location` qualifiers, `common_math.glsl`, vertex shaders, `bloom`/`pb_bloom` post chains, `LodestonePostProcessEffects`/`PostProcessHandler`/`PostProcessor` lazy `mc()`, `malum` worldgen & `create:*` recipes. |
| **T2.11b** | Goety | `goety-3.2.3.jar` | 98,593,012 | Deferred `ModFluids.interactionInit`, `trim_material` `palette_id` + `trim_base` atlas, 9 custom recipe serializers, `WindShrinePlans`/`CryptPlans` bounds guards, `VillagerArmorModel`/`IceStormRenderer`/`SpriteMobRenderer`/`GoetyHierarchicalModel`, `malum/reaping_data` + GLMs (`12,150` JSONs, `SJR=0`). |
| **T2.12** | Firearms (`4` jars) | `tacz-neoforge-26.4-1.2.0-hotfix2.jar`, `pointblank-neoforge-26.4-2.2.0.jar`, `jegn-1.8.5+neoforge26.4.jar`, `ntgl-26.4-3.1.8.jar` | 110,869,199 | `tacz` `TACZ_CATEGORY` + lazy `getPressBindings()`, LuaJ/commons-math3 JiJ; `pointblank` 142 item defs + `PointBlankRenderPipelines` SPIR-V `layout(location)` shaders; `jeg` 17 vehicle + 163 recipes; `ntgl` lazy `getWeaponData()`, `GeoRenderUtils`, `RenderLevelStageEvent.AfterLevel`. |
| **T2.13a** | PneumaticCraft: Repressurized | `pneumaticcraft-repressurized-8.2.25+mc26.4.jar` | 12,006,999 | Ported drones/pressure/transfer/AE2+Mekanism+JEI compat, `ModRenderTypes` (`core/rendertype_text` -> `core/text`), recipes, and client screens. |
| **T2.13b** | Compact Machines | `compactmachines-neoforge-7.0.89.jar` | 645,230 | Ported `26.x/port` to `26.4.0.32-beta` (`jnanoid` JiJ, room/tunnel capabilities). |
| **T2.14a** | Productive Bees | `productivebees-26.4-13.13.0.jar` | 5,129,652 | Fixed duplicate `OreFeature` codec, `tconstruct/honey_to_block` recipe, lazy `BottlerBlockEntityRenderer`, GLMs, and bee entity AI/render. |
| **T2.14b** | FTB XMod Compat | `ftb-xmod-compat-neoforge-26.4.0.jar` | 86,754 | Built against `.m2` `ftb-library`/`ftb-quests` + `kubejs`/`jei`; verified 15 FTB Quest Age unlocks. |
| **T2.15a** | Zeta + Quark | `Zeta-26.4-1.1-41.jar`, `Quark-26.4-4.1-490.jar` | 14,740,679 | `QuarkNetwork` + packet isolation, `PickarangType` lazy tags, 9 `.setId` blocks (`quark:potted_large_fern`), `BackpackItem`, `AdvancementModifierRegistry`, 189 LTs, 18 GLMs, 137 mixins. |
| **T2.15b** | Blueprint + Abnormals (`7` jars) | `blueprint-26.4-8.2.6.jar`, `atmospheric-26.4-7.1.1.jar`, `autumnity-26.4-6.1.1.jar`, `buzzier_bees-26.4-7.0.1.jar`, `environmental-26.4-5.1.0.jar`, `neapolitan-26.4-6.1.0.jar`, `upgrade_aquatic-26.4-7.0.4.jar` | 30,069,575 | Ported `blueprint` + all 6 Abnormals content/biome mods (`c:fruits/*` tags, `DataMapLoader`, loot/advancements, `trim_base` + `neapolitan:ice_cream_palette` / `clayworks` atlases). |
| **T2.16** | `[Let's Do]` Family (`8` jars) | `letsdo-foundation-1.1.0`, `beachparty-2.1.7`, `bloomingnature-1.1.15`, `farm_and_charm-1.1.31`, `herbalbrews-1.1.4`, `meadow-1.4.12`, `vinery-1.5.6`, `wildernature-1.1.8` | 23,416,404 | Complete 8/8 suite port, `preInitClient()` 11 particles & `23/23` `AnimationDefinition.bake` models in `wildernature`, `SplashManagerMixin` `List<Component>` in `farm_and_charm`, `HumanoidModel` fixes, recipes/crops/renderers. |
| **T2.17** | Delight Addons (`23` jars incl. libs) | `aquaculturedelight-1.2.0`, `barbequesdelight-1.3.0`, `chefsdelight-1.0.6`, `corn_delight-1.1.8`, `cratedelight-26.09.15`, `cuisinedelight-1.2.11`, `culturaldelights-0.19.8`, `delightful-3.8.1`, `delightlib-26.05.01`, `dungeonsdelight-1.5.2`, `endersdelight-1.3.0`, `ends_delight-2.6.1`, `expandeddelight-0.1.4`, `fruitsdelight-1.2.14+2`, `minersdelight-1.4.5`, `moredelight-26.05.20a`, `mysterious_mountain_lib-1.3.16`, `mynethersdelight-1.10.4.1`, `oceansdelight-1.0.4`, `rusticdelight-1.7.1`, `storagedelight-26.10.05`, `ubesdelight-0.4.13`, `veggiesdelight-1.9.3` | 19,759,660 | Fixed GLMs across all delight jars (`SJR=0`), `dungeonsdelight` (`WormrootTendrilsBlock`, `RottenHeartManager`, `MonsterPotRecipe`, `@Unique` `SplashManagerMixin`, `trim_base` atlas), `delightful` (`c:fruits/*`, EnderIO `clay.json`/`clay_alt1.json`), `create:*` integration recipes (`fruitsdelight`, `ubesdelight`, `minersdelight`, `delightful`). |
| **T2.18** | Create Addons (`16` jars) | `bellsandwhistles-0.4.7`, `copycats-3.0.11`, `Create Encased-1.10.1-fix1`, `create-dragons-plus-1.11.9`, `create-enchantment-industry-2.5.4b`, `create-new-age-1.2.1`, `create_bb-1.0.8`, `create_connected-1.3.4`, `create_power_loader-2.0.5`, `createaddition-1.7.3`, `createdeco-2.1.4`, `createdieselgenerators-1.3.16`, `createoreexcavation-1.6.8`, `garnished-2.1.9.2`, `railways-0.3.0-beta.2`, `sliceanddice-4.3.4` | 47,611,715 | 389/389 mixins, 111 `<clinit>`s, rebuilt `atmosphere` JiJ, `CopycatFence`/`BlockStateBaseCacheMixin`, `CPLRecipes` deferred bound event, `TrainHUDMixin` without `DeltaTracker`, `ConductorEntityModel`, `RegisterTurtleModelEvent` fix, `CEIAdvancements` lazy icon + BOM-free `blocks.json` atlas, `tconstruct` compat recipes, `0/0/0/0/0 GL11=0`. |
| **T2.19** | Mantle + Tinkers' Construct | `Mantle-26.4-1.11-port.5.jar`, `TinkersConstruct-26.4-3.12.1-port.11.jar` | 25,786,533 | `:mantle-port` `IngredientLoadable` deferred init + `ModelHelper.modifyBakingResult` allowlist/guard + `TinkersConstruct` (`89` materials, `298` modifiers, `45` tool defs, `23` station layouts, `7/7` creative tabs `0` dups, `ItemOutput` `"id"` fallback, `trim_base` atlases). |

### 2.3 W30 Rebuilt Jars (GL Cleanups, Vulkan Shaders & Cross-Mod / Client Fixes)

Key W30 jars rebuilt into `_build/port-26-jars/` during W31 stabilization (`42` total `W30_REBUILT`):
- **GL / Vulkan-Safety & Shader Rebuilds:** `Xaero-Suite-26.4.jar` (`3,108,942` B — `xaerolib` JiJ rebuilt at source level `425/425` + `GuiMap.extractRenderState` ASM op count reduced), `ResourcefulLib-7.0.0.jar` (`443,068` B), `forgeendertech-26.4.0.0-neoforge-build.0094.jar` (`614,845` B), `Immersive-Suite-26.4.jar` (`4,664,936` B — removed dead `client.MidnightControlsHintsMixin`), `Immersive-Vehicles-26.4-24.0.0.jar` (`6,119,208` B), `occultism-26.4-neoforge-1.272.1.jar` (`10,538,690` B — `core/rendertype_text` -> `core/text` + JiJ `magicparticleslib` SPIR-V `location` fix), `Re-Avaritia-neoforge-26.4-1.4.4-release.jar` (`3,884,669` B — `cosmic` shader/atlas alignment).
- **Worldgen, Recipe, Config & `Dist.CLIENT` Rebuilds:** `Cucumber-Suite-26.4.jar` (`ModConfigs.getOrDefault`, cleared `ironjetpacks:entities` SJR), `Mystical-Suite-26.4.jar` (`overworld_draconium_ore`), `McJty-Suite-26.4.jar` (`Dist.CLIENT` menu screen isolation across 5 modules + `GuiTabletScreen`), `AE2-Suite-26.4.jar` (`AE2wtlibClient` `@Mod(dist=Dist.CLIENT)`), `Titanium-Suite-26.4.jar` (`Implementation-Version: 4.0.19` + `@EventBusSubscriber`), `FluxNetworks-26.4-8.1.0-SNAPSHOT.jar`, `Sophisticated-Suite-26.4.jar` (`5,435,123` B), `Darkhax-Suite-26.4.jar`, `Iceberg-Suite-26.4.jar`, `The_Undergarden-26.4-0.9.9.jar`, `formations-1.0.4-neoforge-mc26.4.jar` (`StructurePlacement` null guard), `friendsandfoes-neoforge-5.0.7+mc26.4.jar`, `lithostitched-2.0.8+beta1-neoforge-26.4.jar`, `repurposed_structures-7.8.5+26.4-neoforge.jar`, `gravestone-neoforge-1.0.42+26.4.jar`, `SubtleEffects-neoforge-26.4-1.15.3.jar`, `kubejs-neoforge-26.4-8.0.6.jar`, `naturalist-neoforge-26.4-2.0.7.jar`, `refinedstorage-neoforge-3.2.1-26.4.jar`, `artifacts-neoforge-15.1.3.jar` (`HudAccessor`), `justenoughbreeding-neoforge-26.4-3.4.1.jar`, `armoroftheages-neoforge-26.4-1.8.0.jar`, `ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar`, `toms_storage-26.4-2.13.0.jar`, `Jade-mc26.4-NeoForge-26.4.1.jar`, `Aquaculture-26.4-2.10.2.jar`, `CerbonsAPI`, `GlitchCore`, `StorageDrawers`, `bronze` (`301,639` B), `better-advanced-tooltips-2604.1.1-local.1797492811.jar`.

### 2.4 `BLOCKED_DEPS` & Compatibility Findings

1. **`ironsable` / `sable` (`ARR`, `All Rights Reserved`):** `C:\oalgocraft\_build\port-src-lan\orig\ironsable\ironsable-1.3.0.jar` (`274,437` B) declares `license = "All Rights Reserved"`, targets MC `[1.21.1,1.21.2)`, and hard-depends on `sable` (`[2.0.3,2.0.7)`) + internal `sable` physics/clip bytecode (`BlockGetterMixin`, `EntityStickExtension`) and `veil` shader/GL pipelines incompatible with Native Vulkan and ARR-restricted. Kept **excluded (`BLOCKED_DEPS`)** alongside `sable` and the `sable` compat family.
2. **Mantle Canonical Deduplication (`Mantle-26.4-1.11-port.5.jar` vs `1.12.0-port26`):** `TinkersConstruct-26.4-3.12.1-port.11.jar` declares `versionRange="[1.11-port.5,)"` on `mantle` and requires `:mantle-port` (`Mantle-26.4-1.11-port.5.jar`, `1,795,318` B, `0` missing member refs); `Mantle-26.4-1.12.0-port26` lacks 158 classes / 178 member references needed by `TConstruct`. Only `Mantle-26.4-1.11-port.5.jar` is present across `port-26-jars/`, `server-w22-jdk26\mods\`, `client-w31-jdk26\mods\`, `client-w31-jdk26\game\mods\`, and Google Drive (`0` duplicate `modId="mantle"`).

---

## 3. Server & Client Stabilization Progression

### 3.1 Dedicated Server Stabilization (`Batch 1 inc39` -> `Batch 23` `296 / 296` -> `w31_final3`)

| Batch / Milestone | Staged | Active GREEN | Quarantined | `wall_to_done` / `mc_done` | Key Milestone |
|---|---:|---:|---:|---|---|
| **Batch 1 (`inc39`)** | 287 | **191** | 96 | `90.310s` / `7.695s` | Baseline R3 incremental boot (`codxlib`, `trimmed`, `nourished`, `marieslib` green). |
| **Batch 2 (`b2_35`)** | 290 | **199** | 91 | `80.138s` / `5.168s` | `Platform`, `mekanism_lasers`, `W30-GL` (`ResourcefulLib`, `Xaero-Suite`, `forgeendertech`) green. |
| **Batch 3 (`b3_27`)** | 291 | **219** | 72 | `88.222s` / `5.481s` | `FarmersDelight`, `Ecologics`, `bronze`, `MekaWeapons` green (`+20` net). |
| **Batch 4 (`b4_24`)** | 292 | **229** | 63 | `86.815s` / `4.727s` | `+10` net green + `armoroftheages` rebuilt. |
| **Batch 5 (`b5_19`)** | 293 | **240** | 53 | `97.282s` / `6.017s` | `alexsmobs` tick-1 passed; `7/8` `[Let's Do]` green (`+11`). |
| **Batch 6 (`b6_23`)** | 293 | **241** | 52 | `PASS` (`rc=0`) | `Mystical-Suite` rebuilt (`overworld_draconium_ore`), `81` P26 + `160` W30 green. |
| **Batch 7 (`b7_16`)** | 293 | **247** | 46 | `PASS` (`rc=0`) | `+6` P26 green (`87` P26 + `160` W30). |
| **Batch 8 (`b8_14`)** | 294 | **250** | 44 | `PASS` (`rc=0`) | Triaged into Tier-1 Core (`11`) vs Tier-2 Leaf/Addon (`33`). |
| **Batch 9–10 (`b10_tier1_10`)** | 294 | **252** | 42 | `PASS` (`rc=0`) | Tier-1 Core Gate (`9` Tier-1 blockers isolated, `33` Tier-2 held). |
| **Batch 11 (`b11_tier2_1`)** | 294 | **259** | 35 | `110.726s` / `6.369s` *(Tier-1)* | `supplementaries`, `amendments`, `alexscaves`, `aces_spell_utils`, `cataclysm_spellbooks`, `suppsquared` green. |
| **Batch 12 (`b12_tier2_3`)** | 294 | **265** | 29 | `PASS` (`SJR=0`) | `6/6` Abnormals (`atmospheric`, `autumnity`, `buzzier_bees`, `environmental`, `neapolitan`, `upgrade_aquatic`) + `fruitsdelight` green. |
| **Batch 13 (`b13_tier2_4`)** | 294 | **269** | 25 | `PASS` (`rc=0`) | `Quark` + `Zeta`, `aether`, `delightful` co-resident with all 6 Abnormals (`8/11` Tier-1 green). |
| **Batch 14 (`b14_tier2_2`)** | 294 | **271** | 23 | `PASS` (`SJR=0`) | `100%` Aether suite (`aether`, `deep_aether`, `AetherVillages`, `explore_ruins_aether`) green. |
| **Batch 15 (`b15_tier2_2`)** | 294 | **275** | 19 | `PASS` (`SJR=0`) | `100%` Ars Nouveau suite (`4/4`: `ars_nouveau`, `ars_additions`, `ars_ocultas`, `arseng`) green (`9/11` Tier-1). |
| **Batch 16 (`b16_tier1_2`)** | 294 | **276** | 18 | `PASS` (`rc=0`) | `goety` green (`10/11` Tier-1); all 318 `create:*` integration recipes passed `RegistryDataLoader`. |
| **Batch 17 (`b17_tier2_11`)** | 296 | **279** | 17 | `PASS` (`rc=0`) | **`11/11` Tier-1 Libs & Core 100% GREEN** (incl. `create`); `Mantle` + `TConstruct` staged. |
| **Batch 18 (`b18_full_11`)** | 294 | **281** | 13 | `PASS` (`rc=0`) | `4/16` Create addons green (excluding `Mantle`/`TConstruct`). |
| **Batch 19 (`b19_full_5`)** | 294 | **286** | 8 | `PASS` (`rc=0`) | `dungeonsdelight` (`23/23` Delights green!) + `8/16` Create addons green. |
| **Batch 20 (`b20_full_9`)** | 296 | **287** | 9 | `143.915s` / `7.457s` *(Tier-1)* | `Mantle-26.4-1.11-port.5.jar` green (`12/12` Tier-1 + `Xaero-Suite` `GL11=0` outer+JiJ). |
| **Batch 21 (`b21_full_3`)** | 295 | **292** | 3 | `PASS` (`rc=0`) | `13/16` Create addons green (`garnished`, `sliceanddice`, `Create Encased`, `createdieselgenerators`, `createaddition`). |
| **Batch 22 (`b22_full_4`)** | 296 | **293** | 3 | `PASS` (`SJR=0`) | **`TinkersConstruct`** + `railways` green together (`productivebees` + `createaddition` `tconstruct` compat pass). |
| **Batch 23 (`b23_full_1`)** | **296** | **296** | **0** | `149.191s` / `7.798s` | **`296 / 296 = 100.0%` LIVE GREEN** (`copycats`, `create_connected`, `create-dragons-plus`, `create-enchantment-industry` green; `SJR=0`). |
| **Final Promotion (`w31_final3`)** | **296** | **296** | **0** | **`148.274s` / `1.099s`** *(Warm AOT)* | Post-Vulkan `ModelManager`/`EntityRenderDispatcher`/`SplashManager`/`DocumentationRegistry`/`PostProcessHandler`/`OpenCreateMenuButton` fixes + `McJty`/`AE2` `Dist.CLIENT` + `delightful` `clay*.json` all verified across Cold, AOT Train, and Warm AOT (`SJR=0`, `SHUT=0`, `FATAL=0`). |

### 3.2 Native Vulkan Client Stabilization (`191` -> `245` -> `275` -> `296 / 296` True `TitleScreen`)

| Stage | Active / 296 | Outcome | Blockers Resolved Before Next Stage |
|---|---:|---|---|
| **Pre-Triage (`w31_client_vulkan_295`)** | — | Mixin fail | Fixed `Immersive-Suite` missing `MidnightControlsHintsMixin` and `flywheel` `MinecraftMixin` `(GameLoadCookie, Throwable)`. |
| **Client Triage Batch 1** | **191 / 296** | Title Screen | Static client mixin audit + live triage identified `51` root/emitter client blockers (`105` total excluded). |
| **Client Batch 2** | **245 / 296** (+54) | Title Screen | Fixed `player-animation-lib`, `SubtleEffects`, `Patchouli`, `pointblank`, `alexscaves`, `[Let's Do]`, `TinkersConstruct`, `ars_nouveau`, etc. -> `13` root blockers left. |
| **Client Batch 3** | **275 / 296** (+30) | Title Screen | Fixed `ritchiesprojectilelib`, `Xaero-Suite` (`GuiMap` ASM ops), `irons_spellbooks`, `FarmersDelight`, `amendments`, `wildernature`, `artifacts`, `FluxNetworks` -> `8` root issues left. |
| **Client Batch 4 (`w31_client_vulkan_triage_292`)** | **296 / 296** (+21) | `ShaderManager` / Atlas fail *(Gate 1 caught)* | Fixed `moonlight` dynamic `light.glsl` `#version`, `malum`/`lodestone`/`alexscaves`/`supplementaries`/`magicparticleslib`/`occultism`/`pneumaticcraft` shaders, `12`-jar `trim_palette` -> `minecraft:trim_base` atlases, `CEI` BOM `blocks.json`, client `1.21.1` `kubejs`. |
| **Client Batch 5 (`ModelManager` & Reload Hardening)** | **296 / 296** | Reload/Entity/TitleScreen fixes *(Gate 2 Cha2 caught)* | Hardened `t33_triage_292.py` to remove false-positive `TitleScreenDevScreenButtonHandler` match and require `RealmsAvailability` + post-reload stability; resolved `athena`/`trimmed` `ModelManager` deadlock, `Quark` `potted_large_fern`, `createoreexcavation` `TurtleModel`, `Mantle` `ModelHelper`, `goety`/`Draconic`/`mowziesmobs`/`Cataclysm`/`productivebees`/`ntgl`/`aether`/`railways`/`letsdo-*`/`irons_spellbooks` entity & `AnimationDefinition.bake` models, `dungeonsdelight`/`farm_and_charm` `SplashManagerMixin`, `ars_nouveau` `DocumentationRegistry`, `lodestone` `PostProcessHandler`, `Draconic` `ShieldHudElement`, and `create` `OpenCreateMenuButton`. |
| **Client Final (`w31_client_vulkan_final_296`)** | **296 / 296** | **`TITLE_SCREEN_REACHED` (`117.7s`)** | Full un-probed `296/296` Vulkan boot completing `ModelManager`, `EntityRenderDispatcher`, `BlockEntityRenderDispatcher`, `ShaderManager`, `SplashManager`, `RealmsAvailability`, and `15.2s` post-reload `TitleScreen` idle stability (`0` crashes, `0` reload/shader/rollback errors). |

---

## 4. JDK 26 JFR / GC Profiling, Bake-Off & Before vs After (`T3.2`)

### 4.1 JFR Bottleneck Diagnosis & JDK 26 AOT+JFR Finding
- **Cold CPU Profile (`w31_drake_w31_before_cold.jfr`, `21,873` samples over `181s`):**
  - **`73.5%`** of all CPU samples (`16,080 / 21,873`) occur in `net/minecraft/server/packs/FilePackResources.listResources` -> `java/util/zip/ZipFile.getZipEntry` (`11,860` self / `54.2%`, `11,873` inclusive / `54.3%`) scanning all 296 zip jars during `MultiPackResourceManager.listResourceStacks` (`49.8%`) and `TagLoader.load` (`27.6%`).
  - **Timeline Breakdown (`w31_before_nojfr_aot_run`):** Game content classloader `353 ms`; KubeJS startup + mod construction/setup `~36s`; `TagLoader` + `RegistryDataLoader` + `DataMapLoader` + `AdvancementTree` **`108s` (`71%` of wall time)**; World load + `Done` **`1.118s`**.
  - **Baseline GC (`w30`, `-Xms1G -Xmx5G`):** `466` STW pauses (`3,426.34 ms` total, `p99=60.31 ms`, `max=89.09 ms`, `9` `Evacuation Failure` pauses).
- **JDK 26 AOT + JFR Interaction Discovery:** Passing `-XX:StartFlightRecording` together with `-XX:AOTCacheOutput=` triggers a HotSpot `G1PauseRemark` safepoint crash (`EXCEPTION_ACCESS_VIOLATION` in `jvm.dll+0x4fdbac` after `JFR will be disabled during CDS dumping`, `w31_drake_w31_before_aot_train`: `rc=1`, `51.837s`). `C:\oalgocraft-boot\run_w31_bench.py` skips `-XX:StartFlightRecording` during `aot_train` while keeping JFR support on `cold` and `aot_run`.

### 4.2 Sequential Cold JVM Bake-Off (`296` Jars, `--gc-log`, `w31_mega_world`)

| Candidate Profile | Heap (`Xms`–`Xmx`) | `wall_to_done_s` | `mc_done_s` | Peak RSS (MB) | GC Pauses | GC Total (ms) | Median (ms) | p99 (ms) | Max (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| `w30` (`w31_before_cold`, JFR=`profile`) | `1G–5G` | `169.156s` | `8.976s` | `6,281.6` | 466 | `3,426.34` | `3.18` | `60.31` | `89.09` |
| **`g1_tuned`** (`opt_g1_tuned`, no JFR) | **`1G–5G`** | **`153.749s`** | `8.114s` | **`5,598.6`** | 827 | `2,982.38` | `1.93` | **`27.34`** | **`43.66`** |
| `g1_fixed` (`opt_g1_fixed`, `AlwaysPreTouch`) | `5G–5G` | `155.381s` | `7.648s` | `6,494.6` | 569 | `3,396.25` | `2.96` | `46.49` | `71.79` |
| `zgc` (`opt_zgc`, Generational ZGC) | `1G–5G` | `167.244s` | `8.555s` | `6,636.8` | 1,859 | **`16.30`** | `0.01` | `0.02` | `0.42` |
| `g1_tuned` (`opt_g1_tuned_6g`) | `2G–6G` | `154.293s` | `7.713s` | `5,907.0` | 773 | `2,513.45` | `1.93` | `29.18` | `46.46` |

- **Selected Profile (`g1_tuned`, `-Xms1G -Xmx5G`):** `-XX:+UseG1GC -XX:+ParallelRefProcEnabled -XX:MaxGCPauseMillis=100 -XX:+UnlockExperimentalVMOptions -XX:+DisableExplicitGC -XX:G1NewSizePercent=30 -XX:G1MaxNewSizePercent=40 -XX:G1HeapRegionSize=8M -XX:G1ReservePercent=15 -XX:G1HeapWastePercent=5 -XX:G1MixedGCCountTarget=4 -XX:InitiatingHeapOccupancyPercent=15 -XX:G1MixedGCLiveThresholdPercent=90 -XX:G1RSetUpdatingPauseTimePercent=5 -XX:SurvivorRatio=32 -XX:+PerfDisableSharedMem -XX:MaxTenuringThreshold=1 -XX:+UseStringDeduplication -XX:SoftRefLRUPolicyMSPerMB=10 -XX:+UseCompactObjectHeaders`.

### 4.3 Final 3-Phase Before (`w30`) vs After (`g1_tuned`, `w31_final3`) Comparison

*(Executed via `python C:\oalgocraft-boot\run_w31_bench.py bench w31_final3 --jvm-profile g1_tuned --gc-log`; all phases `296/296` active, `rc=0`, `registry_error_count=0`, `SJR=0`, `SHUT=0`, `FATAL=0`, `commands_ok=true` `4/4`, `POSTCHECK_JAVA_PIDS=0`.)*

| Metric | Before Cold (`w31_before`, `w30` + JFR) | After Cold (`w31_final3`, `g1_tuned`) | Before AOT Train (`w31_before_nojfr`, `w30`) | After AOT Train (`w31_final3`, `g1_tuned`) | Before Warm AOT (`w31_before_nojfr`, `w30`) | After Warm AOT (`w31_final3`, `g1_tuned`) |
|---|---:|---:|---:|---:|---:|---:|
| Jars Active / Total | 296 / 296 | **296 / 296** | 296 / 296 | **296 / 296** | 296 / 296 | **296 / 296** |
| Exit Code / `commands_ok` | `0` / `true` | **`0` / `true`** | `0` / `true` | **`0` / `true`** | `0` / `true` | **`0` / `true`** |
| `registry_error_count` / `SJR` | `0` / n/a | **`0` / `0`** | `0` / n/a | **`0` / `0`** | `0` / n/a | **`0` / `0`** |
| `wall_to_done_s` | `169.156s` | **`182.620s`** | `159.116s` | **`152.123s`** (-4.4%) | `151.811s` | **`148.274s`** (-2.3%) |
| `mc_done_s` (`Done (Xs)!`) | `8.976s` | **`8.760s`** (-2.4%) | `1.997s` | **`1.851s`** (-7.3%) | `1.118s` | **`1.099s`** (-87.5% vs Cold) |
| `total_wall_s` | `182.041s` | **`194.947s`** | `188.709s` | **`180.252s`** (-4.5%) | `158.252s` | **`155.365s`** (-1.8%) |
| `mem_at_done` RSS / Private (MB) | `5,391.2` / `5,500.5` | **`4,974.3` / `5,095.8`** | `6,430.0` / `6,474.7` | **`4,253.8` / `4,339.6`** | `5,101.2` / `5,164.0` | **`4,043.8` / `4,220.1`** |
| Peak RSS / Private (MB) | `6,281.6` / `6,412.2` | **`5,838.7` / `5,952.0`** (-7.1%) | `7,206.1` / `7,242.6` | **`5,065.1` / `5,226.5`** (-29.7%) | `6,282.1` / `6,367.6` | **`4,983.4` / `5,351.4`** (-20.7%) |
| GC Pause Count | 466 | 839 | 502 | 845 | 442 | 824 |
| GC Total Pause (ms) | `3,426.34` | **`2,905.33`** (-15.2%) | `2,725.92` | **`2,010.43`** (-26.2%) | `2,782.35` | **`2,292.86`** (-17.6%) |
| GC Median Pause (ms) | `3.18` | **`1.88`** (-40.9%) | `2.69` | **`1.28`** (-52.4%) | `2.94` | **`1.83`** (-37.8%) |
| GC p99 Pause (ms) | `60.31` | **`28.12`** (-53.4%) | `31.86` | **`24.62`** (-22.7%) | `37.54` | **`24.40`** (-35.0%) |
| GC Max Pause (ms) | `89.09` | **`52.53`** (-41.0%) | `70.47` | **`33.53`** (-52.4%) | `75.63` | **`33.68`** (-55.5%) |
| AOT Cache (`w31_jdk26.aot`) | — | — | `347,799,552 B` | **`347,406,336 B`** | `347,799,552 B` | **`347,406,336 B`** |

### 4.4 Runtime Content & Verification Highlights (`w31_drake_w31_final3_aot_run.out.log`)
- **Content Counts:** `25,949` advancements (`+12,850` vs W30's `13,099`), `508` bulk compression chains with `12` overrides (`+318` vs W30's `190`), `15` FTB quest Age unlocks, `89` Tinkers' materials, `298` dynamic modifiers + `6` modifier redirects, `45` tool definitions, `142` Mystical Agriculture crops + `55` augments, `17` JEG vehicles + `163` JEG recipes, `142` Point Blank item defs, `36` flute songs.
- **Verification Commands (`4/4` OK in all 3 phases):**
  - `oalgocraft age get` -> `Run this command as a player or specify a target.`
  - `list` -> `There are 0 of a max of 20 players online:`
  - `torchmaster torchdump` -> `torchmaster.command.torch_dump.completed`
  - `stop` -> `Stopping the server` / `Stopping server`
- **Log Health:** `SJR=0`, `SHUT=0`, `FATAL=0` across `cold`, `aot_train`, and `aot_run`, `DM=22` pre-existing optional-mod `DataMapLoader` warns/errors (incl. `mekanism:chemical_solid_tag`, `create_dragons_plus:*`, `enderio:xpjuice`, `apothic_enchanting:enchantment_info`), `L2=10` pre-existing `Wrappers/THROWING`.

---

## 5. Native Vulkan Client Evidence (`NVIDIA GeForce GTX 1080 Ti`)

- **Run:** `C:\oalgocraft-boot\client-w31-jdk26\` (`296 / 296` jars, `0` excluded, synced clean W31 `kubejs`), `-Xms1G -Xmx8G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=50`, log `C:\oalgocraft-boot\logs\w31_client_vulkan_final_296.log` (`38,932,625` B, `230,421` lines).
- **Outcome:** `STATUS=TITLE_SCREEN_REACHED`, `elapsed=117.7s` (`15.2s` post-reload idle stability, `realms_avail=True`), `vulkan=True`, `openal=True`, `sound=True`, `blocks_atlas=True`, `items_atlas=True`, `CRASH_REPORTS=0`, `POSTCHECK_JAVA_PIDS=0`.
- **Zero Reload / Shader / Atlas / ModLoading Errors:** `ShaderManager.apply=0`, `Failed to load required shader programs=0`, `clearResourcePacksOnError=0`, `rollbackResourcePacks=0`, `Caught error loading resourcepacks=0`, `ShaderCompileException=0`, `ModLoadingException=0`, `KubeJS Startup/ERROR=0`.
- **Verified Log Markers:**
  - `[14:49:59] [modloading-worker-8/INFO] [flywheel/]: Flywheel built-in GL backend is disabled (Vulkan-safe OFF-backend build).`
  - `[14:50:29] [Render thread/INFO] [minecraft/Minecraft]: Backend library: LWJGL version 3.4.3+4`
  - `[14:50:29] [Render thread/INFO] [minecraft/Minecraft]: Using graphics backend Vulkan, using drivers: 1.4.312 NVIDIA 582.78`
  - `[14:50:29] [Render thread/INFO] [minecraft/Minecraft]: Using graphics device: NVIDIA GeForce GTX 1080 Ti (NVIDIA)`
  - `[14:50:29] [Render thread/INFO] [mojang/Window]: Created window using SDL video driver: windows`
  - `[14:51:04] [Render thread/INFO] [mojang/Library]: OpenAL initialized on device OpenAL Soft on U28H75x (NVIDIA High Definition Audio)`
  - `[14:51:04] [Render thread/INFO] [minecraft/SoundEngine]: Sound engine started`
  - **`22 / 22` `TextureAtlas`es Created** (`[14:51:04]`–`[14:51:20]`, incl. `8192x8192x1 minecraft:textures/atlas/blocks.png-atlas`, `8192x4096x0 minecraft:textures/atlas/items.png-atlas`, `4096x4096x0 minecraft:textures/atlas/particles.png-atlas`, `2048x2048x0 minecraft:textures/atlas/gui.png-atlas`, `2048x2048x0 draconicevolution:textures/atlas/gui.png-atlas`, `1024x512x0 brandonscore:textures/atlas/gui.png-atlas`, `512x256x0 codechickenlib:textures/atlas/gui.png-atlas`, `256x256x0 draconicevolution:textures/atlas/module.png-atlas`, `neapolitan:textures/atlas/chillbox.png-atlas`, `mekanism:textures/atlas/robit.png-atlas`, `environmental:textures/atlas/slabfish.png-atlas`, `twilightforest:textures/atlas/magic_paintings.png-atlas`, `upgrade_aquatic:textures/atlas/glow_squid.png-atlas`).
  - `[14:51:20]`–`[14:51:21]` `Mantle` (`712` Faucet Fluids, `2` Channel fluids) -> `tconstruct` (`Loaded 5 armor models in 247.69049 ms`) -> `RealmsAvailability` reached -> clean idle on `TitleScreen` through `117.7s` (`0` new crashes).

---

## 6. Google Drive Sync (`01-ported-jars`)

All **`296 / 296`** active LIVE GREEN jars (including all `167 / 167` rebuilt & new jars in `C:\oalgocraft\_build\port-26-jars\` verified MD5-identical against `C:\oalgocraft-boot\server-w22-jdk26\mods\` and `0/0/0/0/0 GL11=0`) were synced cleanly in-place to Google Drive folder `01-ported-jars` (`1h5ghpH8X1DI9dXDd9RA8TVPOsx9bmNIs`):
- **Final Delta Sync (`> 11:25Z`):** `23` jars updated in-place (`22` post-`11:25Z` Vulkan/AOT rebuilds in `port-26-jars/` + `rhino-2101.2.8-local.1797283071.jar` mtime refresh); `273` unchanged (`Mantle-26.4-1.11-port.5.jar` canonical at `1,795,318` B; `Ceramics` removed, `valhelsia_core` at `115,487` B).
- **Post-Sync Verification (`gdrive readonly ls --max 0 --json`):**
  - **`DRIVE_TOTAL_FILES=296`**
  - **`DUPLICATES=0`** (`DUPLICATE_FILENAMES=0`, `DUPLICATE_ROOT_MODIDS=0`)
  - **`MISSING=0`** (`LIVE_296_MISSING=0`, `PORT_167_MISSING=0`)
  - **`SIZE_MISMATCH=0`** (`LIVE_296_SIZE_MISMATCH=0`, `PORT_167_SIZE_MISMATCH=0`)
  - **`EXTRA_NON_PACK_ON_DRIVE=0`**

---

## 7. Repository & CI Validation

- **Ownership (`agents/blocks.json`):** `port/INTEGRATION_TEST_W31_JDK26.md` is covered directly by the `port-26` block (`"paths": ["port/", "documentation/PORT_26_4.md", "scripts/port_status.py"]`) — no edits to `agents/` are needed.
- **Checks Verified (`exit 0`):**
  - `GL_SCAN=0/0/0/0/0 GL11=0` across `296 / 296` outer + recursive JiJ jars
  - `DRIVE_TOTAL_FILES=296`, `DUPLICATES=0`, `MISSING=0`, `SIZE_MISMATCH=0`, `EXTRA_NON_PACK_ON_DRIVE=0`
  - `python scripts/ci_checks.py` (`exit 0`)
  - `python scripts/ci_coverage.py` (`exit 0`)
  - `python scripts/agents.py validate` (`exit 0`)
  - `POSTCHECK_JAVA_PIDS=0`
