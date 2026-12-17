# OalgoCraft MC 26.4 — Wave 30 Integration Test Report (JDK 26 + AOT Cache on `drake666`)

> **Date:** 2026-12-15
> **Branch:** `agent/port-26` (base `6bc8a28`)
> **Target:** Minecraft `26.4` · NeoForge `26.4.0.32-beta` · Java `26` (runtime) · JDK `25.0.5.1+2` (build toolchain) · Dedicated Server (`drake666`)
> **Result:** **182 JARS LIVE GREEN** (**+14 jars** over Wave 29's `168`), `0` `RegistryDataLoader` errors, `13,099` advancements, `190` compression chains (`12` overrides), `15` FTB quest Age unlocks, `4/4` verification commands `OK` across **Cold**, **AOT Train**, and **Warm AOT Run**.

---

## 1. Summary of Wave 30 Changes (+14 Newly LIVE GREEN Jars)

Wave 30 integrated the 6 newly built Wave 29 jars from Google Drive (`01-ported-jars`) and diagnosed/fixed/rebuilt the Wave 29 quarantine queue + newly exposed MC `26.4` schema & command issues using portable Temurin JDK `25.0.5.1+2` (`C:\oalgocraft\_build\jdk25`) and standalone Gradle `9.4.1` (`C:\oalgocraft\_build\gradle-9.4.1`).

| # | Mod | Output Jar | Size (B) | GL Scan | Root Cause & Wave 30 Fix |
|---:|---|---|---:|---|---|
| 1 | Applied Mekanistics | `Applied-Mekanistics-1.6.0+26.4.jar` | 92,699 | `0/0/0/0/0` | `AMMenus`: `.build(...)` -> `.buildUnregistered(...)`; updated `build.gradle` `compileOnly` to local suite/mod jars (`AE2-Suite-26.4.jar`, `Mekanism-Suite-26.4.jar`, `Jade`, `jei`). |
| 2 | Catnip | `catnip-neoforge-1.0.99999+mc26.4.jar` | 624,457 | `0/0/0/0/0` | Added `@EventBusSubscriber(Dist.CLIENT)` on `NeoForgeHudElements`; migrated `ConfigCommand` (`StringArgument`, removed `.suggests(...)` lambdas breaking `SuggestionBox`) & `FlySpeedCommand` (`FloatArgument`). |
| 3 | Flux Networks | `FluxNetworks-26.4-8.1.0-SNAPSHOT.jar` | 482,407 | `0/0/0/0/0` | Migrated 15 recipe JSONs from `{"item":...}`/`{"tag":...}` ingredient objects to MC `26.4` string / `#tag` format. |
| 4 | Flywheel | `flywheel-neoforge-1.0.7-mc26.4.jar` | 421,488 | `0/0/0/0/0` | Downloaded from W29 Drive (`1dgDo4x9L0IlrOjlKgqK5N5dO4cZDKwcG`); passed cold/AOT cleanly unmodified. |
| 5 | Just Enough Resources | `JustEnoughResources-NeoForge-26.4-1.10.1.local.jar` | 298,817 | `0/0/0/0/0` | Migrated `ProfileCommand` arguments to `BooleanArgument` / `IntegerArgument` and `.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_ADMINS))`. |
| 6 | Mekanistic Routers | `mekanisticrouters-1.2.0.jar` | 244,395 | `0/0/0/0/0` | Updated NERV paths in `build.gradle`; migrated 5 recipe JSONs + 5 `recipe_unlocked` advancements (`"recipe"` -> `"recipes"`). |
| 7 | ModelFix | `modelfix-neoforge-26.4-26.4-1.12.jar` | 42,575 | `0/0/0/0/0` | Guarded client-only `ModelFix.init(false)` in `ModelFixForge` behind `FMLEnvironment.getDist() == Dist.CLIENT`. |
| 8 | More Mekanism Processing | `MoreMekanismProcessing-26.4-6.8.jar` | 707,618 | `0/0/0/0/0` | Updated NERV paths in `build.gradle`; migrated 700 recipe JSONs across 11 recipe types (`ItemStackIngredient`/`ChemicalStackIngredient`/`FluidStackIngredient` -> `"ingredient"`, vanilla crafting, `TagOutput`). |
| 9 | Oritech | `oritech-2.0.0-exp18.jar` | 11,672,297 | `0/0/0/0/0` | Moved `worldgen/configured_feature` -> `feature`, flattened `ore_nickel`/`ore_platinum` (`minecraft:ore`) + `uranium_patch` (`random_offset` -> `offset`), migrated 339 advancements (`"recipes"`, non-root `"background"` removal, `entity_properties` predicates), dropped dead EnderIO compat `sculk_xp.json`, added empty `oritech:ignored` item tag, and guarded `SmallFluidTankBlockItem` / `SmallEnergyStorageBlockItem` capacity getters against early `ModConfigSpec` reads. |
| 10 | Ponder | `ponder-neoforge-1.0.99999+mc26.4.jar` | 330,530 | `0/0/0/0/0` | Rebuilt from `ponder` multi-project workspace (`0/0/0/0/0` GL); verified cleanly on dedicated server alongside Catnip. |
| 11 | Registrate | `Registrate-MC26.4-1.6.0+nknown.jar` | 183,423 | `0/0/0/0/0` | Downloaded from W29 Drive (`1P8IbSIfphsKE4HMaCdvIj654hdrrS3Ce`); passed cold/AOT cleanly unmodified. |
| 12 | Super Factory Manager | `Super Factory Manager (SFM)-MC26.4-4.34.0.jar` | 2,798,847 | `0/0/0/0/0` | Wired `NewRegistryEvent`/`RegistryBuilder` in `SFMDeferredRegister`, dropped uncompiled `sfm:labeler` CC turtle upgrade + dead `sfm:blocks/buffer` loot table, migrated 23 `recipe_unlocked` advancements & `SFMCommand` arguments (`StringArgument`, `BooleanArgument`), and switched build target to `:jarJar` to bundle `antlr4-runtime`. |
| 13 | Tectonic | `tectonic-3.0.1-neoforge-26.4.jar` | 275,126 | `0/0/0/0/0` | Migrated 91 `density_function`, 38 `noise`, 6 `noise_settings/overworld.json` (`spawn_target`, `aquifers`, `material_rule`, `chunk_surface_level`, `result_state`), `remove_islands.json`; merged `overlay.mod/data` into `data/`; converted `river_lanterns` `random_patch` (`minecraft:chain` -> `minecraft:iron_chain`); fixed `SerializableChunkDataMixin` parameter `#2` (`RegistryAccess` -> `PalettedContainerFactory`). |
| 14 | The Undergarden | `The_Undergarden-26.4-0.9.9.jar` | 45,582,839 | `0/0/0/0/0` | Fixed `neoforge.mods.toml` MC range `[26.4,)`, `MobCategory` enum extension ctor, `VirulentMixFluid` duplicate `LEVEL`, `BattleaxeItem` `.delayedComponent(DataComponents.TOOL, ...)`, `InfectionCommand` (`FloatArgument`), plus full MC `26.4` datapack migration (6 `trim_material` `palette_id`, `carver/undergarden_cave.json`, 63 `feature`, 67 `placed_feature`, 5 `processor_list`, 4 `structure` `SpawnerData` `count`, 311 + 95 advancements). |

---

## 2. Isolation History & Stabilization Log

| Stage | Jar Count | Outcome | Root Cause & Action Taken |
|---|---:|---|---|
| Baseline W29 Drive check | 174 -> 170 | `PASS` (`rc=0`, `68.64s` Done) | Isolated `The_Undergarden` (`neoforge.mods.toml`), `Catnip` (`NeoForgeHudElements`), `Oritech` (`worldgen`); `flywheel` + `Registrate` green at `170`. |
| Initial W30 full build | 183 | `rc=1` (`9.936s`) | `FarmersDelight`: `ModBlocks` `PushReaction.DESTROY` -> `POPPED` (`ModItems` lazy `Supplier`), then `Undergarden` `BattleaxeItem` early tag lookup (`delayedComponent`). |
| Worldgen pass | 183 | `rc=1` (`52.6–56.0s`) | Migrated `carver`, flattened `feature` configs, `BlockState` (`id`/`properties`), `BlockStateProvider` (`simple`/`weighted`/`randomized_int`/`rule_based`, inline `{"id":...}`), `minecraft:iron_chain`, `trim_material`, `structure` `SpawnerData`, Tectonic `overlay.mod` + `spawn_target`. |
| Advancements & Recipes pass | 183 -> 182 | `rc=1` (`51.7–54.2s`) | Quarantined `FarmersDelight-26.4-1.3.0.jar` to `quarantine_w30` (also cleared all 36 `Ecologics` FD-compat errors without touching W29 `Ecologics`); migrated `sfm`, `oritech`, `undergarden` advancements/loot/recipes + `oritech:ignored` tag. |
| Server init & world load pass | 182 | `rc=1` (`49.0–70.4s`) / `TIMEOUT` (`240s`) | Migrated `Catnip`, `JER`, `Undergarden`, `SFM` server command arguments/predicates; guarded `Oritech` `SmallFluidTankBlockItem`/`SmallEnergyStorageBlockItem` config reads; rebuilt SFM via `:jarJar`; fixed Tectonic `SerializableChunkDataMixin` (`PalettedContainerFactory`). |
| **Final Cold Boot (`w30_drake_182_cold`)** | **182** | **`PASS` (`rc=0`)** | `wall_to_done_s=73.265`, `mc_done_s=6.605`, `4/4` commands `OK`, `0` `RegistryDataLoader` errors. |

---

## 3. JDK 26 Cold / AOT Train / Warm AOT Run Benchmark (`drake666`)

All runs executed via `C:\oalgocraft-boot\run_w30_bench.py` (`-Xmx5G`, world `w30_mega_world`, `POSTCHECK_JAVA_PIDS=0`):

| Metric | W29 Baseline (`168` jars) | W30 Cold (`182` jars) | W30 AOT Train (`182` jars) | W30 Warm AOT Run (`182` jars) | Delta (W30 Warm vs W29 Warm) |
|---|---:|---:|---:|---:|---:|
| Status | `PASS` (`rc=0`) | **`PASS` (`rc=0`)** | **`PASS` (`rc=0`)** | **`PASS` (`rc=0`)** | **+14 jars LIVE GREEN** |
| `wall_to_done_s` | `61.328s` (Warm) / `66.297s` (Cold) | `73.265s` | `74.484s` | **`65.858s`** | `+4.530s` (+14 mods incl. worldgen) |
| `mc_done_s` | `0.836s` (Warm) / `4.912s` (Cold) | `6.605s` | `1.293s` | **`0.743s`** | **`-0.093s` faster** |
| `total_wall_s` | — | `76.653s` | `94.673s` | **`68.578s`** | Clean shutdown |
| `AOT Cache Size` (`w30_jdk26.aot`) | `239.6 MB` | `none` | `256,245,760 B` (`244.4 MiB`) | `256,245,760 B` | `+16.6 MB` |
| Memory @ Done (RSS / Peak / Private) | — | `3472.3` / `4128.2` / `3546.7 MB` | `4564.7` / `5255.9` / `4609.2 MB` | **`3304.8` / `4165.2` / `3380.6 MB`** | Fits comfortably inside `-Xmx5G` |
| Commands Verified | `4/4 OK` | **`4/4 OK`** | **`4/4 OK`** | **`4/4 OK`** | `age get`, `list`, `torchdump`, `stop` |

### Runtime Verification Highlights (`w30_drake_182_aot_run.out.log`)
- **Active Mods:** `182` jars staged (`198` root modIds loaded + `55` JarInJar dependencies; `0` errors in `RegistryDataLoader`).
- **Content Counts:** `13,099` advancements (`+870` vs W29's `12,229`), `190` bulk compression chains (`+55` vs W29's `135`, with `12` overrides), `15` FTB Quest Age unlocks.
- **Verification Commands (`4/4` OK):**
  - `oalgocraft age get` -> `Run this command as a player or specify a target.`
  - `list` -> `There are 0 of a max of 20 players online:`
  - `torchmaster torchdump` -> `torchmaster.command.torch_dump.completed`
  - `stop` -> `Stopping the server` / `Stopping server`

---

## 4. Google Drive Sync (`01-ported-jars`)

All **12 rebuilt LIVE GREEN jars** were synced **in-place** (`gdrive mutate update`, plus in-place `gdrive mutate rename` for `Super Factory Manager (SFM)-MC26.4-4.34.0-slim.jar` -> `Super Factory Manager (SFM)-MC26.4-4.34.0.jar`) into `01-ported-jars` (`1h5ghpH8X1DI9dXDd9RA8TVPOsx9bmNIs`, account `ludovicoenator@gmail.com`).
Re-listing verified **`DRIVE_TOTAL_FILES: 169`**, **`DUPLICATES: 0`**. (`FarmersDelight-26.4-1.3.0.jar` was deliberately kept quarantined locally and NOT uploaded to Drive.)

---

## 5. Quarantine & Wave 31 Roadmap

### `C:\oalgocraft-boot\quarantine_w30\`
- **`FarmersDelight-26.4-1.3.0.jar`** (partial W30 progress preserved in `C:\oalgocraft\_build\port-src\farmers-delight` and `port-26-jars`):
  - **Already solved in W30:** `neoforge.mods.toml` template relocation, 3 mixins (`KeepRichSoilGiantTreeMixin`, `V3818_3Mixin`, `VillagersTargetRichSoilMixin`), `ModItems` lazy `Supplier<? extends Block>`, `ModBlocks` `.setId(...)` + `PushReaction.POPPED`, `StandingCanvasSignBlock`/`CeilingHangingCanvasSignBlock` overloads, and 10 `worldgen/feature` + `placed_feature` migrations (`0` FD worldgen errors at `183`-jar boot).
  - **Remaining for Wave 31:**
    1. Migrate `302` recipe JSONs (including `CuttingBoardRecipe` early `Item` component resolution: `Item X does not have components yet` during Codec load).
    2. Migrate `206` advancements (`"recipe"` -> `"recipes"`, `ContextAwarePredicate`, `block_state_property`, `entity_properties`) + fix early `ModConfigSpec` reads in `farmersdelight:recipes/building_blocks/*`.
    3. Migrate/update `Ecologics-NeoFab-26.4-2.8.1.jar`'s conditional `farmersdelight` compat datapack (`azalea_cabinet`, `maple_pie_from_slices`, `salvaging/*` -> `36` errors triggered only when `farmersdelight` modId is present).

### `C:\oalgocraft-boot\quarantine_w29\` (Carried Over)
- `alexsmobs-2.2.3-neoforge+26.4-SNAPSHOT.jar` (19+ remaining Java API errors, Wave 31+).
- `Mekanism-Suite-26.4-6mod-baseline.jar` (superseded by `Mekanism-Suite-26.4.jar`).

---

## 6. CI & Validation Checklist
- [x] `GL_SCAN=0/0/0/0/0` across all 14 newly GREEN W30 jars
- [x] `python scripts/ci_checks.py` (`exit 0`)
- [x] `python scripts/ci_coverage.py` (`exit 0`)
- [x] `python scripts/agents.py validate` (`exit 0`)
- [x] `POSTCHECK_JAVA_PIDS=0`
- [x] `DRIVE_TOTAL_FILES=169`, `DUPLICATES=0`
