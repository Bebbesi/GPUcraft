# MC 26.4 port wave 7

- **Full JDK 26 + merged bundles + AOT cache server integration test (`port/INTEGRATION_TEST_W7_JDK26.md`)**: **PASS** (`rc=0`) with **101 jars together** (7/9 merged category suites live: `Mekanism-Suite`, `Darkhax-Suite`, `FTB-Core-Suite`, `Fuzs-Suite`, `Puffish-Suite`, `Moogs-Suite`, `Xaero-Suite`, plus `ae2`, `almostunified`, `puffish_skills`, `ftb_teams`, `servercore`, `easy_mob_farm`, `modularrouters`, `oalgocraft-core`, `torchmaster`, **7,646 advancements**).
  - AOT cache (`190.6 MB`): Wall-to-Done **`99.625s -> 96.877s` (-2.8%)**, MC **`Done (15.043s) -> Done (11.699s)` (-22.2%)**.
- **5 new MC 26.4 jars compiled (0 GL/GLFW) -> 57 own/ported + 126 BUMP = 183 MC 26.4 jars total**:
  - `sophisticatedbackpacks-26.4-3.26.29.-SNAPSHOT.jar` (409 classes)
  - `sophisticatedstorage-26.4-1.5.140.-SNAPSHOT.jar` (479 classes)
  - `pickupnotifier-v26.4.0-mc26.4.x+neoforge.jar` (35 classes)
  - `mutantmonsters-v26.4.0-mc26.4.x+neoforge.jar` (194 classes)
  - `StorageDrawers-neoforge-26.4.0.2.jar` (385 classes)
- **Category JAR suites updated in git-ignored `_build/port-26-merged/`**:
  - **NEW `Sophisticated-Suite-26.4.jar`** (3->1, 1,759 classes, `0` split packages, `0` GL/GLFW).
  - **REBUILT `Fuzs-Suite-26.4.jar`** (6->1, 980 classes, `0` split packages).
- Saved updated UTF-8 no-BOM relative-path patches for `sophisticated-backpacks`, `sophisticated-storage`, `pick-up-notifier`, `mutant-monsters`, `storagedrawers`, `libipn`, `inventory-profiles-next`, `simplebackups`, `immersive-optimization`, `repurposed-structures-forge`, `immersive-armors`, `immersive-machinery`, `re-avaritia`, and `open-parties-and-claims`.
- The 1.21.1 pack is unchanged.
