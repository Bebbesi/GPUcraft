# Integration Test W32 — Full 324-Mod Client Boot on NeoForge 26.4.0.32-beta

- **Date:** 2026-12-17
- **Platform:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Java `25`, Windows x64 (RTX 5090)
- **Result:** `LAUNCH_SUCCESS` in **94.8 s** (OpenAL initialized, `Sound engine started`, all texture atlases including `8192x4096` blocks/items stitched, 8 s post-title stability verified, **0 crashes**, **0 `FATAL`**).

## Fixes Applied to Reach Clean 324-Mod Boot

1. **Pack deduplication & `QoL-Bundle-26.4.jar` cleanup**
   - Removed 15 redundant `*-Bundle-*.jar` / duplicate standalone jars superseded by `*-Suite-26.4.jar` (`Mekanism`, `Moogs`, `Xaero`, `Darkhax/Prickle`, `Performance-Bundle`, older `modonomicon-2.28.0`).
   - Stripped `leavesbegone` and `cutthrough` (41 entries + `neoforge.mods.toml` blocks) from `QoL-Bundle-26.4.jar` (already provided by `Fuzs-Suite-26.4.jar`) while retaining `appleskin` and the 11 other QoL mods, removing the 11 duplicate standalone jars.
   - Selected the newest 2026-12-17 `01-ported-jars` builds over 2026-12-14/15 duplicates (resolving `Immersive-Suite-26.4.jar`'s missing `MidnightControlsHintsMixin`).
2. **Missing required dependency**
   - Added `nanite-library-neoforge-26.4.0.1.jar` (`nanitelibrary`, required by `justhammers`).
3. **NeoForge `26.4.0.32-beta` API compatibility ports (`port/tools/patch_neoforge_26_4_32.py`)**
   - `pipez-neoforge-1.2.33+26.4.jar` (5 classes, 2 factory rewrites)
   - `easy-villagers-neoforge-1.1.49+26.4.jar` (3 classes, 2 factory rewrites)
   - `BuildingWands_3.3.5_release_neoforge_26.4.jar` (3 classes, 1 factory rewrite)
   - `supermartijn642corelib-1.1.28.1-neoforge-mc26.4.jar` (1 class; fixes `simplemagnets`, `rechiseled`, `trashcans`)
   - `journeymap-neoforge-26.4-6.0.12.jar` (1 class)
   - Mappings: `IContainerFactory` -> `ExtendedMenuSupplier`, `new DeferredClientRegister$*(modId)` -> `DependentDeferredRegister.create*(modId)`, `RenderGuiEvent*` -> `RenderHudEvent*`, `RenderGuiLayerEvent*` -> `RenderHudLayerEvent*`, `VanillaGuiLayers` -> `VanillaHudLayers`.
4. **Merged multi-mod jar `@EventBusSubscriber` scoping**
   - Added explicit `modid` to all 6 unscoped `@EventBusSubscriber` classes across merged jars: 4 in `QoL-Bundle-26.4.jar` (`constructionstick`, fixing `KeyMapping.Category 'constructionstick:category' is already registered`) and 2 in `AE2-Suite-26.4.jar` (`ae2`, `ae2wtlib`).
5. **Ars Nouveau `KeyHandler.MINECRAFT` NPE fix**
   - Replaced all 20 `GETSTATIC KeyHandler.MINECRAFT` reads in `ars_nouveau-26.4-5.14.0.jar` with `Minecraft.getInstance()`, preventing `NullPointerException` when keys are pressed during/after early classloading.

## Verification

- `python port/tools/patch_neoforge_26_4_32.py --check <mods_dir>` -> `0 problem(s)` across all 324 jars.
- `python port/tools/test_client_launch.py` -> `LAUNCH_SUCCESS after 94.8s` (exit code `0`).
