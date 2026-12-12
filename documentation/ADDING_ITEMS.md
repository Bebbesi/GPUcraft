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
