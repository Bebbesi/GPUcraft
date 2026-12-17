# OalgoCraft 26.4 — List 2 (`1.20.1 Forge`) Triage & Dedup Report

- **Source:** `port/extra-pack/INPUT_MODLIST_2_1201.txt` (**324** jars)
- **Excluded (horror / zombie / gore / infection / parasite / abandoned / lost-city / post-apocalyptic):** **29**
- **Excluded (obsolete 1.20.1 OpenGL / Forge perf shims):** **10**
- **Deduplicated against List 1 (`clean_mods.json`):** **169** surviving + **1** already-removed
- **Deduplicated against OalgoCraft 26.4 jars:** **9**
- **Truly NEW surviving clean mods merged:** **106** (**12** NeoForge 26.4 `BUMP` downloaded & SHA-512 verified into `_build/port-26-extra-bump/`, **94** added to `port_queue`)
- **Combined List 1 + List 2 surviving mods:** **545** (**0 unmapped**)

## Newly Downloaded NeoForge 26.4 `BUMP` Jars (`_build/port-26-extra-bump/`)

| Modid | Input 1.20.1 Jar | Downloaded 26.4 Jar | Size | Age | Notes |
|---|---|---|---:|---:|---|
| `deuf` | `deuf-1.20.1-1.3.jar` | `deuf-26.1-1.0.jar` | 12,987 B | 1 | Duplicate Entity UUID Fix (NeoForge 26.4 BUMP) |
| `distanthorizons` | `DistantHorizons-3.2.0-b-1.20.1-fabric-forge.jar` | `DistantHorizons-3.4.1-26.4-fabric-neoforge.jar` | 29,730,037 B | 1 | LOD distant terrain renderer (NeoForge 26.4 BUMP; test w/ Vulkan) |
| `easy_mob_farm` | `easy_mob_farm-forge-1.20.1-10.10.0.jar` | `easy_mob_farm-neoforge-26.4-11.2.0.jar` | 946,829 B | 8 | Compact server-friendly mob farms (NeoForge 26.4 BUMP) |
| `easy_villagers` | `easy-villagers-forge-1.20.1-1.1.23.jar` | `easy-villagers-neoforge-1.1.49+26.4.jar` | 484,190 B | 2 | Compact villager trading/farm blocks (NeoForge 26.4 BUMP) |
| `fancymenu` | `fancymenu_forge_3.9.8_MC_1.20.1.jar` | `fancymenu_neoforge_3.11.3_MC_26.4.jar` | 38,097,887 B | 1 | Main menu customization (NeoForge 26.4 BUMP) |
| `fastipping` | `fast-ip-ping-v1.0.11-mc1.20.4-forge.jar` | `fast-ip-ping-v1.0.13-mc26.4.jar` | 11,313 B | 1 | Skips slow reverse DNS lookup (NeoForge 26.4 BUMP) |
| `journeymap` | `journeymap-1.20.1-5.10.3-forge.jar` | `journeymap-neoforge-26.4-6.0.12.jar` | 4,393,124 B | 1 | Real-time world map & waypoints (NeoForge 26.4 BUMP) |
| `konkrete` | `konkrete_forge_1.8.0_MC_1.20-1.20.1.jar` | `konkrete_neoforge_1.11.2_MC_26.4.jar` | 586,897 B | 1 | FancyMenu/JustZoom core library (NeoForge 26.4 BUMP) |
| `melody` | `melody_forge_1.0.3_MC_1.20.1-1.20.4.jar` | `melody_neoforge_1.0.18_MC_26.4.jar` | 52,800 B | 1 | OpenAL background audio library (NeoForge 26.4 BUMP) |
| `redirected` | `redirected-forge-1.0.0-1.20.1.jar` | `redirected-2.0.1+26.4-neoforge.jar` | 102,446 B | 1 | Enum memory deduplication (NeoForge 26.4 BUMP) |
| `servercore` | `servercore-forge-1.5.2+1.20.1.jar` | `servercore-neoforge-1.6.0+26.4.jar` | 1,457,445 B | 1 | Server performance optimizations (NeoForge 26.4 BUMP) |
| `txnilib` | `txnilib-forge-1.0.24-1.20.1.jar` | `txnilib-2.1.0+26.4-neoforge.jar` | 719,475 B | 1 | Txni multiversion library (NeoForge 26.4 BUMP) |

## Excluded — Horror / Zombie / Gore / Infection / Parasite / Abandoned / Lost-City

