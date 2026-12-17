# Lithostitched (`lithostitched`) — MC 26.4 / NeoForge `26.4.0.32-beta`

- **Upstream repo:** `https://github.com/Apollounknowndev/lithostitched` (`26.4` branch, `2.0.8+beta1`)
- **License:** MIT
- **Status:** **COMPILED** (unblocks `improved_village_placement` & `ctov`!)
- **Built jar:** `_build/port-26-jars/lithostitched-2.0.8+beta1-neoforge-26.4.jar` (dependency: `apollib-1.1.6-neoforge-26.4.jar`)
- **Changes:**
  - Enabled `neoforge` Stonecutter target in `settings.gradle.kts`, `stonecutter.gradle.kts`, and `stonecutter.properties.toml` (`deps.neo_loader = "26.4.0.32-beta"`).
  - Wired local `apollib-1.1.6-neoforge-26.4.jar` in `build.neoforge.gradle.kts`.
  - `LithostitchedRegistrations.java` & `LithostitchedBuiltInRegistries.java`: replaced removed `DeferredRegister.makeRegistry(...)` with `new RegistryBuilder<>(key).create()` registered via `NewRegistryEvent`.
  - `LithostitchedNeoforgeClient.java`: removed F3 debug screen entry listener (`RegisterDebugEntriesEvent` removed in NeoForge 26.4).
  - `Lithostitched.java`: commented out `Apollib.addResourceCondition(...)` calls (requires `apollib 1.2.x`, not yet published for MC 26.4).
- **Patch:** `changes.patch.txt`

## Wave 31 `NoiseColumn.SOLID` Fix (`lithostitched-2.0.8+beta1-neoforge-26.4.jar`)

- **Fix**: Updated `dev.worldgen.lithostitched.api.worldgen.structure.SurfaceSnap.findY` (built in `port-src-lan/projects/lithostitched` matching `2.0.8+beta1` with clean upstream `26.4` common files + NeoForge `26.4.0.32-beta` MDG `2.0.150`) to guard `NoiseColumn.getBlock(y) == NoiseColumn.SOLID` (`null`) with `Blocks.STONE.defaultBlockState()` before calling `.isSolid()`.
- **Verification**: `507/507` jar entry parity vs W30 `lithostitched-2.0.8+beta1-neoforge-26.4.jar`, `javap` verified `NoiseColumn.SOLID` guard in `SurfaceSnap.class`, and `scan_gl.py` passed (`GL_SCAN=0/0/0/0/0 GL11=0`).
