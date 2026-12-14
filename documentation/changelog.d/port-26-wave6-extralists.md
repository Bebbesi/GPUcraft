# MC 26.4 port wave 6 + Extra Lists 1 & 2 (filtered, merged, Ages & Quests)

- **Filtered Extra Lists 1 & 2 (`port/extra-pack/`)**:
  - Processed **469** jars (List 1, 1.21.1) + **324** jars (List 2, 1.20.1 Forge) = **793** input entries.
  - Removed **55** horror / zombie / gore / infection / parasite / abandoned / lost-city / fallout / post-apocalyptic mods + **14** duplicates / obsolete OpenGL-only shaders (`iris`, `oculus`, `embeddium`, etc.).
  - Deduplicated cleanly into **545 unique surviving mods** (`clean_mods.json`, `FILTERED_TRIAGE.md`, `LIST2_TRIAGE.md`).
  - Downloaded **18** new SHA-512-verified NeoForge 26.4 `BUMP` jars into git-ignored `_build/port-26-extra-bump/` (including `pipez`, `DistantHorizons`, `journeymap`, `fancymenu`, `easy-villagers`, `easy_mob_farm`, `servercore`, `fast-ip-ping`, `skinrestorer`).
- **Ages 1-16 & FTB Quests (`port/extra-pack/`)**:
  - Mapped **544/544 unique surviving namespaces** (0 unmapped, 0 excluded leaks) into OalgoCraft Ages 1-16 in `ages_26_4_overrides.json`.
  - Added **29 optional EN/IT quests** (`mandatory: false`, 0 soft-locks) in `quests_26_4_additions.json` + readable summary in `AGES_AND_QUESTS_PLAN.md`.
- **Wave 6 porting & fixes (24 new built jars -> 52 own/ported + 126 BUMP = 178 MC 26.4 jars total)**:
  - Fixed & live-verified Wave 4 jars (`puffish_attributes`, `justenoughbreeding`) and Wave 5 blockers (`ftb-library`, `ftb-teams`, `puffish_skills`, `almostunified` — booted cleanly on JDK 26, `Done (3.717s)!`).
  - **JDK 26 server integration test (`port/INTEGRATION_TEST_W6.md`)**: **92/96 PASS** (`Done (26.155s)!`).
  - Newly built clean jars (0 GL/GLFW): `puzzleslib` (`26.4.1`), `cutthrough`, `leavesbegone`, `overflowingbars`, `ae2wtlib`, `AI-Improvements`, `appleskin`, `BetterAdvancements`, `BetterF3`, `Aquaculture`, `immersive_aircraft`, `improved-village-placement`, `sparsestructures`, `ct-overhaul-village`, `naturescompass`, `explorerscompass`, `Powah`, `visuality`, `fallingleaves`, `battle-towers`, `alternate_current`, `modular-routers`, `carryon`, `sophisticatedcore` (871 classes).
- **11 Category JAR Suites/Bundles** built in git-ignored `_build/port-26-merged/` (`split_packages: 0`): `Mekanism-Suite`, `AE2-Suite`, `Darkhax-Suite`, `FTB-Core-Suite`, `Fuzs-Suite`, `Compass-Suite`, `Puffish-Suite`, `Moogs-Suite`, `Xaero-Suite`, `Performance-Bundle`, `QoL-Bundle`.
- Verified **77/77** `changes.patch.txt` files are UTF-8 without BOM, `NUL=False`, LF line endings, and relative paths only.
- The 1.21.1 pack is unchanged.