| Jar | Reason |
|---|---|
| `abandoned_city_buildings_furniture_plugin-1.1.0.jar` | Abandoned city plugin (excluded) |
| `Anti-Infection_Blocks-v1.1.0_Forge-1.20.1.jar` | Infection / zombie-apocalypse block mod (excluded) |
| `ArPhEx-5.0.2-forge-1.20.1.jar` | Horror/parasite arachnid mod (ArPhEx — excluded) |
| `berezka_plugins_for_abandoned_city_buildings-1.1.0-forge-1.20.1.jar` | Abandoned city plugin (excluded) |
| `big_lost_city-1.0.1-forge-1.20.1.jar` | Lost city / post-apocalyptic structure mod (excluded) |
| `born_in_chaos_[Forge]1.20.1_1.7.5.jar` | Horror/undead/chaos mob mod (Born in Chaos — excluded) |
| `EnhancedVisuals_FORGE_v1.8.29_mc1.20.1.jar` | Gore/blood screen-splatter mod (EnhancedVisuals: 'Feel the pain!') |
| `EyesInTheDarkness-1.20.1-1.3.10.jar` | Horror jumpscare mod (Eyes in the Darkness — excluded) |
| `gardens-of-the-dead-forge-4.0.4.jar` | Undead/dead-themed biome mod (Gardens of the Dead — excluded) |
| `hauntedharvest-1.20-3.2.0.jar` | Halloween/horror seasonal mod (Haunted Harvest — excluded) |
| `horror_element_mod-1.6.3-forge-1.20.1.jar` | Horror gore/element decoration mod (excluded) |
| `kurolib-0.3-forge-1.20.1.jar` | Horror dependency library (Modrinth: 'for SCP: Overtime and The Box of Horrors') |
| `lukesmutation-1.20.1-1.0.0(1).jar` | Mutation/horror mob mod (excluded) |
| `Luminous Halloween V1.2 - Forge 1.20.1.jar` | Halloween/horror mod (excluded) |
| `Luminous Monsters V1.2.8 - Forge 1.20.1.jar` | Horror/monster mob mod (excluded) |
| `postapocalypse_structures-1.0.2-forge-1.20.1.jar` | Post-apocalyptic structure mod (excluded) |
| `realmrpg_skeletons-1.1.0-forge-1.20.1.jar` | Corpse/skeleton horror decoration mod (excluded) |
| `scary_mobs_and_Bosses_mod_1.20.1-1.3.0.jar` | Scary/horror mobs & bosses mod (excluded) |
| `spore_1.20.1_2.2.0j.jar` | Fungal Infection: Spore parasite mod (excluded) |
| `sporeinfest-1.0.6.jar` | Spore/infection/parasite mod (excluded) |
| `srp_spartans-1.0.5.jar` | Scape and Run: Parasites addon (excluded) |
| `The-Hordes-1.20.1-1.6.3g-all.jar` | Zombie horde/infection mod (excluded) |
| `the_lost_city-1.4.1-fix.jar` | Lost city / post-apocalyptic mod (excluded) |
| `the_lost_city_and_dragns_valiant_vehicles-1.0.2.jar` | Lost city addon (excluded) |
| `the_lost_city_delight-1.1.0.jar` | Lost city addon (excluded) |
| `the_lost_city_tacz_plugin-1.1.0.jar` | Lost city addon (excluded) |
| `whisperwoods-1.20.1-2.1.2-forge.jar` | Horror forest entity mod (Whisperwoods — excluded) |
| `Zombie Island 1.20.1 0.1.3.5.jar` | Zombie island survival mod (excluded) |
| `zombie_variants-forge-1.0.3-1.20.1.jar` | Zombie variant mod (excluded) |

## Excluded — Obsolete 1.20.1 OpenGL / Forge Shims

| Jar | Reason |
|---|---|
| `canary-mc1.20.1-0.3.3.jar` | Obsolete 1.20.1 Lithium Forge fork (superseded on NeoForge 26.4) |
| `chloride-FORGE-mc1.20.1-v1.8.1.jar` | Obsolete 1.20.1 Embeddium/OpenGL addon |
| `embeddium-0.3.31+mc1.20.1.jar` | Obsolete 1.20.1 OpenGL renderer fork (replaced by MC 26.4 Vulkan + Sodium/native) |
| `kryptonReforged-0.2.3.jar` | Obsolete 1.20.1 Forge Krypton fork |
| `MCreatorMemFix-1.0.4.jar` | Obsolete 1.20.1 MCreator memory leak patch |
| `MyServerIsCompatible-1.20-1.0.jar` | Obsolete 1.20.1 server compatibility marker bypass |
| `oculus-mc1.20.1-1.8.0.jar` | Obsolete 1.20.1 OpenGL shader mod (incompatible with MC 26.4 native Vulkan) |
| `smoothboot(reloaded)-mc1.20.1-0.0.4.jar` | Obsolete 1.20.1 boot thread tweak |
| `starlight-1.1.2+forge.1cda73c.jar` | Obsolete 1.20.1 lighting engine rewrite (merged into vanilla since 1.20) |
| `StarlightxAE-1.20.1-1.1-forge.jar` | Obsolete 1.20.1 Starlight addon |

