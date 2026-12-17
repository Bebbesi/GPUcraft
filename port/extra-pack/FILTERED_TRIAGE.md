# Extra Pack Filter & Modrinth 26.4 Triage Report

- **Input jars** (`INPUT_MODLIST.txt`): **469**
- **Removed (horror / zombie / gore / apocalypse)**: **26**
- **Removed (duplicates / OpenGL-only shaders)**: **4**
- **Surviving mods**: **439**
  - **Already in 26.4** (`port-26-bump-jars` / `port-26-jars` / lockfile): **80**
  - **New NeoForge 26.4 `BUMP` downloaded** (`_build/port-26-extra-bump/`, SHA-512 verified): **6** (verified OK: **6**)
  - **Port queue** (no NeoForge 26.4 release on Modrinth yet): **353**

## 1. Removed — Horror / Zombie / Gore / Apocalypse

| Jar | Reason |
|---|---|
| `abandoned_cabins-1.3.1-neoforge-1.21.1.jar` | Abandoned structure mod (excluded per user update #71) |
| `abandoned_city_buildings-1.0.0-fix-neoforge-1.21.1.jar` | Modrinth title: 'Apocalypse structures: Abandoned city buildings' — abandoned/apocalypse themed |
| `abandoned_structures-1.4.0-neoforge-1.21.1.jar` | Abandoned structures mod (excluded per user update #71) |
| `armor_series__fallout-2.0.0-neoforge-1.21.1.jar` | Fallout / post-apocalyptic themed power armor (excluded per user update #71) |
| `ArPhEx-6.0.5b-neoforge-1.21.1.jar` | Arthropod Phobia Expansions — horror/arachnophobia/parasite mobs |
| `bloodbits-2.1.7-neoforge-1.21.1.jar` | Gore / blood splatter visual mod |
| `BuriedWrecks-1.21.1-7.0.1.jar` | Abandoned/buried wrecks structure mod (excluded per user update #71) |
| `cinchsabandonedhouses-UNIVERSAL-1.21-26.2-2.1.0.jar` | Abandoned houses mod (excluded per user update #71) |
| `crimson_curse-1.4.3.1.jar` | Crimson Curse: Infection — virus/horror infection mod |
| `forgotten_church-1.0.0-neoforge-1.21.1.jar` | Modrinth desc: 'Adds a creepy abandoned church with zombies and hidden loot' — zombie/abandoned themed |
| `huskspawn-1.21.1-3.9.jar` | Extra husk/zombie spawning mod |
| `Luminous Halloween V1.2 - NeoForge 1.21.1.jar` | Halloween spooky horror boss mod |
| `Luminous-Monsters-V1.3.1-NeoForge-1.21.1.jar` | Adds 16 new zombie and skeleton variants |
| `macabre-1.0.1-neoforge-1.21.1.jar` | Flesh and gore dimension / horror mod (Macabre: Call of False Prophets) |
| `moreuniquezombies-1.0.0-neoforge-1.21.1-21.1.218.jar` | Additional zombie variants mod |
| `MutantsZombies-2.0.0-NeoForge-mc1.21.1.jar` | Mutant zombies horror/undead mod |
| `nether_zombies-1.0-neoforge-1.21.1.jar` | Nether zombies mob mod |
| `ssp_abandoned_piece_of_art-2.0.0-neoforge-1.21.1.jar` | Abandoned structure mod (excluded per user update #71) |
| `stimpak-0.0.3.jar` | Fallout / post-apocalyptic themed stimpak item (excluded per user update #71) |
| `tacz_fallout-neoforge-1.21.1-0.2.2.jar` | Fallout / post-apocalyptic themed TaCZ gunpack (excluded per user update #71) |
| `The-Hordes-1.21.1-1.6.3f.jar` | Monster horde invasions and zombie infection mod |
| `UndeadNights-2.3.1-NeoForge-mc1.21.jar` | Undead horde / zombie invasion nights mod |
| `UndergroundBunkers-1.0.4-1.21.x-neoforge.jar` | Underground bunker / post-apocalyptic themed (excluded per user update #71) |
| `Zombie Island 1.21.1 0.1.3.5.jar` | Zombie island apocalypse/survival mod |
| `zombie_variants-neoforge-1.0.3-1.21.1.jar` | Zombie variants mod |
| `ZoNiEx-1.2.1-neoforge-1.21.1.jar` | Zombie Nightmare Expansions — undead horror monsters |

## 2. Removed — Duplicates & OpenGL-Only (Vulkan Incompatible)

| Jar | Reason |
|---|---|
| `iris-flywheel-compat-NeoForge-2.4.0.jar` | Iris/OpenGL shader compat incompatible with MC 26.4 native Vulkan backend |
| `iris-neoforge-1.8.14-beta.1+mc1.21.1.jar` | OpenGL shader mod incompatible with MC 26.4 native Vulkan backend |
| `TaCZ-1.21.1-NeoForge-1.1.8-hotfix-r4-optimized.jar` | Duplicate TaCZ jar (keeping newest tacz-neoforge-1.21.1-1.2.0-hotfix2.jar) |
| `tacz-neoforge-1.21.1-1.1.8-hotfix-r7.jar` | Duplicate TaCZ jar (keeping newest tacz-neoforge-1.21.1-1.2.0-hotfix2.jar) |

## 3. Borderline Mods Reviewed & Kept

| Jar | Notes |
|---|---|
| `lever-drugster-1.8.8.jar` | Not a drug mod — Modrinth desc: 'reworks create/design n decor/supplementaries stepped lever to be like aeronautics throttle lever' |
| `Luminous Beasts V1.2.8 - NeoForge 1.21.1.jar` | Fantasy/wildlife beasts expansion, not horror/zombie/gore/apocalypse |
| `Luminous Butterflies V1.2.1 - NeoForge 1.21.1.jar` | Adds 23 decorative butterflies |
| `Luminous Nether V1.3.4 - NeoForge 1.21.1.jar` | General Nether biomes/blocks/mobs expansion |
| `Luminous Overworld V1.5.52 -NeoForge 1.21.1.jar` | General Overworld biomes/blocks/mobs expansion |
| `nyfsspiders-neoforge-1.21.1-3.0.2.jar` | Realistic spider wall-climbing AI tweak (not horror/gore/zombie) |
| `darkerdepths-2.1.6.jar` | Underground biome expansion (not horror/gore/apocalypse) |
| `deeperdarker-neoforge-1.21.1-1.4.1.jar` | Deep Dark dimension expansion (fantasy/vanilla+) |
| `spartanshieldsunofficial-1.0.0-1.21.1.jar` | Medieval shields equipment mod |
| `spartan_weaponry_unofficial-1.2.4-1.21.1.jar` | Medieval weaponry equipment mod |
| `neoforge-dungeonsdelight-1.21.1-1.5.2.jar` | Farmer's Delight culinary addon (monster cooking) |

## 4. New NeoForge 26.4 `BUMP` Jars Downloaded (`_build/port-26-extra-bump/`)

| Filename | Input Jar | Version | Type | Sides (C/S) | SHA-512 Status |
|---|---|---|---|---|---|
| `baguettelib-26.4-NeoForge-2.0.8.jar` | `baguettelib-1.21.1-NeoForge-2.0.7.jar` | `2.0.8` | `release` | `unsupported/required` | `downloaded_verified` |
| `forgeendertech-26.4.0.0-neoforge-build.0094.jar` | `ForgeEndertech-1.21.1-12.1.6.1-NeoForge-build.1501.jar` | `26.4.0.0` | `release` | `optional/required` | `downloaded_verified` |
| `lios_seafaring_dungeons-0.0.8.jar` | `lios_seafaring_dungeons-0.0.8.jar` | `0.0.8` | `release` | `unsupported/required` | `downloaded_verified` |
| `lmft-1.1.2+26.1.2.jar` | `lmft-1.1.1+1.21.9-neoforge.jar` | `1.1.2+26.x` | `release` | `unsupported/required` | `downloaded_verified` |
| `pipez-neoforge-1.2.33+26.4.jar` | `pipez-neoforge-1.21.1-1.2.31.jar` | `neoforge-1.2.33+26.4` | `beta` | `required/required` | `downloaded_verified` |
| `skinrestorer-2.11.1+26.4-neoforge.jar` | `skinrestorer-2.11.1-1.21-neoforge.jar` | `2.11.1+26.4-neoforge` | `release` | `unsupported/required` | `downloaded_verified` |

## 5. Port Queue Summary by Category

| Category | Count |
|---|---|
| `food_delight` | 50 |
| `library` | 41 |
| `tech` | 40 |
| `create` | 39 |
| `ae2` | 30 |
| `worldgen_structures` | 27 |
| `building_decor` | 21 |
| `qol_ui` | 19 |
| `misc` | 18 |
| `biomes_dimensions` | 18 |
| `combat_weapons` | 15 |
| `performance` | 12 |
| `mekanism` | 12 |
| `vehicles` | 8 |
| `storage` | 3 |

## 6. Already in 26.4 (80)

| Input Jar | Existing 26.4 Jar | Source |
|---|---|---|
| `almostunified-neoforge-1.21.1-1.4.2.jar` | `almostunified-neoforge-26.4-0.0.0.jar` | `port` |
| `AmbientSounds_NEOFORGE_v6.3.12_mc1.21.1.jar` | `AmbientSounds_NEOFORGE_v6.3.12_mc26.4.jar` | `bump` |
| `appleskin-neoforge-mc1.21-3.0.9.jar` | `appleskin-neoforge-mc26.4-3.0.10.jar` | `port` |
| `appliedenergistics2-19.2.20.jar` | `appliedenergistics2-26.4.0-homebaked.jar` | `port` |
| `architectury-13.0.12-neoforge.jar` | `architectury-neoforge-23.2.3.jar` | `bump` |
| `athena-neoforge-1.21.1-4.0.6.jar` | `athena-4.9.0.jar` | `bump` |
| `Atlas-Lib-1.21.0-1.1.14.jar` | `Atlas-Lib-26.4-1.1.14.jar` | `port` |
| `attributefix-neoforge-1.21.1-21.1.3.jar` | `AttributeFix-neoforge-MC26.4-26.4.0.0.jar` | `port` |
| `BadOptimizations-3.0.1-1.20.6-1.21.8.jar` | `BadOptimizations-3.0.2-26.1-4.jar` | `bump` |
| `balm-neoforge-1.21.1-21.0.68.jar` | `balm-neoforge-26.4-26.4.0.3.jar` | `bump` |
| `BiomesOPlenty-neoforge-1.21.1-21.1.0.14.jar` | `BiomesOPlenty-neoforge-26.4-26.3.0.0.31.jar` | `bump` |
| `bookshelf-neoforge-1.21.1-21.1.81.jar` | `Bookshelf-neoforge-MC26.4-26.4.0.0.jar` | `port` |
| `charmofundying-neoforge-9.1.0+1.21.1.jar` | `charmofundying-neoforge-9.1.0+26.4.jar` | `port` |
| `chat_heads-0.15.7-neoforge-1.21.jar` | `chat_heads-1.3.4-neoforge-26.4.jar` | `bump` |
| `Chunky-NeoForge-1.4.23.jar` | `Chunky-NeoForge-1.5.120.jar` | `bump` |
| `cloth-config-15.0.140-neoforge.jar` | `cloth-config-neoforge-26.4.173.jar` | `bump` |
| `Clumps-neoforge-1.21.1-19.0.0.1.jar` | `Clumps-neoforge-26.4-26.4.1.jar` | `bump` |
| `collective-1.21.1-8.39.jar` | `collective-26.4.0-8.98.jar` | `bump` |
| `connectedglass-1.1.14-neoforge-mc1.21.jar` | `connectedglass-1.1.14-neoforge-mc26.4.jar` | `bump` |
| `ConstructionSticks-1.21.1-1.5.1.jar` | `ConstructionSticks-26.4-6.0.0.jar` | `bump` |
| `Controlling-neoforge-1.21.1-19.0.7.jar` | `Controlling-neoforge-26.4-26.4.3.jar` | `bump` |
| `CrashAssistant-neoforge-1.20.6-1.21.4-1.11.12.jar` | `CrashAssistant-neoforge-26.4-1.11.15.jar` | `bump` |
| `CreativeCore_NEOFORGE_v2.13.58_mc1.21.1.jar` | `CreativeCore_NEOFORGE_v2.14.26_mc26.4.jar` | `bump` |
| `curios-neoforge-9.6.1-1.21.1.jar` | `curios-neoforge-18.0.0-beta.2+26.4.jar` | `bump` |
| `dungeons-and-taverns-v4.4.4 [NeoForge].jar` | `dungeons-and-taverns-6.2.0.jar` | `bump` |
| `enchdesc-neoforge-1.21.1-21.1.11.jar` | `EnchantmentDescriptions-neoforge-MC26.4-26.4.0.0.jar` | `port` |
| `entityculling-neoforge-1.12.3-mc1.21.1.jar` | `entityculling-neoforge-1.12.3-mc26.4.jar` | `bump` |
| `entity_model_features-3.3.16-1.21-neoforge.jar` | `entity_model_features-3.3.16-26.4-neoforge.jar` | `bump` |
| `entity_texture_features-7.2.9-1.21-neoforge.jar` | `entity_texture_features-7.2.9-26.4-neoforge.jar` | `bump` |
| `ferritecore-7.0.3-neoforge.jar` | `ferritecore-9.0.0-neoforge.jar` | `bump` |
| `ftb-library-neoforge-2101.1.41.jar` | `ftb-library-neoforge-26.4.0.1.jar` | `port` |
| `ftb-teams-neoforge-2101.1.12.jar` | `ftb-teams-neoforge-26.4.0.5.jar` | `port` |
| `fusion-1.3.17-neoforge-mc1.21.1.jar` | `fusion-1.3.17-neoforge-mc26.4.jar` | `bump` |
| `fzzy_config-0.7.7+fix1+1.21+neoforge.jar` | `fzzy_config-0.7.7+26.4+neoforge.jar` | `bump` |
| `geckolib-neoforge-1.21.1-4.9.6.jar` | `geckolib-neoforge-26.4-5.6-alpha-1.jar` | `bump` |
| `GlitchCore-neoforge-1.21.1-2.1.0.2.jar` | `GlitchCore-neoforge-26.4-26.3.0.0.6.jar` | `bump` |
| `gravestone-neoforge-1.21.1-1.0.40.jar` | `gravestone-neoforge-1.0.42+26.4.jar` | `bump` |
| `guideme-21.1.22.jar` | `guideme-26.4.1-alpha.jar` | `bump` |
| `ImmediatelyFast-NeoForge-1.6.15+1.21.1.jar` | `ImmediatelyFast-NeoForge-1.18.0+26.4.jar` | `bump` |
| `Jade-1.21.1-NeoForge-15.10.6.jar` | `Jade-mc26.4-NeoForge-26.4.1.jar` | `bump` |
| `jamlib-neoforge-1.3.6+1.21.1.jar` | `jamlib-neoforge-2.3.3-26.4.x.jar` | `bump` |
| `jei-1.21.1-neoforge-19.76.1.484.jar` | `jei-26.4-neoforge-32.4.0.8.jar` | `bump` |
| `kleeslabs-neoforge-1.21.1-21.1.11.jar` | `kleeslabs-neoforge-26.4-26.4.0.1.jar` | `bump` |
| `kotlinforforge-5.13.0-all.jar` | `kotlinforforge-6.6.0-all.jar` | `bump` |
| `lithium-neoforge-0.15.4+mc1.21.1.jar` | `lithium-neoforge-0.27.0+mc26.4.jar` | `bump` |
| `lootr-neoforge-1.21.1-1.11.38.127.jar` | `lootr-neoforge-26.4-1.26.43.126.jar` | `bump` |
| `Mekanism-1.21.1-10.7.19.85.jar` | `Mekanism-26.4-10.8.0.homebaked.jar` | `port` |
| `MekanismAdditions-1.21.1-10.7.19.85.jar` | `MekanismAdditions-26.4-10.8.0.homebaked.jar` | `port` |
| `MekanismGenerators-1.21.1-10.7.19.85.jar` | `MekanismGenerators-26.4-10.8.0.homebaked.jar` | `port` |
| `MekanismTools-1.21.1-10.7.19.85.jar` | `MekanismTools-26.4-10.8.0.homebaked.jar` | `port` |
| `mezz_config-1.21.1-neoforge-0.7.3-standalone.jar` | `mezz_config-26.4-neoforge-0.7.4-standalone.jar` | `bump` |
| `MoogsStructureLib-neoforge-1.21.1-4.1.1.jar` | `MoogsStructureLib-neoforge-26.4-4.1.1.jar` | `bump` |
| `MoogsVoyagerStructures-universal-1.21-5.2.1.jar` | `MoogsVoyagerStructures-universal-1.21-5.2.1.jar` | `bump` |
| `MouseTweaks-neoforge-mc1.21-2.26.1.jar` | `MouseTweaks-neoforge-mc26.4-2.32.jar` | `bump` |
| `noisium-neoforge-2.7.0+mc1.21-1.21.1.jar` | `noisium-neoforge-26.4-2.8.5+mc26.4-neoforge.jar` | `port` |
| `notenoughanimations-neoforge-1.12.8-mc1.21.1.jar` | `notenoughanimations-neoforge-1.12.8-mc26.4.jar` | `bump` |
| `packetfixer-3.3.1-1.20.5-1.21.X-merged.jar` | `PacketFixer-neoforge-3.3.7.jar` | `bump` |
| `player-animation-lib-forge-2.0.4+1.21.1.jar` | `player-animation-lib-neoforge-26.4-2.0.2+mc26.4-neoforge.jar` | `port` |
| `prickle-neoforge-1.21.1-21.1.11.jar` | `PrickleMC-neoforge-MC26.4-26.4.0.1.jar` | `bump` |
| `puzzleslib-v21.1.66-mc1.21.1+neoforge.jar` | `puzzleslib-v26.4.1-mc26.4.x+neoforge.jar` | `port` |
| `rechiseled-1.2.6-neoforge-mc1.21.jar` | `rechiseled-1.3.0-neoforge-mc26.4.jar` | `bump` |
| `resourcefulconfig-neoforge-1.21-3.0.11.jar` | `ResourcefulConfig-7.0.0.jar` | `bump` |
| `resourcefullib-neoforge-1.21-3.0.12.jar` | `ResourcefulLib-7.0.0.jar` | `bump` |
| `rightclickharvest-neoforge-4.7.2-1.21.1.jar` | `rightclickharvest-neoforge-4.7.2-26.4.x.jar` | `bump` |
| `Searchables-neoforge-1.21.1-1.0.2.jar` | `Searchables-neoforge-26.4-1.0.1.jar` | `bump` |
| `SereneSeasons-neoforge-1.21.1-10.1.0.3.jar` | `SereneSeasons-neoforge-26.4-26.1.2.0.13.jar` | `bump` |
| `skinlayers3d-neoforge-1.12.0-mc1.21.1.jar` | `skinlayers3d-neoforge-1.12.0-mc26.4.jar` | `bump` |
| `sodium-neoforge-0.8.15-mc1.21.1.jar` | `sodium-neoforge-0.9.4+mc26.4.jar` | `bump` |
| `sound-physics-remastered-neoforge-1.21.1-1.5.5.jar` | `sound-physics-remastered-neoforge-1.5.4+26.4.jar` | `bump` |
| `spark-1.10.124-neoforge.jar` | `spark-1.10.201-neoforge.jar` | `bump` |
| `supermartijn642configlib-1.1.8-neoforge-mc1.21.jar` | `supermartijn642configlib-1.1.8-neoforge-mc26.4.jar` | `bump` |
| `supermartijn642corelib-1.1.27-neoforge-mc1.21.jar` | `supermartijn642corelib-1.1.28-neoforge-mc26.4.jar` | `bump` |
| `TerraBlender-neoforge-1.21.1-4.1.0.8.jar` | `TerraBlender-neoforge-26.4-26.3.0.0.10.jar` | `bump` |
| `trashcans-1.1.2-neoforge-mc1.21.jar` | `trashcans-1.1.2-neoforge-mc26.4.jar` | `bump` |
| `trashslot-neoforge-1.21.1-21.1.11.jar` | `trashslot-neoforge-26.4-26.4.0.1.jar` | `bump` |
| `voicechat-neoforge-1.21.1-2.6.22.jar` | `voicechat-neoforge-2.6.28+26.4.jar` | `bump` |
| `waystones-neoforge-1.21.1-21.1.48.jar` | `waystones-neoforge-26.4-26.4.0.1.jar` | `bump` |
| `xaerominimap-neoforge-1.21.1-26.6.0.jar` | `xaerominimap-neoforge-26.4-26.6.5.jar` | `bump` |
| `xaeroworldmap-neoforge-1.21.1-1.47.0.jar` | `xaeroworldmap-neoforge-26.4-1.47.6.jar` | `bump` |
| `yet_another_config_lib_v3-3.8.2+1.21.1-neoforge.jar` | `yet_another_config_lib_v3-3.9.12+26.4-neoforge.jar` | `bump` |

## 7. Port Queue Detail (353)

| Category | Slug | Input Jar | Latest MC | GitHub / Source |
|---|---|---|---|---|
| `building_decor` | `security-craft` | `[1.21.1] SecurityCraft v1.10.2.1.jar` | `26.3` | [source](https://github.com/Geforce132/SecurityCraft) |
| `food_delight` | `trailandtales-delight` | `[1.3support]trailandtales_delight-2.40.jar` | `—` | — |
| `library` | `addonslib` | `addonslib-neoforge-1.21.1-1.14.jar` | `26.3` | [source](https://github.com/Samlegamer/AddonsLib) |
| `misc` | `adlods` | `AdLods-1.21.1-9.1.7.1-NeoForge-build.1480.jar` | `—` | — |
| `tech` | `advancedperipherals` | `AdvancedPeripherals-1.21.1-0.7.62b.jar` | `1.21.1` | [source](https://github.com/Seniorendi/AdvancedPeripherals) |
| `ae2` | `ae2-draconic-fusion-autocrafter` | `ae2-draconic-fusion-autocrafter-neoforge-mc1.21.1-0.1.7.jar` | `—` | — |
| `ae2` | `ae2things` | `AE2-Things-1.4.2-beta.jar` | `1.20.1` | [source](https://github.com/ProjectET/AE2Things) |
| `ae2` | `ae2ct` | `ae2ct-1.21.1-1.1.1.jar` | `—` | — |
| `ae2` | `ae2extras` | `ae2extras-neoforge-1.21.1-0.jar` | `—` | — |
| `ae2` | `ae2growth` | `AE2Growth Neo1.21.1 2.3.0.jar` | `—` | — |
| `ae2` | `ae2importexportcard` | `ae2importexportcard-1.21.1-1.9.1.jar` | `—` | — |
| `ae2` | `ae2jeiintegration` | `ae2jeiintegration-1.2.1.jar` | `—` | — |
| `ae2` | `ae2lt-packaged-pattern-provider` | `ae2lt-2.1.5.jar` | `1.21.1` | [source](https://github.com/MOAKIEE/AE2LT-Packaged-Pattern-Provider) |
| `ae2` | `ae2megathings` | `AE2MEGAThings-1.21.1-2.0.4.jar` | `—` | — |
| `ae2` | `ae2networkanalyzer` | `AE2NetworkAnalyzer-1.21-2.1.6-neoforge.jar` | `—` | — |
| `ae2` | `ae2qolrecipes` | `ae2qolrecipes-neoforge-1.21.x-1.3.0.jar` | `—` | — |
| `ae2` | `ae2wtlib-wireless-pickblock` | `ae2wtlib-19.5.1.jar` | `1.20.4` | [source](https://github.com/ELLIOTTCABLE/ae2wtlib-wireless-pickblock) |
| `ae2` | `aeinfinitybooster` | `aeinfinitybooster-neoforge-2.1.2-mc1.21.1.jar` | `26.3` | [source](https://github.com/hexeption/aeinfinitybooster) |
| `create` | `aeronautics-joystick3-0` | `aeronautics_joystick3.0-1.21.1.jar` | `—` | — |
| `create` | `create-aeroworks` | `aeroworks-1.5.0.jar` | `1.21.1` | — |
| `biomes_dimensions` | `aether` | `aether-1.21.1-1.5.10-neoforge.jar` | `b1.7.3` | [source](https://github.com/The-Aether-Team/The-Aether) |
| `biomes_dimensions` | `aethervillages` | `AetherVillages-1.21.1-1.0.8-neoforge.jar` | `—` | — |
| `performance` | `ai-improvements` | `AI-Improvements-1.21-0.5.3.jar` | `26.3` | [source](https://github.com/BuiltBrokenModding/AI-Improvements) |
| `misc` | `aipatternforge` | `aipatternforge-1.3.3.jar` | `—` | — |
| `biomes_dimensions` | `alexscavesneo` | `alexscaves-2.0.4.jar` | `1.21.1` | [source](https://git.tysontheember.dev/TysonTheEmber/AlexsCavesNeo/) |
| `food_delight` | `alexsdelight` | `alexsdelight-1.6.jar` | `—` | — |
| `worldgen_structures` | `alexsmobsneo` | `alexsmobs-1.22.10.jar` | `1.21.1` | [source](https://git.tysontheember.dev/TysonTheEmber/AlexsMobsNeo) |
| `performance` | `alltheleaks` | `alltheleaks-1.1.16-1.21.1-neoforge.jar` | `—` | — |
| `performance` | `alternate-current` | `alternate_current-mc1.21-1.9.0.jar` | `b1.8.1` | [source](https://github.com/SpaceWalkerRS/alternate-current) |
| `building_decor` | `amendments` | `amendments-1.21-2.3.6-neoforge.jar` | `26.1.2` | — |
| `library` | `anvilcore` | `anvilcore-10.1 Release-neoforge-1.21.1.jar` | `26.2-snapshot-1` | — |
| `ae2` | `applied-experienced` | `applied-experienced-1.21.1-1.4.0-build-15.jar` | `26.1.2` | [source](https://github.com/alec016/Applied-Experienced) |
| `ae2` | `applied-generators` | `applied-generators-0.3.1-1.21.1.jar` | `26.1.2` | [source](https://github.com/sapporo1101/AppliedGenerators) |
| `ae2` | `applied-mekanistics` | `Applied-Mekanistics-1.6.3.jar` | `1.21.1` | [source](https://github.com/AppliedEnergistics/Applied-Mekanistics) |
| `ae2` | `tacz-applied-ammo-box` | `applied_ammo_box-1.21.1-1.2.4.jar` | `1.21.1` | [source](https://github.com/nanaios-modding/Applied-Ammo-Box) |
| `ae2` | `applied-extended-crafting` | `applied_extended_crafting-1.2.0.jar` | `26.1.2` | [source](https://github.com/GaLicn/Applied-Extended-Crafting) |
| `ae2` | `appliedcreate` | `appliedcreate-1.21.1-1.1.8.jar` | `—` | — |
| `ae2` | `appliedflux` | `AppliedFlux-1.21-2.2.0-neoforge.jar` | `—` | — |
| `ae2` | `appliedsoul` | `appliedsoul-1.21.1-2.2.0.jar` | `—` | — |
| `ae2` | `appliedsticks` | `appliedsticks-1.21.1-1.2.1.jar` | `—` | — |
| `ae2` | `applied-tacz` | `AppliedTaCZ-1.21.1-19.1.0.jar` | `1.21.1` | [source](https://github.com/mc-myo-s-mod/AppliedTacz) |
| `food_delight` | `aquaculture` | `Aquaculture-1.21.1-2.7.22.jar` | `26.3` | [source](https://github.com/TeamMetallurgy/Aquaculture) |
| `food_delight` | `aquaculturedelight` | `aquaculturedelight-1.2.0-neoforge-1.21.1.jar` | `—` | — |
| `library` | `aquariuslibs` | `aquariuslibs-1.2.0-neoforge-1.21.1-21.1.217.jar` | `—` | — |
| `worldgen_structures` | `artifacts` | `artifacts-neoforge-13.2.5.jar` | `26.1.2` | [source](https://github.com/ochotonida/artifacts) |
| `tech` | `atmosphericwatergenerator` | `atmosphericwatergenerator-1.0.12-neoforge-1.21.1.jar` | `—` | — |
| `qol_ui` | `attributification` | `attributification-neoforge-2.1.2-1.21.1.jar` | `26.3` | [source](https://github.com/kcorp12/attributification) |
| `food_delight` | `autochefsdelight` | `AutochefsDelight-1.21.1-NeoForge-2.0.3.jar` | `—` | — |
| `library` | `awcapi` | `awcapi-neoforge-1.21.1-1.0.3.jar` | `—` | — |
| `library` | `azimuth-api` | `azimuth-1.4.10.jar` | `1.21.1` | — |
| `food_delight` | `barbequesdelight` | `barbequesdelight-1.3.0.jar` | `—` | — |
| `library` | `bblcore` | `bblcore-1.21-1.3.21.jar` | `—` | — |
| `food_delight` | `beginnersdelight` | `beginnersdelight-0.8.1+1.21.1-neoforge.jar` | `—` | — |
| `library` | `berezka-api` | `berezka_api-1.2.9.5-fix-neoforge-1.21.1.jar` | `—` | — |
| `food_delight` | `berries-and-cherries` | `berries_and_cherries-1.1-neoforge-1.21.1.jar` | `1.21.4` | — |
| `qol_ui` | `betteradvancements` | `BetterAdvancements-NeoForge-1.21.1-0.4.3.21.jar` | `—` | — |
| `qol_ui` | `betterf3` | `BetterF3-11.0.3-NeoForge-1.21.1.jar` | `26.3` | [source](https://github.com/TreyRuffy/BetterF3) |
| `qol_ui` | `betterthirdperson` | `BetterThirdPerson-neoforge-1.9.0.jar` | `—` | — |
| `create` | `create-bits-n-bobs` | `bits_n_bobs-2.3.5.jar` | `1.21.1` | [source](https://github.com/Industrialists-Of-Create/Create-Bits-n-Bobs) |
| `library` | `blockui` | `blockui-1.0.209-1.21.1.jar` | `—` | — |
| `library` | `blueprint` | `blueprint-1.21.1-8.2.2.jar` | `1.21.1` | [source](https://github.com/team-abnormals/blueprint) |
| `food_delight` | `botanypots-dp` | `botanypots-neoforge-1.21.1-21.1.44.jar` | `26.3` | — |
| `food_delight` | `botanypotsmystical` | `botanypotsmystical-neoforge-1.21.1-21.1.12.jar` | `—` | — |
| `food_delight` | `botanypotstiers` | `botanypotstiers-neoforge-1.21.1-7.0.11.jar` | `—` | — |
| `food_delight` | `botanytrees` | `botanytrees-neoforge-1.21.1-21.1.7.jar` | `—` | — |
| `tech` | `brandonscore` | `BrandonsCore-1.21.1-3.2.1.309.jar` | `—` | — |
| `misc` | `brewinandchewin` | `BrewinAndChewin-neoforge-4.5.0+1.21.1.jar` | `—` | — |
| `tech` | `buildinggadgets2` | `buildinggadgets2-21.1.1.jar` | `—` | — |
| `library` | `caelus` | `caelus-neoforge-7.0.1+1.21.1.jar` | `1.21.5` | [source](https://github.com/TheIllusiveC4/Caelus) |
| `misc` | `camw` | `camw-NEOFORGE-1.0.1-1.21.1.jar` | `—` | — |
| `vehicles` | `serverside-carryon` | `carryon-neoforge-1.21.1-2.2.6.13.jar` | `26.3` | — |
| `food_delight` | `casualnessdelight` | `casualnessdelight-0.6.jar` | `—` | — |
| `food_delight` | `chefsdelight` | `chefsdelight-1.0.6.jar` | `—` | — |
| `library` | `citadel` | `citadel-2.7.1-1.21.1.jar` | `1.21.9` | [source](https://github.com/Alex-the-666/Citadel) |
| `misc` | `cms` | `cms-neoforge-1.2.0.jar` | `1.21.9` | [source](https://github.com/Voxxin/colour-my-servers) |
| `library` | `codechickenlib-unofficial` | `CodeChickenLib-1.21.1-4.6.1.529.jar` | `1.7.10` | [source](https://github.com/GTNewHorizons/CodeChickenLib) |
| `food_delight` | `coffee-delight` | `coffee_delight-1.4.1.jar` | `1.21.1` | [source](https://github.com/AmarokIce/CoffeeDelight/) |
| `tech` | `compactmachinespor` | `compactmachines-neoforge-7.0.81.jar` | `1.21.1` | [source](https://github.com/link-fgfgui/CompactMachinesPOR) |
| `mekanism` | `compactmekanismmachinesplus` | `compactmekanismmachinesplus-0.4.0.jar` | `—` | — |
| `library` | `configurable` | `configurable-3.5.3+1.21.1-neoforge.jar` | `26.3` | [source](https://github.com/Bawnorton/Configurable) |
| `performance` | `quasi-crafter-connectivity` | `connectivity-1.21.1-7.7.jar` | `23w42a` | [source](https://github.com/sschr15/quasi-crafter-connectivity) |
| `qol_ui` | `consolefilter` | `ConsoleFilter-1.21.1-4.0.0-neoforge.jar` | `26.2` | [source](https://github.com/Sattik-Tarafder/ConsoleFilter) |
| `library` | `corgilib` | `Corgilib-NeoForge-1.21.1-5.0.0.10.jar` | `1.21.9` | [source](https://github.com/CorgiTaco/CorgiLib) |
| `food_delight` | `corn-delight` | `corn_delight-1.2.10-1.21.1.jar` | `1.21.1` | [source](https://github.com/0999312/Corn-Delight) |
| `library` | `coroutil` | `coroutil-neoforge-1.21.0-1.3.9.jar` | `26.2` | — |
| `create` | `cr-aero-structures` | `cr_aero_structures.jar` | `—` | — |
| `food_delight` | `cratedelight` | `cratedelight-26.07.01-1.21-neoforge.jar` | `—` | — |
| `create` | `create` | `create-1.21.1-6.0.10.jar` | `1.21.1` | [source](https://github.com/Creators-of-Create/Create) |
| `create` | `create-aeronautics-bundled` | `create-aeronautics-bundled-1.21.1-1.3.3.jar` | `—` | — |
| `create` | `create-new-age` | `create-new-age-1.2.0+neoforge-mc1.21.1.jar` | `1.21.1` | [source](https://gitlab.com/antarcticgardens/create-new-age) |
| `create` | `create-otbwg-compat` | `create-otbwg-compat-1.0.jar` | `—` | — |
| `create` | `create-structures-arise` | `Create-Structures-Arise-1.21.1-NeoForge-176.49.50.jar` | `1.21.1` | [source](https://github.com/SmartStreamLabs/Create--Structures-Arise) |
| `ae2` | `create-ae2recipes` | `create_ae2recipes-0.2.1+1.21.1.jar` | `—` | — |
| `create` | `create-chocolate-fountain` | `create_chocolate-3.6.0-1.21.1.jar` | `1.21.1` | [source](https://github.com/flaulox/CreateChocolateFountain) |
| `create` | `create-chocolate-fountain` | `create_chocolate_fountain-1.21.1-1.1.0.jar` | `1.21.1` | [source](https://github.com/flaulox/CreateChocolateFountain) |
| `create` | `create-easy-structures` | `create_easy_structures-0.2a-neoforge-1.21.1.jar` | `1.21.1` | — |
| `create` | `create-energy-meter` | `Create_Energy_Meter_0.1.0.jar` | `—` | — |
| `create` | `create-ice-creams` | `create_ice_creams-1.51.jar` | `—` | — |
| `mekanism` | `create-mekanism-compat` | `create_mekanism_compat-0.1.21.jar` | `—` | — |
| `create` | `create-new-age-accumulators` | `create_new_age_accumulators-1.7.0-neoforge-1.21.1.jar` | `—` | — |
| `create` | `create-pillagers-arise` | `create_pillagers_arise NeoForge 1.21.1-132.36.jar` | `—` | — |
| `create` | `create-polymer` | `create_polymer-1.0.3-neoforge-1.21.1.jar` | `1.21.1` | — |
| `create` | `create-quarry` | `create_quarry-1.1.0.jar` | `1.21.1` | — |
| `create` | `create-real-water-wheel` | `create_real_water_wheel-1.2-neoforge-1.21.1.jar` | `—` | — |
| `create` | `create-rustic-structures` | `create_rustic_structures-1.0.1-neoforge-1.21.1.jar` | `1.21.1` | — |
| `create` | `create-simulated-thrusters` | `create_simulated_thrusters-1.21.1-NeoForge-1.1.1.jar` | `1.21.1` | — |
| `create` | `create-sophback-compat` | `create_sophback_compat-1.0.jar` | `—` | — |
| `create` | `create-structures-overhaul` | `create_structures_overhaul-1.4.0-neoforge-1.21.1.jar` | `1.21.1` | [source](https://github.com/denmoth/create_structures_overhaul) |
| `create` | `createaddition` | `createaddition-1.7.2.jar` | `1.21.1` | [source](https://github.com/mrh0/createaddition) |
| `create` | `createatomic` | `createatomic-1.3.2.jar` | `1.21.1` | [source](https://github.com/mrh0/createatomic) |
| `create` | `createdeco` | `createdeco-2.1.3.jar` | `—` | — |
| `create` | `createjeicompat` | `createjeicompat-1.0.3.jar` | `—` | — |
| `create` | `createmechanicalcompanion` | `createmechanicalcompanion-1.9-neoforge-1.21.1.jar` | `—` | — |
| `create` | `createnewbeg` | `createnewbeg-0.1.0-1.21.1.jar` | `—` | — |
| `create` | `createoplenty` | `CreateOPlenty-NeoForge-Create+6.0.7-3.0.jar` | `1.21.1` | [source](https://github.com/MehdiNoui/CreateOPlenty) |
| `create` | `createoritechcompat` | `createoritechcompat-1.20.1-1.0.jar` | `—` | — |
| `create` | `createpackage` | `createpackage-1.0.0.jar` | `—` | — |
| `misc` | `creatingspace` | `creatingspace-1.21.1-1.7.23.jar` | `—` | — |
| `worldgen_structures` | `soulified-creeperoverhaul` | `CreeperOverhaul-neoforge-1.21.1-4.0.6.jar` | `1.21.10` | — |
| `library` | `cucumber` | `Cucumber-1.21.1-8.0.16.jar` | `26.1.2` | [source](https://github.com/BlakeBr0/Cucumber) |
| `food_delight` | `cuisinedelight` | `cuisinedelight-1.2.11.jar` | `—` | — |
| `food_delight` | `culturaldelights` | `culturaldelights-1.21.1-0.19.8.jar` | `—` | — |
| `library` | `bta-cupboards` | `cupboard-1.21.1-4.2.jar` | `b1.7.3` | [source](https://github.com/gungun974/BTA-Cupboards) |
| `combat_weapons` | `curios-for-ammo-box` | `curios_for_ammo_box-1.21.1-1.2.1.jar` | `1.21.1` | [source](https://github.com/nanaios-modding/curios_for_ammo_box) |
| `qol_ui` | `customplayermodels` | `CustomPlayerModels-1.21-0.6.28a.jar` | `—` | — |
| `biomes_dimensions` | `darkerdepths` | `darkerdepths-2.1.6.jar` | `—` | — |
| `biomes_dimensions` | `deeperdarker` | `deeperdarker-neoforge-1.21.1-1.4.1.jar` | `1.21.2` | [source](https://github.com/KyaniteMods/DeeperAndDarker) |
| `food_delight` | `delightlib` | `delightlib-26.05.18-1.21-neoforge.jar` | `—` | — |
| `building_decor` | `diagonalfences` | `DiagonalFences-v21.1.1-1.21.1-NeoForge.jar` | `—` | — |
| `food_delight` | `displaydelightjs` | `displaydelight-1.7.0.jar` | `1.21.1` | [source](https://github.com/nanhuajiaren/DisplayDelightJS) |
| `building_decor` | `domum-ornamentum` | `domum-ornamentum-1.0.231-main.jar` | `—` | — |
| `tech` | `draconic-evolution` | `Draconic-Evolution-1.21.1-3.1.4.633.jar` | `1.7.10` | [source](https://github.com/Draconic-Inc/Draconic-Evolution) |
| `food_delight` | `dumplingsdelightrewrapped` | `DumplingsDelightRewrapped-1.21.1-1.4.1.jar` | `—` | — |
| `worldgen_structures` | `dungeonsarisesevenseas` | `DungeonsAriseSevenSeas-1.21.x-1.0.4-neoforge.jar` | `—` | — |
| `food_delight` | `eggdelight` | `EggDelight-v1.2-1.21.1.jar` | `—` | — |
| `create` | `electroenergetics` | `electroenergetics-1.21.1-1.1.4.jar` | `—` | — |
| `combat_weapons` | `elite-x-quality-guns` | `Elite X Quality Guns NeoForge v6.1 - 1.21.1 Hotfix.jar` | `26.3` | — |
| `misc` | `elytraslot` | `elytraslot-neoforge-9.0.2+1.21.1.jar` | `26.2` | — |
| `food_delight` | `endersdelight` | `endersdelight-1.3.1.jar` | `—` | — |
| `food_delight` | `ends-delight` | `ends_delight-2.6.1+neoforge.1.21.1.jar` | `1.21.1` | [source](https://github.com/FoggyHillside/End-s-Delight) |
| `food_delight` | `engineers-delight` | `engineers_delight-neoforge-1.21.1-2.0.1.jar` | `1.21.4` | — |
| `misc` | `evowaifucompanions` | `EvoWaifuCompanions-1.21.1-1.9.11.jar` | `—` | — |
| `food_delight` | `expandeddelight` | `expandeddelight-0.1.4.jar` | `—` | — |
| `library` | `experiencelib` | `experiencelib-1.21.1-1.2.1.jar` | `26.1.2` | [source](https://github.com/alec016/experiencelib) |
| `qol_ui` | `explorerscompass` | `ExplorersCompass-1.21.1-3.4.0-neoforge.jar` | `—` | — |
| `ae2` | `extendedae-plus` | `ExtendedAE-1.21-2.2.44-neoforge.jar` | `26.1.2` | [source](https://github.com/GaLicn/ExtendedAE_Plus) |
| `tech` | `extendedcrafting` | `ExtendedCrafting-1.21.1-7.0.9.jar` | `1.21.1` | — |
| `food_delight` | `extradelight` | `extradelight-2.7.2.jar` | `1.21.1` | [source](https://github.com/Lance5057/ExtraDelight) |
| `tech` | `extremereactors2` | `ExtremeReactors2-1.21.1-2.4.28.jar` | `—` | — |
| `create` | `extremereactors2-createcompat` | `ExtremeReactors2-CreateCompat-1.21.1-1.0.4.jar` | `—` | — |
| `misc` | `fallingleaves` | `fallingleaves-1.21.1-2.6.0.jar` | `26.4` | [source](https://github.com/Fourmisain/fallingleaves) |
| `biomes_dimensions` | `farmers-cutting-biomes-o-plenty` | `farmers-cutting-biomes-o-plenty-2.0.0-1.21.jar` | `1.21.9` | [source](https://github.com/Joshcraft2002/farmers-cutting/tree/main/biomesoplenty) |
| `biomes_dimensions` | `farmers-cutting-oh-the-biomes-weve-gone` | `farmers-cutting-oh-the-biomes-weve-gone-1.21.1-2.1-neoforge.jar` | `1.21.8` | [source](https://github.com/Joshcraft2002/farmers-cutting/tree/main/biomeswevegone) |
| `misc` | `farmers-sandwiches` | `farmers_sandwiches-0.1.2-neoforge-1.21.1.jar` | `—` | — |
| `food_delight` | `farmersdelight-notreepunching-pot` | `FarmersDelight-1.21.1-1.3.4.jar` | `1.20.1` | [source](https://github.com/Joshcraft2002/farmersdelight-notreepunching-pot) |
| `misc` | `farmerspizzeria` | `farmerspizzeria-1.3.0-neoforge-1.21.1.jar` | `—` | — |
| `worldgen_structures` | `farmersstructures` | `FarmersStructures-1.0.6-1.21.1_neoforge.jar` | `—` | — |
| `food_delight` | `festive-delight` | `festive_delight-2.0.0-neoforge-1.21.1.jar` | `1.21.1` | — |
| `performance` | `fism` | `fism+1.21.1-neoforge-1.0.5.jar` | `26.3` | [source](https://github.com/maDU59/FasterIrisShadowMapper) |
| `tech` | `fluidic-tanks` | `fluidic_tanks-1.1.1.jar` | `1.21.1` | — |
| `tech` | `fluxnetworks` | `FluxNetworks-1.21.1-8.0.0.jar` | `—` | — |
| `library` | `surveyor` | `framework-neoforge-1.21.1-0.13.11.jar` | `26.1.2` | [source](https://github.com/sisby-folk/surveyor) |
| `food_delight` | `fruitsdelight` | `fruitsdelight-1.2.14-2.jar` | `—` | — |
| `qol_ui` | `ftb-jei-extras` | `ftb-jei-extras-21.1.7.jar` | `—` | — |
| `qol_ui` | `ftb-quests-optimizer` | `ftb-quests-neoforge-2101.1.41.jar` | `1.21.1` | [source](https://github.com/bigenergy/ftb-quests-optimizer) |
| `qol_ui` | `ultimine-rewind` | `ftb-ultimine-neoforge-2101.1.16.jar` | `26.1.2` | [source](https://github.com/GaLicn/Ultimine-Rewind) |
| `food_delight` | `fungidelight` | `FungiDelight-1.21.1-1.3.jar` | `—` | — |
| `library` | `glodium` | `Glodium-1.21-2.2-neoforge.jar` | `26.1.2` | [source](https://github.com/GlodBlock/Glodium) |
| `worldgen_structures` | `goblintradersfood` | `goblintraders-neoforge-1.21.1-1.11.2.jar` | `1.21.1` | [source](https://github.com/shizotoaster/goblin-traders-food-config) |
| `performance` | `gpumemleakfix` | `gpumemleakfix-1.21-1.8.jar` | `—` | — |
| `library` | `gravestonecurioscompat` | `gravestonecurioscompat-1.21.1-NeoForge-4.2.1.jar` | `—` | — |
| `combat_weapons` | `gundb` | `gundb-2.2.3-hotfix-1.21.1.jar` | `—` | — |
| `food_delight` | `hearthandharvest` | `hearthandharvest-1.21.1-1.4.3.jar` | `—` | — |
| `tech` | `hostileneuralnetworks` | `HostileNeuralNetworks-1.21.1-6.6.0.jar` | `—` | — |
| `tech` | `hydrological` | `hydrol-1.21.1-1.3.2.jar` | `1.21.11` | [source](https://github.com/Apothicon02/Hydrological) |
| `library` | `hzlib` | `hzlib-neoforge-1.21.1-1.0.0.jar` | `1.21.1` | [source](https://github.com/heria-zone/hzlib) |
| `ae2` | `iaie` | `iaie-1.2-1.21.1.jar` | `—` | — |
| `tech` | `immersive-energistics` | `Immersive-Energistics-1.1.0-beta.jar` | `1.21.1` | — |
| `vehicles` | `immersive-vehicles` | `Immersive-Vehicles-1.21.1-25.0.0.jar` | `26.1.2` | — |
| `vehicles` | `immersive-aircraft` | `immersive_aircraft-neoforge-1.7.0+1.21.1.jar` | `26.2` | [source](https://github.com/Luke100000/ImmersiveAircraft) |
| `tech` | `immersive-machinery` | `immersive_machinery-0.2.3+1.21.1-neoforge.jar` | `26.2` | [source](https://github.com/Luke100000/ImmersiveMachinery) |
| `tech` | `immersive-mechanical` | `immersive_mechanical-2101.0.0-pre6-fix1.jar` | `—` | — |
| `tech` | `immersive-optimization` | `immersive_optimization-neoforge-1.21.1-0.2.0.jar` | `26.3` | [source](https://github.com/Luke100000/ImmersiveOptimization) |
| `food_delight` | `immersivecooking` | `immersivecooking-1.21.1-0.2.0-beta-10.jar` | `—` | — |
| `tech` | `immersiveengineering` | `ImmersiveEngineering-1.21.1-12.4.2-194.jar` | `1.21.1` | [source](https://github.com/BluSunrize/ImmersiveEngineering) |
| `tech` | `immersivepetroleum` | `ImmersivePetroleum-1.21.1-4.5.0-39.jar` | `1.21.1` | [source](https://github.com/TwistedGate/ImmersivePetroleum) |
| `tech` | `industrial-foregoing-souls` | `industrial-foregoing-souls-1.21.1-1.10.4.jar` | `26.1.2` | [source](https://github.com/InnovativeOnlineIndustries/Industrial-Foregoing-Souls) |
| `tech` | `industrialforegoing` | `industrialforegoing-1.21-3.6.40.jar` | `—` | — |
| `qol_ui` | `inventoryessentials` | `inventoryessentials-neoforge-1.21.1-21.1.20.jar` | `—` | — |
| `combat_weapons` | `jegn` | `jegn-1.8.5-neoforge1.21.1.jar` | `—` | — |
| `qol_ui` | `jeimultiblocks` | `jeimultiblocks-1.21.1-1.0.6.jar` | `—` | — |
| `combat_weapons` | `just-enough-tacz` | `just_enough_tacz-1.2.0.jar` | `—` | — |
| `misc` | `justenoughresources` | `JustEnoughResources-NeoForge-1.21.1-1.6.0.66.jar` | `—` | — |
| `combat_weapons` | `k-turrets` | `k_turrets-neoforge-1.21.1-4.0.16.jar` | `1.21.1` | — |
| `tech` | `generator` | `lava_generator-1.0.1-neoforge-1.21.1.jar` | `1.20.2` | [source](https://github.com/FuriaPaladins/Generator-Mod) |
| `performance` | `leaky` | `leaky-1.21-3.8.jar` | `—` | — |
| `combat_weapons` | `lr-tactical` | `LesRaisins-Tactical-Equipements-1.21.1-0.4.3.jar` | `1.21.1` | [source](https://github.com/LesRaisins-Studios/LesRaisins-Tactical-Equipements) |
| `food_delight` | `letsdo-vinery` | `letsdo-vinery-neoforge-1.5.6.jar` | `—` | — |
| `create` | `lever-drugster` | `lever-drugster-1.8.8.jar` | `1.21.1` | — |
| `create` | `linearbearing-recipe` | `linearbearing-1.2.6.jar` | `1.21.1` | — |
| `qol_ui` | `linktablet` | `linktablet-1.14.0.jar` | `—` | — |
| `library` | `lithostitched` | `lithostitched-1.8.1-neoforge-21.1.jar` | `26.4-rc-1` | [source](https://github.com/Apollounknowndev/lithostitched/) |
| `library` | `lodestonelib` | `lodestone-1.21.1-1.8.2.jar` | `1.21.3` | [source](https://github.com/LodestarMC/Lodestone) |
| `library` | `lovelylib` | `lovelylib-neoforge-1.21.1-1.0.0.jar` | `1.21.1` | — |
| `worldgen_structures` | `lukis-ancient-cities` | `lukis-ancient-cities-v1.2.jar` | `1.21.9` | — |
| `worldgen_structures` | `luminous-beasts` | `Luminous Beasts V1.2.8 - NeoForge 1.21.1.jar` | `1.21.1` | — |
| `worldgen_structures` | `luminousbutterflies` | `Luminous Butterflies V1.2.1 - NeoForge 1.21.1.jar` | `1.21.1` | — |
| `biomes_dimensions` | `luminous-nether` | `Luminous Nether V1.3.4 - NeoForge 1.21.1.jar` | `1.21.1` | — |
| `biomes_dimensions` | `the-luminous-mod` | `Luminous Overworld V1.5.52 -NeoForge 1.21.1.jar` | `1.21.1` | — |
| `library` | `mcjtylib` | `mcjtylib-1.21-9.0.23.jar` | `26.3` | [source](https://github.com/McJty/McJtyLib) |
| `building_decor` | `mcw-bridges` | `mcw-bridges-3.1.2-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-doors` | `mcw-doors-1.1.5-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-furniture` | `mcw-furniture-3.4.1-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-lights` | `mcw-lights-1.1.5-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-mcwfences` | `mcw-mcwfences-1.2.1-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-mcwpaths` | `mcw-mcwpaths-1.1.1-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-mcwstairs` | `mcw-mcwstairs-1.0.2-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-mcwwindows` | `mcw-mcwwindows-2.4.2-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-roofs` | `mcw-roofs-2.3.2-mc1.21.1neoforge.jar` | `—` | — |
| `building_decor` | `mcw-trapdoors` | `mcw-trapdoors-1.1.5-mc1.21.1neoforge.jar` | `—` | — |
| `biomes_dimensions` | `mcwbiomesoplenty` | `mcwbiomesoplenty-neoforge-1.21.1-1.6.jar` | `—` | — |
| `building_decor` | `mcwbyg` | `mcwbyg-neoforge-1.21.1-1.6.jar` | `—` | — |
| `ae2` | `megacells` | `megacells-4.11.0.jar` | `—` | — |
| `mekanism` | `mekagenjei-mekanism-generator-addon` | `mekagenjei-1.2.jar` | `1.21.1` | [source](https://github.com/DevDyna/MekaGenJei) |
| `mekanism` | `mekanism-lasers` | `mekanism_lasers-1.1.10.3-c.jar` | `1.21.5` | [source](https://github.com/Ominox0/mekanism_lasers) |
| `mekanism` | `mekanism-turrets` | `mekanism_turrets-2.2.4.jar` | `26.1.1` | — |
| `mekanism` | `mekanism-unleashed` | `mekanism_unleashed-0.3.4.jar` | `1.21.1` | [source](https://github.com/WhitePhant0m/Mekanism-Unleashed) |
| `mekanism` | `mekanismcurios` | `mekanismcurios-1.21.1-1.2.1.jar` | `—` | — |
| `mekanism` | `mekanismweapons` | `MekanismWeapons-1.21.1-4.3.jar` | `—` | — |
| `mekanism` | `mekanisticrouters` | `mekanisticrouters-1.2.0.jar` | `—` | — |
| `mekanism` | `mekapumps` | `mekapumps-1.0.2.jar` | `—` | — |
| `mekanism` | `mekmm` | `mekmm-1.21.1-1.4.2.jar` | `—` | — |
| `ae2` | `merequester` | `merequester-neoforge-1.21.1-1.5.1.jar` | `26.1.2` | [source](https://github.com/AlmostReliable/merequester) |
| `food_delight` | `mexicansdelight` | `mexicansdelight-2.0.0.jar` | `—` | — |
| `tech` | `mifa` | `mifa-neoforge-1.21.x-2.1.0.jar` | `1.21.1` | [source](https://github.com/Christofmeg/MoreIndustrialForegoingAddons) |
| `food_delight` | `minersdelight` | `minersdelight-1.21.1-1.4.5.jar` | `—` | — |
| `performance` | `modernfix` | `modernfix-neoforge-5.28.0-mc1.21.1.jar` | `26.1.2` | [source](https://github.com/embeddedt/ModernFix) |
| `tech` | `modular-routers` | `modular-routers-13.2.7+mc1.21.1.jar` | `26.2` | [source](https://github.com/desht/ModularRouters) |
| `tech` | `modularbees` | `ModularBees-1.21.1-3.4-neoforge.jar` | `—` | — |
| `library` | `moonlight` | `moonlight-1.21.1-3.9.4-neoforge.jar` | `26.1.2` | [source](https://github.com/MehVahdJukaar/Moonlight/tree/multi-loader) |
| `food_delight` | `moredelight` | `moredelight-26.05.20a-1.21-neoforge.jar` | `—` | — |
| `mekanism` | `moremekanismprocessing` | `MoreMekanismProcessing-1.21.1-6.8.jar` | `—` | — |
| `misc` | `morenucleosynthesizerrecipes` | `morenucleosynthesizerrecipes-1.0.0.jar` | `—` | — |
| `create` | `morepropulsion` | `morepropulsion-1.4.0.jar` | `—` | — |
| `worldgen_structures` | `mowziesmobs` | `mowziesmobs-1.21.1-1.8.2.jar` | `—` | — |
| `vehicles` | `mts-official-pack` | `MTS-Official-Pack-1.21.1-V30.jar` | `—` | — |
| `food_delight` | `mynethersdelight` | `MyNethersDelight-1.21.1-1.10.4.1.jar` | `—` | — |
| `library` | `myotus-lib` | `Myotus-1.21.1-19.1.2.jar` | `26.1.2` | [source](https://github.com/mc-myo-s-mod/Myotus) |
| `library` | `mmlib` | `mysterious_mountain_lib-1.3.16-1.21.1.jar` | `1.21.1` | [source](https://github.com/0999312/MMLib) |
| `tech` | `mysticalagradditions` | `MysticalAgradditions-1.21.1-8.0.16.jar` | `—` | — |
| `tech` | `mysticalagriculture` | `MysticalAgriculture-1.21.1-8.0.30.jar` | `—` | — |
| `tech` | `mysticalengineering` | `mysticalengineering-21.1.1-1.0.1-neoforge.jar` | `—` | — |
| `qol_ui` | `naturescompass` | `NaturesCompass-1.21.1-3.4.0-neoforge.jar` | `—` | — |
| `worldgen_structures` | `neoforge-ctov` | `neoforge-ctov-1.21.1-3.6.4.jar` | `—` | — |
| `food_delight` | `neoforge-dungeonsdelight` | `neoforge-dungeonsdelight-1.21.1-1.5.2.jar` | `—` | — |
| `library` | `neoforge-runiclib` | `neoforge-runiclib-1.21.1-5.0.7.jar` | `—` | — |
| `worldgen_structures` | `neruina` | `neruina-3.3.5+1.21.1-neoforge.jar` | `26.3` | [source](https://github.com/Benjamin-Norton/Neruina) |
| `library` | `neurolib` | `neurolib-0.3.3-1.21.1.jar` | `1.21.1` | [source](https://github.com/vomiter-scp-zh/NeuroLib) |
| `vehicles` | `new-cars4-4-1-16` | `New_Cars4.4(1.16-1.21-26.1)cut.jar` | `—` | — |
| `worldgen_structures` | `nyfsspiders` | `nyfsspiders-neoforge-1.21.1-3.0.2.jar` | `—` | — |
| `vehicles` | `oamp` | `OAmP-1.21.1-V4.jar` | `—` | — |
| `performance` | `observable` | `observable-5.4.4.jar` | `1.21.4` | [source](https://github.com/tasgon/observable) |
| `food_delight` | `oceansdelight` | `oceansdelight-neoforge-1.0.4-1.21.1.jar` | `—` | — |
| `biomes_dimensions` | `oh-the-biomes-weve-gone` | `Oh-The-Biomes-Weve-Gone-NeoForge-2.6.4.jar` | `1.21.8` | [source](https://github.com/Potion-Studios/Oh-The-Biomes-Weve-Gone) |
| `biomes_dimensions` | `oh-the-trees-youll-grow` | `Oh-The-Trees-Youll-Grow-neoforge-1.21.1-5.3.6.jar` | `26.3` | [source](https://github.com/CorgiTaco/Oh-The-Trees-Youll-Grow) |
| `tech` | `oritech` | `oritech-neoforge-1.21.1-1.2.14.jar` | `26.1.2` | [source](https://github.com/Rearth/Oritech) |
| `tech` | `oritechthings` | `oritechthings-0.0.48.jar` | `—` | — |
| `library` | `owo-lib` | `owo-lib-neoforge-0.12.15.6-beta.1+1.21.jar` | `26.2` | [source](https://github.com/glisco03/owo-lib) |
| `library` | `patchouli` | `Patchouli-1.21.1-93-NEOFORGE.jar` | `26.1.2` | [source](https://github.com/VazkiiMods/Patchouli/) |
| `worldgen_structures` | `philips-ruins1-21-1` | `Philips-Ruins1.21.1-2.0-NeoForge.jar` | `—` | — |
| `food_delight` | `pineapple-delight` | `pineapple_delight-1.2.0-1.21.1-neoforge-fix.jar` | `1.21.3` | [source](https://github.com/AmarokIce/PineappleDelight) |
| `tech` | `pipezlagfix` | `pipezlagfix-1.21.1-1.1.0.jar` | `—` | — |
| `food_delight` | `pizzadelight` | `pizzadelight-1.21.1-2.0.1.jar` | `1.21.1` | [source](https://github.com/Tiviacz1337/PizzaDelight) |
| `library` | `placebo` | `Placebo-1.21.1-9.9.4.jar` | `26.1.2` | [source](https://github.com/Shadows-of-Fire/Placebo) |
| `tech` | `placers` | `placers-1.21.1-1.3.1.jar` | `26.3` | [source](https://github.com/TreeOfSelf/PandaPlacer/) |
| `combat_weapons` | `pb-jelly` | `pointblank-neoforge-1.21-2.2.0.jar` | `1.21.1` | — |
| `ae2` | `polyeng` | `polyeng-0.4.1.jar` | `—` | — |
| `qol_ui` | `polymorph` | `polymorph-neoforge-1.1.0+1.21.1.jar` | `1.21.1` | [source](https://github.com/illusivesoulworks/polymorph) |
| `building_decor` | `polytone` | `polytone-1.21-5.3.8-neoforge.jar` | `26.3` | [source](https://github.com/MehVahdJukaar/polytone) |
| `tech` | `powah` | `Powah-6.2.10.jar` | `26.3` | [source](https://github.com/Technici4n/Powah) |
| `tech` | `productivebees` | `productivebees-1.21.1-13.14.0.jar` | `1.21.1` | [source](https://github.com/JDKDigital/productive-bees) |
| `tech` | `quantum-quarry-plus` | `quantum_quarry-1.1.0.jar` | `1.18.2` | — |
| `building_decor` | `quark` | `Quark-4.1-490.jar` | `1.9.4` | [source](https://github.com/VazkiiMods/Quark) |
| `building_decor` | `rechiseledae` | `rechiseledae-1.0.1-neoforge-mc1.21.1.jar` | `—` | — |
| `ae2` | `recursiveae2patternprovider` | `recursiveae2patternprovider-1.0.14.jar` | `26.1.2` | [source](https://github.com/Lumengrid/RecursiveAE2PatternProvider) |
| `tech` | `refurbished-furniture-unlimited-generator-nodes` | `refurbished_furniture-neoforge-1.21.1-1.0.22.jar` | `1.20.6` | — |
| `qol_ui` | `remotedesk` | `remotedesk-1.0.2-neoforge-1.21.1.jar` | `—` | — |
| `vehicles` | `repair-lancerevoviii-pack` | `Repair_LancerEvoVIII_Pack-1.21.1.jar` | `—` | — |
| `tech` | `rftoolsbase` | `rftoolsbase-1.21-6.0.14.jar` | `—` | — |
| `tech` | `rftoolsbuilder` | `rftoolsbuilder-1.21-7.0.11.jar` | `—` | — |
| `food_delight` | `rice-delight` | `rice_delight-2.0.0.jar` | `—` | — |
| `misc` | `rlovelyr` | `rlovelyr-neoforge-1.21.1-1.2.0.jar` | `—` | — |
| `worldgen_structures` | `roomopolis` | `roomopolis-1.21.1-2.8.3.jar` | `26.1.2` | — |
| `food_delight` | `rusticdelight-refabricated` | `rusticdelight-neoforge-1.21-1.7.1.jar` | `1.21.1` | [source](https://github.com/ShangguanXi/RusticDelight-Refabricated) |
| `create` | `sable` | `sable-neoforge-1.21.1-2.0.6.jar` | `1.21.1` | [source](https://github.com/ryanhcode/sable) |
| `vehicles` | `saltyfishvehicle` | `SaltyFishVehicle_mc121_Beta_V1.3.5_iconfix.jar` | `—` | — |
| `library` | `satako` | `satako-neoforge-1.21.1-8.0.171.jar` | `1.21.1` | [source](https://github.com/AlexiyOrlov/satako) |
| `performance` | `saturn` | `saturn-mc1.21.1-0.1.5.jar` | `1.21.1` | — |
| `misc` | `servant-sealbound-companions` | `servant-0.2.0-release.1.jar` | `1.21.1` | — |
| `tech` | `shield-generators` | `shield_generators-1.4.0.jar` | `—` | — |
| `qol_ui` | `simple-backups-for-fabric` | `SimpleBackups-1.21-4.0.21.jar` | `26.3` | [source](https://github.com/GaBoron/SimpleBackups-Fabric) |
| `misc` | `simplequarries` | `simplequarries-1.0.4-neoforge-1.21.1-21.1.47.jar` | `—` | — |
| `building_decor` | `simply-traps` | `simply_traps-1.9-neoforge-1.21.1.jar` | `26.3` | — |
| `building_decor` | `simplylight` | `simplylight-1.5.3+1.21.1-b4.jar` | `—` | — |
| `performance` | `smoothchunk` | `smoothchunk-1.21-4.4.jar` | `—` | — |
| `library` | `snassets-library-particles` | `snassets-1.0.3.jar` | `26.2` | — |
| `biomes_dimensions` | `snowundertrees` | `snowundertrees-1.21.1-1.7.jar` | `—` | — |
| `storage` | `sophisticatedbackpacks` | `sophisticatedbackpacks-1.21.1-3.26.27.2292.jar` | `—` | — |
| `storage` | `sophisticatedcore` | `sophisticatedcore-1.21.1-1.5.49.2524.jar` | `—` | — |
| `storage` | `sophisticatedstorage` | `sophisticatedstorage-1.21.1-1.6.28.2278.jar` | `—` | — |
| `misc` | `soulplied-energistics` | `soulplied_energistics-1.0.3.jar` | `—` | — |
| `combat_weapons` | `spartan-weaponry-unofficial` | `spartan_weaponry_unofficial-1.2.4-1.21.1.jar` | `26.1.2` | [source](https://github.com/Mai-xiyu/SpartanWeaponry-NeoForge) |
| `combat_weapons` | `spartanshieldsunofficial` | `spartanshieldsunofficial-1.0.0-1.21.1.jar` | `1.21.9` | [source](https://github.com/sanufsoiii/spartanShilds-unofficial) |
| `food_delight` | `storagedelight` | `storagedelight-26.09.17-1.21-neoforge.jar` | `—` | — |
| `library` | `sructurized-reborn` | `structurize-1.0.840-1.21.1.jar` | `1.21.1` | [source](https://github.com/fzzyhmstrs/structurized-reborn-1.0) |
| `create` | `strut-your-stuff` | `struts-1.3.1.jar` | `1.21.1` | — |
| `tech` | `super-factory-manager-sfm` | `Super Factory Manager (SFM)-MC1.21.1-4.34.0.jar` | `—` | — |
| `building_decor` | `supplementaries` | `supplementaries-1.21.1-4.1.6-neoforge.jar` | `26.1.2` | [source](https://github.com/MehVahdJukaar/Supplementaries) |
| `combat_weapons` | `tactical-breaching-tacz-sbw` | `tactical_breaching-tacz-sbw-neoforge-1.21.1-1.0.7.jar` | `—` | — |
| `combat_weapons` | `tacz-mesh-loader` | `tacz-mesh-loader-neoforge-1.21.1-0.3.0.jar` | `1.21.1` | [source](https://github.com/VellEagle/TacZMeshLoader) |
| `combat_weapons` | `tacz` | `tacz-neoforge-1.21.1-1.2.0-hotfix2.jar` | `—` | — |
| `combat_weapons` | `tacz-tweaks` | `tacz-tweaks-3.0.0-alpha.12-1.21.1-neoforge.jar` | `1.21.1` | [source](https://github.com/MUKSC/TaCZTweaks) |
| `combat_weapons` | `taczaddon` | `taczaddon-1.2.0-hotfix-neoforge-1.21.1.jar` | `1.21.1` | [source](https://github.com/Mafuyu404/TACZ-addon) |
| `biomes_dimensions` | `terralith` | `Terralith_1.21.x_v2.6.2.jar` | `26.3` | [source](https://github.com/Stardust-Labs-MC/Terralith) |
| `biomes_dimensions` | `terralith-restoned` | `Terralith_Restoned_v1.3.jar` | `26.2` | [source](https://github.com/catter1/Terralith_ReStoned) |
| `worldgen_structures` | `tf-dnv` | `tf_dnv-neoforge-2.0.3.jar` | `—` | — |
| `biomes_dimensions` | `the-undergarden` | `The_Undergarden-1.21.1-0.9.7.jar` | `26.1.2` | [source](https://github.com/quek04/The-Undergarden) |
| `library` | `thunderbolt-core` | `thunderbolt-2.0.4.jar` | `1.21.1` | [source](https://github.com/ae2lt/Thunderbolt-Core) |
| `library` | `titanium` | `titanium-1.21-4.0.56.jar` | `26.1.2` | [source](https://github.com/InnovativeOnlineIndustries/Titanium) |
| `performance` | `toofaster` | `toofast-1.21.0-0.4.3.6.jar` | `26.3` | [source](https://github.com/Rogue-35/TooFaster) |
| `food_delight` | `twilightdelight` | `twilightdelight-3.2.10.jar` | `1.18.2` | — |
| `biomes_dimensions` | `twilightforest_smithing` | `twilightforest-1.21.1-4.8.3345-universal.jar` | `1.21.1` | — |
| `biomes_dimensions` | `twilighttreehouses` | `TwilightTreehouses-1.0.2-1.21.1-neoforge.jar` | `—` | — |
| `food_delight` | `ubesdelight` | `ubesdelight-neoforge-1.21.1-0.4.15.jar` | `—` | — |
| `worldgen_structures` | `undergroundvillages` | `UndergroundVillages-neoforge-1.21.1-4.0.3.jar` | `—` | — |
| `food_delight` | `vanilladelight` | `vanilladelight-1.21.1-1.0.7.jar` | `—` | — |
| `food_delight` | `veggiesdelight` | `VeggiesDelight-1.21.1-1.9.3.jar` | `—` | — |
| `worldgen_structures` | `villagernames` | `villagernames-1.21.1-9.0.jar` | `1.21.4` | [source](https://github.com/archiebaldry/villagernames) |
| `qol_ui` | `visualworkbench` | `VisualWorkbench-v21.1.2-1.21.1-NeoForge.jar` | `—` | — |
| `misc` | `watut-screen-blacklist` | `watut-neoforge-1.21.0-1.2.7.jar` | `1.21.1` | — |
| `qol_ui` | `xptome` | `xptome-1.21.1-2.4.jar` | `—` | — |
| `library` | `yungsapi` | `YungsApi-1.21.1-NeoForge-5.1.9.jar` | `—` | — |
| `worldgen_structures` | `yungsbetterdeserttemples` | `YungsBetterDesertTemples-1.21.1-NeoForge-4.1.5.jar` | `—` | — |
| `worldgen_structures` | `yungsbetterdungeons` | `YungsBetterDungeons-1.21.1-NeoForge-5.1.4.jar` | `—` | — |
| `worldgen_structures` | `yungsbetterendisland` | `YungsBetterEndIsland-1.21.1-NeoForge-3.1.2.jar` | `—` | — |
| `worldgen_structures` | `yungsbetterjungletemples` | `YungsBetterJungleTemples-1.21.1-NeoForge-3.1.2.jar` | `—` | — |
| `worldgen_structures` | `yungsbettermineshafts` | `YungsBetterMineshafts-1.21.1-NeoForge-5.1.1.jar` | `—` | — |
| `worldgen_structures` | `yungsbetternetherfortresses` | `YungsBetterNetherFortresses-1.21.1-NeoForge-3.1.5.jar` | `—` | — |
| `worldgen_structures` | `yungsbetteroceanmonuments` | `YungsBetterOceanMonuments-1.21.1-NeoForge-4.1.2.jar` | `—` | — |
| `worldgen_structures` | `yungsbetterstrongholds` | `YungsBetterStrongholds-1.21.1-NeoForge-5.1.3.jar` | `—` | — |
| `worldgen_structures` | `yungsbetterwitchhuts` | `YungsBetterWitchHuts-1.21.1-NeoForge-4.1.1.jar` | `—` | — |
| `tech` | `zerocore2` | `ZeroCore2-1.21.1-2.4.21.jar` | `—` | — |
| `library` | `zeta` | `Zeta-1.1-41.jar` | `1.21.1` | [source](https://github.com/VazkiiMods/Zeta) |
