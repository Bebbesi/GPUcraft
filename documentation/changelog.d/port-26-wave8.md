# MC 26.4 port wave 8

- **Final JDK 26 + AOT cache + merged category suites integration test (`port/INTEGRATION_TEST_W8_JDK26.md`)**: **PASS (`rc=0`) with 106 / 112 jars** (**9 / 10 category suites live**: `Mekanism-Suite`, `AE2-Suite`, `Darkhax-Suite`, `FTB-Core-Suite`, `Fuzs-Suite` [6 mods], `Compass-Suite`, `Puffish-Suite`, `Moogs-Suite`, `Xaero-Suite`, plus `carryon`, `immersive_aircraft`, `SimpleBackups`, `immersive_armors`, `immersive_machinery`, `Powah`, `StorageDrawers`, `modular-routers`, `almostunified`, `servercore`, `easy_mob_farm`, `oalgocraft-core`, `torchmaster`).
  - No AOT (fresh world): Wall-to-`Done` **`48.010s`**, MC `Done` **`6.518s`**.
  - **AOT Run (`185.3 MB`, warm world):** Wall-to-`Done` **`39.282s` (-18.2%)**, MC `Done` **`0.885s`**, RSS `4511.7 MB`.
- **Fixed & rebuilt (0 GL/GLFW)**: `carryon`, `ae2wtlib` (+ rebuilt `AE2-Suite-26.4.jar`, 1,913 classes), `immersive-aircraft`, `alternate-current`, `natures-compass` + `explorers-compass` (+ rebuilt `Compass-Suite-26.4.jar`), `aquaculture`, `battle-towers`.
- **7 new MC 26.4 jars compiled (0 GL/GLFW) -> 64 own/ported + 126 BUMP = 190 MC 26.4 jars total**:
  - `SimpleBackups-26.4.1.jar` (79 classes)
  - `immersive_optimization-neoforge-26.4-0.0.0-SNAPSHOT.jar` (24 classes)
  - `repurposed_structures-7.8.5+26.4-neoforge.jar` (220 classes)
  - `immersive_armors-1.8.3+26.3.jar` (97 classes)
  - `immersive_machinery-26.4-SNAPSHOT.jar` (54 classes)
  - `libIPN-neoforge-26.4-6.10.0-SNAPSHOT.jar` (327 classes, Kotlin `2.4.20` bundled)
  - `InventoryProfilesNext-neoforge-26.4-2.3.9-SNAPSHOT.jar` (771 classes)
- Documented 6 quarantined jars (`Aquaculture`, `battle-towers`, `Sophisticated-Suite`, `immersive_optimization`, `alternate_current`, `repurposed_structures`) and 2 blocked pre-bumped repos (`re-avaritia`, `open-parties-and-claims`).
- The 1.21.1 pack is unchanged.
