# Adding items and Age rules

`config/oalgocraft/ages.json` is the source of truth used by the core mod, quests checker, and item-age validator. Age numbers run from 1 to 16.

## Assign an Age

The resolver checks rules in this order:

1. `exempt_items`
2. Exact IDs in `items`
3. `patterns`, in file order; the first matching pattern wins
4. `tags`, in file order
5. `namespaces`
6. `fallback_age`

Unknown items currently fall back to Age 16. Add a precise rule when an item should be available earlier. Prefer an exact ID for a unique item, a tag for a material family, and a namespace only when the entire mod belongs in that Age. Keep pattern order deliberate because broad earlier patterns take precedence.

After changing the map, run:

```powershell
python scripts/validate_ages.py
python scripts/check_quest_content.py
```

`validate_ages.py` checks the collected item registry and age coverage. It can only resolve tags against a live merged registry dump when one is available; without one, tag-based assignments are reported as not fully resolved.

## Add KubeJS gear

For the existing tiered gear system, update all of these together:

- `kubejs/startup_scripts/oalgocraft_gear.js` for item and tier registration
- `scripts/gear_spec.json` for each item's age, type, and gameplay stats
- `kubejs/assets/oalgocraft/lang/en_us.json` and `it_it.json` for names
- `scripts/gen_gear_textures.py` for an item shape or palette, then regenerate the PNG assets
- `kubejs/server_scripts/oalgocraft_gear_recipes.js` for recipes

Use the common material tags listed in the recipe file when an installed mod already supplies that material. Add a custom material item only when the pack has no suitable item. Run `python scripts/check_gear.py` after changes; it verifies IDs, registrations, names, icons, armor layers, and monotonic tier stats.

## What the lock enforces

The core mod checks server-side pickup, hand use, attacks, block breaking, crafting output, dimension travel, inventory contents, and direct container clicks. It masks locked item names and tooltips on the client and filters future items from JEI. These checks do not provide a generic hook into every third-party machine recipe, automated inventory transfer, or modded storage system. Test mod-specific automation before treating an item as fully unobtainable before its Age.

## Structure Ages

The `structures` section of `config/oalgocraft/ages.json` gives every world-generation structure an Age. Structures
still generate for everyone (world generation is shared, so it can't depend on one player). The gate is per player
instead: while a player's Age is below a structure's Age, the core mod

- leaves it out of every structure search started next to that player: `/locate structure`, eyes of ender, explorer
  and treasure maps from chests and cartographers, boss locator items (all of them go through vanilla's
  `findNearestMapStructure`), and Explorer's Compass, whose screen lists only the structures the player may look for;
- moves the player back out when they stand inside one of its pieces (checked every 10 ticks; back to where they last
  stood outside, or to the nearest side of the structure's box);
- refuses opening, breaking or placing blocks and using entities (chests, Lootr chests and minecarts, barrels,
  suspicious sand, spawners, item frames) inside its pieces. Lootr gives each player their own loot, so the chests are
  still full when the player reaches that Age.

Only the pieces' boxes count, not the whole structure's box, so the open sea around a ship and the streets around a
village's houses stay walkable. Spectators, and creative players while `exempt_creative` is on, are never refused. A
teammate who has reached the Age can enter and loot as usual.

Rules resolve like items: `ids` (exact) → `patterns` (globs, first match in file order) → `tags` (structure tags) →
`namespaces` → `fallback_age`. The structure fallback is **1** (open), unlike items: an unmapped structure should not
wall players out of a village. `validate_ages.py` fails instead when a structure namespace of the registry has no
`structures.namespaces` rule. `block_locate`, `block_entry` and `block_interaction` switch each part off; `enabled:
false` switches the whole gate off.

How the pack assigns them:

- villages, outposts, ruins, small scenery and mineshafts: Age 1, whichever mod adds them;
- the first dungeons and illager strongholds (woodland mansions for the Evoker): Age 2; ocean monuments, trial
  chambers and ocean temples: Age 3; Dungeons Arise and the Bumblezone: Age 4; the Aether, Battle Towers and Mowzie's
  bosses: Age 5;
- **ships and pirates** (`*ship*`, `*pirate*`, galleons, frigates…, Seven Seas, Aquamirae): Age 6, together with
  strongholds and the Nether;
- magic structures (Ars Nouveau, Iron's Spells, Eidolon, Hexerei, Terralith mage towers): Age 7;
- the End and its structure mods: Age 10; ancient cities, AE2 meteorites, the Moon: Age 11; Eternal Starlight, BOMD
  and the other planets: Age 12; Cataclysm, Goety and Weeping Angels: Age 15;
- every mandatory boss structure opens exactly at its boss quest's Age (mansion 2, monument 3, Yeti hideout 4,
  Frostmaw 5, Wroughtnaut chamber 8, mossy temple 9, ancient city 11, Starlight portal ruins 12, Lich tower 13,
  burning arena 15). `scripts/structure_ages.py` holds that list (`BOSS_STRUCTURES`) and the "no pirates before Age 3"
  rule (`MIN_AGES`); the validator fails when an edit breaks one.

A structure that only generates in a gated dimension also waits for that dimension's Age. The Codex Landmarks quests
use the same effective Age, so a "Locate" quest never appears before the player may locate it.

After changing the map, on a server with the current pack:

```powershell
python scripts/rcon.py "oalgocraft dump"
```

then copy `_server/oalgocraft_dump/structure_ages.tsv` and `structures.txt` to `_build/registry/`, and run:

```powershell
python scripts/validate_ages.py
python scripts/gen_codex.py --reage-landmarks
python scripts/gen_quests.py
python scripts/gen_docs.py
```

`python scripts/structure_ages.py <id>` prints the Age of one structure and its rule; in game,
`/oalgocraft structure check <id>`, `/oalgocraft structure here <player>` and `/oalgocraft structure inspect <player>`
(structures around the player, their boxes and the containers inside) do the same against the running server.

What it does not cover: explosions and pistons inside a locked structure, hoppers or other automation pulling from its
chests from outside its pieces, mobs that walk out of it, and structure searches with no player within 24 blocks of
their origin (the server console, dolphins). Structure mods that find structures their own way, other than Explorer's
Compass, are not filtered.
