# Lithostitched (`lithostitched`) — MC 26.4 / NeoForge `26.4.0.32-beta`

- **Upstream repo:** `https://github.com/Apollounknowndev/lithostitched` (`26.4` branch, `2.0.8+beta1`)
- **License:** MIT
- **Status:** **COMPILED** (unblocks `improved_village_placement` & `ctov`!)
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\lithostitched-2.0.8+beta1-neoforge-26.4.jar` (dependency: `apollib-1.1.6-neoforge-26.4.jar`)
- **Changes:**
  - Enabled `neoforge` Stonecutter target in `settings.gradle.kts`, `stonecutter.gradle.kts`, and `stonecutter.properties.toml` (`deps.neo_loader = "26.4.0.32-beta"`).
  - Wired local `apollib-1.1.6-neoforge-26.4.jar` in `build.neoforge.gradle.kts`.
  - `LithostitchedRegistrations.java` & `LithostitchedBuiltInRegistries.java`: replaced removed `DeferredRegister.makeRegistry(...)` with `new RegistryBuilder<>(key).create()` registered via `NewRegistryEvent`.
  - `LithostitchedNeoforgeClient.java`: removed F3 debug screen entry listener (`RegisterDebugEntriesEvent` removed in NeoForge 26.4).
  - `Lithostitched.java`: commented out `Apollib.addResourceCondition(...)` calls (requires `apollib 1.2.x`, not yet published for MC 26.4).
- **Patch:** `changes.patch.txt`
