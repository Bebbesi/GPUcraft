# Just Enough Breeding (`3.4.1`) — MC 26.4 Recipe Item ID Fixes

- **Upstream / License:** `Christofmeg/JustEnoughBreeding` (`MIT`; `26.4` source branch unavailable upstream, decompiled via Vineflower into `port-src-lan/projects/justenoughbreeding/` for clean source-level rebuild)
- **Output Jar:** `justenoughbreeding-neoforge-26.4-3.4.1.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Root Cause & Source Changes
1. **`wildernature` & Sibling Recipe JSONs (`42` files under `data/justenoughbreeding/recipe/`)**:
   - `data/justenoughbreeding/recipe/breeding/wildernature/boar.json`: fixed typo `"minecrafy:potato"` -> `"minecraft:potato"`.
   - `data/justenoughbreeding/recipe/breeding/wildernature/deer.json`: migrated legacy `"minecraft:grass"` -> `"minecraft:short_grass"`.
   - Fixed the same invalid/legacy vanilla item ID defect class across all sibling conditional recipe JSONs (`creaturecraft`, `untamedwilds`, `biodiverse`, `biomemakeover`, `frostrealm`, `zawa`, `greekfantasy`): `minecraft:grass` -> `minecraft:short_grass`, `minecraft:sea_grass`/`minecraft:tall_seagrass` -> `minecraft:seagrass`, `minecraft:sweet_berry` -> `minecraft:sweet_berries`, `minecraft:salon` -> `minecraft:salmon`, `minecraft:slimeball`/`minecraft:slimball` -> `minecraft:slime_ball`, `minecraft:cooked_samon` -> `minecraft:cooked_salmon`, `minecraft:rottten_flesh` -> `minecraft:rotten_flesh`, `minecraft:golden_enchanted_apple` -> `minecraft:enchanted_golden_apple`, `minecraft:bamboo_sapling` -> `minecraft:bamboo`, `minecraft:seeds` -> `minecraft:wheat_seeds`, `minecraft:hay_bale` -> `minecraft:hay_block`, `minecraft:dragons_breath` -> `minecraft:dragon_breath`.
2. **`alexsmobs` & Sibling Recipe JSONs (`27` files)**:
   - `breeding/alexsmobs/anaconda.json`: `#alexsmobs:anaconda_breedables` -> `#alexsmobs:anaconda_foodstuffs`.
   - `breeding/alexsmobs/grizzly_bear.json`: `#alexsmobs:grizzly_bear_breedables` -> `#alexsmobs:grizzly_breedables`.
   - `breeding/alexsmobs/orca.json`: `#alexsmobs:orca_breedables` -> `minecraft:salmon` (matching `EntityOrca#isFood`).
   - `breeding/alexsmobs/triops.json`: `alexsmobs:triops_egg` -> `alexsmobs:triops_eggs`.
   - `taming/alexsmobs/warped_toad.json`: `alexsmobs:warped_toad_tameables` -> `#alexsmobs:warped_toad_tameables`.
   - Fixed `"input_entity": "alexscaves:*"` -> `"alexsmobs:*"` across all 17 `taming/alexsmobs/*.json` files.
   - Removed invalid `"output_entity_nbt": []` arrays in `transformation/alexsmobs/{straddler,warped_mosco}.json` and `transformation/more_critters/{fright,might,night}shroom.json`, and fixed `[{"Phase": 2}]` -> `{"Phase": 2}` in `taming/companions/teddy.json`.
3. **Decompile Rebuild (`port-src-lan/projects/justenoughbreeding/`)**:
   - Rebuilt cleanly under ModDevGradle `2.0.150` / NeoForge `26.4.0.32-beta` / JDK 25 against JEI `32.4.0.8` and REI `26.3.825` (`compileOnly`), resolving Vineflower `RecordCodecBuilder.<T>mapCodec(...)` type-inference artifacts across the 6 serializer classes.