## Borderline Reviewed & Kept

- `aquamirae` — Ocean dungeon/boss RPG adventure (not horror/gore)
- `Enhanced-Celestials` — Fantasy lunar events (harvest/blue/blood moons)
- `MutantMonsters` — Classic action boss variants (already prepared in Wave 6b `#82`)
- `darkheads` — Cosmetic player head drop on death
- `JustEnoughGuns`, `lradd`, `tacz_eo`, `tacz_turrets` — Firearm addons mapped to Age 9 (Electrical/Military)
- `DistantHorizons` — Downloaded native 26.4 NeoForge release; verify runtime compatibility with MC 26.4 Vulkan backend

## Truly New Surviving `port_queue` Mods (List 2)

| Modid | Jar | Category | Age | Modrinth Hit | Notes |
|---|---|---|---:|---|---|
| `advancementplaques` | `AdvancementPlaques-1.20.1-forge-1.6.9.jar` | `qol_ui` | 1 | — | Client advancement toast UI (CC-BY-NC-ND-4.0, prepared in #82) |
| `automessage` | `automessage-merged-1.20.1-3.0.0.jar` | `qol_ui` | 1 | `auto-message` | Automated server message utility |
| `autopickupfilter` | `Auto Pickup Filter - Forge 1.20.1-1.1.0.jar` | `qol_ui` | 1 | `auto-pickup-filter` | Client/server pickup filter QoL |
| `boh` | `boh-0.0.9-forge-1.20.1.jar` | `misc` | 1 | — | Unidentified short-acronym mod (verify inside 1.20.1 jar) |
| `c2me` | `c2meforge-0.2.0-forge.2-all.jar` | `performance` | 1 | — | Concurrent chunk generation engine |
| `cherishedworlds` | `cherishedworlds-forge-6.1.7+1.20.1.jar` | `qol_ui` | 1 | — | Pin/protect favorite worlds in singleplayer menu |
| `chunksending` | `chunksending-1.20.1-2.8.jar` | `performance` | 1 | — | Optimized chunk packet pacing |
| `cleanswing` | `cleanswing-1.20-1.8.jar` | `qol_ui` | 1 | — | Swing through grass to hit mobs |
| `configured` | `configured-forge-1.20.1-2.2.3.jar` | `qol_ui` | 1 | `configured` | In-game config editor UI |
| `cosmeticarmorreworked` | `cosmeticarmorreworked-1.20.1-v1a.jar` | `qol_ui` | 1 | — | Cosmetic armor overlay slots |
| `crafting_essentials` | `crafting_essentials-1.4.0-forge-1.20.1.jar` | `qol_ui` | 1 | — | Crafting QoL utilities |
| `cristellib` | `cristellib-1.1.6-forge.jar` | `library` | 1 | — | Structure placement config library (CC-BY-NC-ND-4.0) |
| `darkheads` | `darkheads-forge-1.20.1-1.0.6.jar` | `misc` | 1 | `darkheads` | Drops player head on PvP/death |
| `data_anchor` | `Data_Anchor-forge-1.20.1-1.0.0.20.jar` | `library` | 1 | `data-anchor` | Networked data syncing library |
| `dynamiclights` | `dynamiclights-v1.9-mc1.17-1.21.5-mod.jar` | `qol_ui` | 1 | — | Dynamic held/dropped light sources |
| `ew` | `EW-Forge-1.20.1-1.0.0.jar` | `misc` | 1 | — | Short-acronym mod (verify inside 1.20.1 jar) |
| `fastasyncworldsave` | `fastasyncworldsave-1.20.1-2.6.jar` | `performance` | 1 | — | Async world save optimization |
| `fastpaintings` | `fastpaintings-1.20-1.2.7.jar` | `performance` | 1 | — | Faster painting entity rendering |
| `guccivuitton` | `guccivuitton-1.20.1-0.2.2.jar` | `misc` | 1 | — | Fashion/cosmetic accessory mod |
| `iceberg` | `Iceberg-1.20.1-forge-1.1.25.jar` | `library` | 1 | `iceberg` | UI/rendering library (CC-BY-NC-ND-4.0, prepared in #82) |
| `justzoom` | `justzoom_forge_2.1.1_MC_1.20.1.jar` | `qol_ui` | 1 | — | Smooth keybind zoom |
| `kubejs` | `kubejs-forge-2001.6.5-build.26.jar` | `tech` | 1 | `kubejs` | Modpack scripting engine |
| `lagless` | `lagless-1.0.0.jar` | `performance` | 1 | `lagless.` | Server tick/lag cleanup utility |
| `legendarytooltips` | `LegendaryTooltips-1.20.1-forge-1.4.5.jar` | `qol_ui` | 1 | — | Rarity-styled tooltips (CC-BY-NC-ND-4.0, prepared in #82) |
| `lionfishapi` | `lionfishapi-3.0.jar` | `library` | 1 | — | Library for Cataclysm / worldgen mods |
| `lithosphere` | `lithosphere 1.6 17.06.2025 (1.20 - 1.20.4).jar` | `biomes_dimensions` | 1 | `lithosphere` | Realistic Overworld terrain generation |
| `luminoustag` | `LuminousTag V1.1 - Forge 1.20.1.jar` | `library` | 1 | — | Companion tag library for Luminous mods |
| `mobsunscreen` | `mobsunscreen-forge-1.20.1-3.1.1.jar` | `misc` | 1 | — | Prevents mobs from burning in daylight |
| `monolib` | `monolib-forge-1.20.1-4.0.2.jar` | `library` | 1 | `monolib` | Shared modding library |
| `obscure_api` | `obscure_api-18.jar` | `library` | 1 | `obscure-api` | Core library for Aquamirae/Obscuria mods |
| `perf_tweaks` | `perf_tweaks-forge-1.20.1-1.4.0.jar` | `performance` | 1 | — | Lightweight performance tweaks |
| `platform` | `Platform-forge-1.20.1-1.3.4.jar` | `library` | 1 | `platform` | Cross-loader library |
| `prism` | `Prism-1.20.1-forge-1.0.5.jar` | `library` | 1 | `prism-lib` | Color/gradient UI library (CC-BY-NC-ND-4.0, prepared in #82) |
| `sit` | `sit-1.20.1-1.3.5.jar` | `qol_ui` | 1 | — | Sit on slabs and stairs |
| `smoothmovement` | `smoothmovement-1.20.1-2.6.jar` | `qol_ui` | 1 | — | Smooth player movement step/control |
| `sob` | `SOB-Forge-1.20.1-1.0.0.jar` | `misc` | 1 | — | Short-acronym mod (verify inside 1.20.1 jar) |
| `structureessentials` | `structureessentials-1.20.1-5.0.jar` | `performance` | 1 | — | Structure spawn performance/timeout fixes |
| `toastcontrol` | `ToastControl-1.20.1-8.0.3.jar` | `qol_ui` | 1 | — | Disable/filter screen toast popups |
| `yeetusexperimentus` | `YeetusExperimentus-Forge-2.3.1-build.6+mc1.20.1.jar` | `qol_ui` | 1 | — | Suppresses experimental world settings warning |
| `advanced_stands` | `Advanced Stands MC 1.20.1 - 1.0.0 Forge.jar` | `building_decor` | 2 | — | Custom armor/item stands |
| `beautifulcampfires` | `beautifulcampfires-forge-1.20.1-1.0.1.jar` | `building_decor` | 2 | — | Decorative campfire variants |
| `beb` | `BEB-Forge-1.20.1-6.0.0.jar` | `building_decor` | 2 | — | Decorative/building mod (verify modid inside 1.20.1 jar) |
| `chiselsandbits` | `chisels-and-bits-forge-20.1.20.jar` | `building_decor` | 2 | — | Voxel-level microblock building |
| `clothing_of_the_lowlands` | `Clothing_Of_The_Lowlands-1.0.8-forge-1.20.1.jar` | `building_decor` | 2 | — | Medieval/lowland cosmetic clothing |
| `comforts` | `comforts-forge-6.4.0+1.20.1.jar` | `qol_ui` | 2 | `comforts` | Sleeping bags & hammocks |
| `delightful` | `Delightful-1.20.1-3.8.1.jar` | `food_delight` | 2 | `delightful` | Farmer's Delight compatibility & foods |
| `diagonalwalls` | `DiagonalWalls-v8.0.4-1.20.1-Forge.jar` | `building_decor` | 2 | — | Diagonal wall placement |
| `diagonalwindows` | `DiagonalWindows-v8.1.5-1.20.1-Forge.jar` | `building_decor` | 2 | — | Diagonal window/pane placement |
| `guardvillagers` | `guardvillagers-1.20.1-1.6.18.jar` | `misc` | 2 | — | Village guard NPCs (ARR/non-AI license per #83) |
| `hearths` | `Hearths v1.0.5.mod.jar` | `worldgen_structures` | 2 | `hearths` | Cozy Nether/Overworld camp & hearth structures |
| `magic_vibe_decorations` | `magic_vibe_decorations-1.0.4-forge-1.20.1.jar` | `building_decor` | 2 | `magic-vibe-decorations` | Fantasy/cozy decorative props |
| `medieval_buildings` | `medieval_buildings-1.20.1-1.1.3-forge.jar` | `worldgen_structures` | 2 | `medieval-buildings` | Medieval Overworld structures |
| `more_beautiful_torches` | `more_beautiful_torches-merged-1.20.1-3.0.0.jar` | `building_decor` | 2 | `more-beautiful-torches` | Wood/stone-themed decorative torches |
| `smarterfarmers` | `smarterfarmers-1.20-2.1.2.jar` | `food_delight` | 2 | — | Smarter villager farming AI |
| `villagesandpillages` | `villagesandpillages-forge-mc1.20.1-1.0.2.jar` | `worldgen_structures` | 2 | — | Vanilla-style village & pillager structures |
| `betterarcheology` | `betterarcheology-1.2.1-1.20.1.jar` | `worldgen_structures` | 3 | — | Archeology dig sites & artifacts |
| `disenchanting_table` | `disenchanting_table-merged-1.20.1-5.0.2.jar` | `qol_ui` | 3 | — | Extract enchantments onto books |
| `easyanvils` | `EasyAnvils-v8.0.2-1.20.1-Forge.jar` | `qol_ui` | 3 | — | Improved anvil mechanics & costs |
| `easymagic` | `EasyMagic-v8.0.1-1.20.1-Forge.jar` | `qol_ui` | 3 | — | Improved enchanting table mechanics |
| `realmrpg_quests` | `realmrpg_quests-0.1.1-forge-1.20.1.jar` | `worldgen_structures` | 3 | — | NPC quest/encounter structures |
| `mandragora` | `mandragora-1.0.0.jar` | `biomes_dimensions` | 4 | — | Botanical/fantasy flora & creatures |
| `mysticaloaktree` | `mysticaloaktree-1.20-1.11.jar` | `worldgen_structures` | 4 | — | Rare wise mystical oak tree structure |
| `customizableelytra` | `customizableelytra-forge-2.1.2+1.20.jar` | `qol_ui` | 5 | — | Banner/dye customization for elytra |
| `enhancedcelestials` | `Enhanced-Celestials-forge-1.20.1-5.0.3.2.jar` | `biomes_dimensions` | 5 | `enhanced-celestials` | Lunar events (harvest/blue/blood moons) |
| `fantasy_weapons` | `fantasy_weapons-forge-0.4-1.20.1.jar` | `combat_weapons` | 5 | `fantasy_weapons` | Fantasy melee weapons |
| `immersive_armors` | `immersive_armors-1.7.2+1.20.1-forge.jar` | `combat_weapons` | 5 | `immersive-armors` | Tiered RPG armor sets (migrated in #83) |
| `more_bows_and_arrows` | `more_bows_and_arrows-merged-1.20.1-5.0.1.jar` | `combat_weapons` | 5 | `more-bows-and-arrows` | Tiered bows & special arrows |
| `multiarroweffects` | `MultiArrowEffects-Forge-1.20.1-1.0.0.jar` | `combat_weapons` | 5 | — | Arrow effect enchantments/variants |
| `mutantmonsters` | `MutantMonsters-v8.0.8-1.20.1-Forge.jar` | `combat_weapons` | 5 | — | Action boss variants of vanilla mobs (prepared in #82) |
| `new_shield_variants` | `new_shield_variants-forge-1.20.1-2.2.0.jar` | `combat_weapons` | 5 | `new-shield-variants` | Tiered material shields |
| `paraglider` | `Paraglider-forge-20.1.3.jar` | `qol_ui` | 5 | `paragliders` | Zelda-style stamina & paraglider |
| `spartantoolkit` | `spartantoolkit-1.20.1-1.6.1.jar` | `combat_weapons` | 5 | — | Addon toolkit for Spartan Weaponry |
| `trimeffects` | `trimeffects-forge-mc1.20-2.1.2.jar` | `qol_ui` | 5 | `trimeffects` | Passive effects for armor trims |
| `aquamirae` | `aquamirae-forge-1.20.1-6.4.0.jar` | `worldgen_structures` | 6 | `aquamirae` | Deep-sea frozen ship dungeon & boss adventure |
| `bygonenether` | `bygonenether-1.3.2-1.20.x.jar` | `worldgen_structures` | 6 | — | Nether structure & bastion overhaul |
| `customnetherportals` | `Custom Nether Portals - Forge - MC 1.20.1- 2.0.0.jar` | `biomes_dimensions` | 6 | — | Custom-shaped Nether portals |
| `medieval_buildings_nether_edition` | `medieval_buildings_nether_edition-1.20.1-1.0.2-forge.jar` | `worldgen_structures` | 6 | `medieval-buildings-nether-edition` | Medieval Nether structures |
| `dragns_valiant_vehicles` | `DragNs_Vehicles-1.20.1-1.5.jar` | `vehicles` | 8 | `dragns-valiant-vehicles` | Classic/valiant vehicles pack |
| `elevatorid` | `elevatorid-1.20.1-1.9.1-forge.jar` | `tech` | 8 | — | OpenBlocks-style elevator blocks |
| `iav` | `IAV-1.1.11-1.20.1.jar` | `vehicles` | 8 | `iav` | Immersive Vehicles (MTS) IAV pack |
| `multipiston` | `multipiston-1.20-1.2.43-RELEASE.jar` | `tech` | 8 | — | MineColonies/Structurize multi-piston utility |
| `storagedrawers` | `StorageDrawers-forge-1.20.1-12.14.3.jar` | `storage` | 8 | `storagedrawers` | Bulk item storage drawers (deferred in #81) |
| `veb` | `VEB-1.1.11-1.20.1.jar` | `vehicles` | 8 | `veb-aws` | Immersive Vehicles (MTS) VEB vehicle pack |
| `justenoughguns` | `JustEnoughGuns-0.14.1-1.20.1.jar` | `combat_weapons` | 9 | `justenoughguns` | Modern/scrap firearms mod |
| `lradd` | `lradd-1.20.1-0.3.0.jar` | `combat_weapons` | 9 | — | TaCZ/LesRaisins gun addon |
| `tacz_eo` | `tacz_eo-1.2.0+1.20.1-forge.jar` | `combat_weapons` | 9 | — | TaCZ addon/extended options |
| `tacz_turrets` | `tacz_turrets-1.1.2-all.jar` | `combat_weapons` | 9 | `tacz-turrets` | Automated TaCZ firearm turrets |
| `bquarry` | `bquarry-1.0.1-forge-1.20.1.jar` | `tech` | 10 | `bquarry` | Automated mining quarry |
| `medievalend` | `forge-medievalend-1.0.1.jar` | `worldgen_structures` | 10 | — | Medieval End dimension structures |
| `mekajadeupgrade` | `mekajadeupgrade-1.3-20.1.jar` | `mekanism` | 10 | `mekajadeupgrades-mekanism-addon` | Mekanism/Jade info integration |
| `mekalus` | `mekalus-mc1.20.1-1.8.0.1.jar` | `mekanism` | 10 | — | Mekanism expansion/addon |
| `ae2insertexportcard` | `ae2insertexportcard-1.20.1-1.3.0.jar` | `ae2` | 11 | — | AE2 insert/export upgrade card |
| `appliedenoughitems` | `appliedenoughitems-1.1.1.jar` | `ae2` | 11 | — | AE2/JEI integration |
| `digitalminersdimension` | `digitalminersdimension-1.0.jar` | `biomes_dimensions` | 14 | — | Dedicated mining dimension |

## Deduplication Summary

- Exact/fuzzy duplicates skipped against List 1 surviving mods: **169** (incl. `spartanweaponry`→`spartan_weaponry_unofficial`, `spartanshields`→`spartanshieldsunofficial`, `nethersdelight`→`mynethersdelight`).
- Duplicates skipped against List 1 removed list: **1**.
- Duplicates skipped against OalgoCraft 26.4 existing jars (`port-26-bump-jars`, `port-26-extra-bump`, `port-26-jars`): **9**.
