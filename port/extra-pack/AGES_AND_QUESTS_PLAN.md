# OalgoCraft 26.4 Extra-Pack — Ages (1–16) & Quests Plan (List 1 + List 2 Merged)

- **Source list:** `port/extra-pack/clean_mods.json` (**545** surviving non-horror mods combined from List 1 [469] + List 2 [324])
- **List 2 triage report:** `port/extra-pack/LIST2_TRIAGE.md` (+12 new 26.4 `BUMP` jars, +94 new `port_queue`, 29 horror/abandoned/lost-city removed, 10 obsolete 1.20 GL shims removed)
- **Removed total:** 55 horror/zombie/gore/abandoned/lost-city/infection + 14 duplicates/OpenGL
- **Unique namespaces mapped:** 544 (**0 unmapped**)
- **Fallback age:** `16` (preserved from `config/oalgocraft/ages.json`)
- **New optional FTB Quests added:** 29 across 16 chapters (0 soft-locks, all `mandatory: false`, anchored to `aNN_start`)
- **1.21.1 pack modified?** **NO** (read-only on `config/oalgocraft/ages.json` and `quests/content/age_NN.json`)

## Age 1–16 Summary Table

| Age | Key | Name | Mods Assigned | Top Categories | Quests Added |
|---:|---|---|---:|---|---:|
| 1 | `primitive` | Primitive Age | 217 | library (75), qol_ui (56), misc (36) | 2 |
| 2 | `stone` | Stone Age | 99 | food_delight (47), building_decor (32), worldgen_structures (11) | 3 |
| 3 | `copper` | Copper Age | 15 | worldgen_structures (9), qol_ui (4), food_delight (1) | 2 |
| 4 | `bronze` | Bronze Age | 6 | biomes_dimensions (4), tech (1), worldgen_structures (1) | 1 |
| 5 | `iron` | Iron Age | 23 | combat_weapons (9), biomes_dimensions (5), qol_ui (4) | 3 |
| 6 | `medieval` | Medieval Age | 15 | worldgen_structures (7), biomes_dimensions (5), food_delight (2) | 2 |
| 7 | `renaissance` | Renaissance Age | 0 | — | 1 |
| 8 | `industrial` | Industrial Age | 59 | create (31), tech (13), vehicles (10) | 3 |
| 9 | `electrical` | Electrical Age | 31 | combat_weapons (17), tech (7), create (6) | 2 |
| 10 | `atomic` | Atomic Age | 30 | mekanism (17), tech (6), worldgen_structures (3) | 2 |
| 11 | `futuristic` | Futuristic Age | 36 | ae2 (27), tech (8), mekanism (1) | 2 |
| 12 | `cosmic` | Cosmic Age | 3 | ae2 (3) | 1 |
| 13 | `divine` | Divine Age | 3 | tech (3) | 1 |
| 14 | `dimensional` | Dimensional Age | 3 | tech (2), biomes_dimensions (1) | 2 |
| 15 | `oblivion` | Age of Oblivion | 3 | tech (2), ae2 (1) | 1 |
| 16 | `singularity` | Age of Singularity | 2 | ae2 (1), tech (1) | 1 |

## Category Coverage (All 545 Surviving Mods)

| Category | Count |
|---|---:|
| `ae2` | 33 |
| `biomes_dimensions` | 24 |
| `building_decor` | 32 |
| `combat_weapons` | 26 |
| `create` | 39 |
| `food_delight` | 52 |
| `library` | 76 |
| `mekanism` | 18 |
| `misc` | 40 |
| `performance` | 34 |
| `qol_ui` | 67 |
| `storage` | 6 |
| `tech` | 46 |
| `vehicles` | 11 |
| `worldgen_structures` | 41 |

## Output Files

- `port/extra-pack/clean_mods.json` — Combined deduplicated clean List 1 + List 2 mod manifest.
- `port/extra-pack/ages_26_4_overrides.json` — Age 1–16 namespace, dimension, structure overrides + full per-jar `mod_entries` audit log.
- `port/extra-pack/quests_26_4_additions.json` — Schema-exact FTB Quests additions matching `quests/content/age_NN.json`.
- `port/extra-pack/LIST2_TRIAGE.md` — Full List 2 triage, exclusions, dedup, and 26.4 BUMP report.
- `port/extra-pack/AGES_AND_QUESTS_PLAN.md` — This summary table.

## Validation Checklist

- [x] `json.loads` passes cleanly on all 3 JSON files
- [x] UTF-8 without BOM, zero NUL bytes
- [x] 0 surviving mods unmapped (545/545 covered)
- [x] 0 excluded horror/zombie/gore/infection/parasite/abandoned/lost-city/OpenGL mods included
- [x] 0 soft-locks (`mandatory: false`, all anchored to existing `aNN_start` quests)
- [x] 1.21.1 `config/oalgocraft/ages.json` and `quests/content/age_NN.json` untouched
