# ecologics

- **Upstream**: https://github.com/samedifferent/Ecologics
- **Branch/Base**: `26.4-crossplatform` (commit `02259969`)
- **License**: `MIT`
- **Status**: `BUILD SUCCESSFUL` (Wave 31 / T1.1: `:neoforge:jar`, `0` compile errors, jar `_build/port-26-jars/Ecologics-NeoFab-26.4-2.8.1.jar`, `2,215,050` B, `GL_SCAN=0/0/0/0/0`)

## Build Environment
- JDK: Temurin `25.0.5.1+2` (Java 25 toolchain)
- Gradle: `9.4.1` (`--no-daemon -Dorg.gradle.jvmargs=-Xmx1536m -Dorg.gradle.workers.max=2`)
- NeoForge: `26.4.0.32-beta`, NeoForm: `26.4-1`, ModDevGradle: `2.0.150`
- Deps: `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0` (`mavenLocal()`), `rusticdelight-neoforge-26.4-1.7.1` (`compileOnly`)

## Completed Fixes (W31 / T1.1)
1. **Restored Farmer's Delight Compat** (`neoforge/integration/farmersdelight/` & `EcologicsNeoForge.java`):
   - Restored `FarmersDelightCompat`, `MaplePieBlock`, `ModCabinetBlock`, and `ModCabinetBlockEntity` (which upstream had temporarily deleted in `5b0fe32d` before Farmer's Delight 26.4 was available) so `ecologics:azalea_cabinet`, `coconut_cabinet`, `flowering_azalea_cabinet`, `maple_cabinet`, `walnut_cabinet`, `maple_pie`, `maple_pie_slice`, and `ecologics:cabinet` block entity are registered when `farmersdelight` is loaded.
   - Re-enabled `FarmersDelightCompat` initialization and creative tab registration in `EcologicsNeoForge`, and added `Capabilities.Item.BLOCK` registration for `CABINET_BLOCK_ENTITY` via `VanillaContainerWrapper`.
   - Wired `mavenLocal()` `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0` in `neoforge/build.gradle`.
2. **Registered Custom `DispenseBehavior` Types (`Registries.DISPENSE_BEHAVIOR_TYPE`):**
   - Registered `ecologics:fill_maple_sap_cauldron` (`MapleSapBucketDispenseItemBehaviour.MAP_CODEC`), `ecologics:place_bucket_on_spile` (`BucketSpileDispenseItemBehaviour.MAP_CODEC`), and `ecologics:fill_bottle_syrup` (`GlassBottleSyrupDispenseItemBehaviour.MAP_CODEC`) in `EcologicsNeoForge.registerModContent(RegisterEvent)` so `data/ecologics/dispense_behavior/maple_sap_bucket.json` resolves cleanly during `RegistryDataLoader`.
   - Wired `ModItems.MAPLE_SAP_BUCKET` `.dispensed(ecologics:maple_sap_bucket)`, returned `DispenseResult.failure()` in `MapleSapBucketDispenseItemBehaviour` when not facing a cauldron (allowing fallthrough to `minecraft:empty_bucket`), and fixed `GlassBottleSyrupDispenseItemBehaviour` fallback recursion (`DispenseResult.failure()`).
3. **Restored Rustic Delight Compat (`REBOOT_W31_BATCH2`):**
   - Restored `neoforge/integration/rusticdelight/RusticDelightCompat.java` and wired it in `EcologicsNeoForge` (loaded when `rusticdelight` is present, plus `registerCreativeTabContent()`) + `neoforge/build.gradle` (`compileOnly` `rusticdelight-neoforge-26.4-1.7.1`) so `ecologics:maple_pancake` and `ecologics:maple_pancakes` (`com.phantomwing.rusticdelight.block.custom.PancakeBlock`) are registered for the datapack recipes, loot table, and advancement.
4. **MC 26.4 / NeoForge `26.4.0.32-beta` Build Alignment**:
   - Updated `gradle.properties` (`version=2.8.1`, `neoforge_version=26.4.0.32-beta`).
   - Updated `ModDataGen.java` to `GatherDataEvent` `event.addProvider(ModDataMapProvider::new)`.
   - Added `https://libraries.minecraft.net/` to `common/build.gradle` for Mojang common artifacts (`1.12.1-mojang`, `5.19.1-mojang`), and excluded `:fabric` (`fabric-loom` 1.19-SNAPSHOT requires Gradle 9.8.0+) to build `:neoforge:jar` on Gradle 9.4.1.
