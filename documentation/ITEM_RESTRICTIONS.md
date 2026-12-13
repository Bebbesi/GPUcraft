# Item restrictions (Age locks)

The `oalgocraft` core mod enforces Age locks on the **server**. The client only mirrors the rules so it can show `???`
and hide items in JEI. A modified client cannot unlock anything.

## Where a player's Age lives

- Scoreboard objective `oalgo_age` (1–16), one score per player. It is saved with the world and survives death and relogs.
- It goes up when the player's FTB team completes the final quest of a chapter. The IDs of those final quests are in
  `config/oalgocraft/age_unlock_quests.json`, which `scripts/gen_quests.py` writes.
- Players who were offline when their team finished catch up at their next login (the core mod reads the team's
  quest progress).
- Admin commands (permission level 2):

| Command | Effect |
|---|---|
| `/oalgocraft age get [player]` | shows the Age |
| `/oalgocraft age set <players> <1-16>` | sets the Age (can lower it) |
| `/oalgocraft age unlock <players> <1-16>` | raises the Age of the players and their online teammates (never lowers it) |
| `/oalgocraft check <item id>` | shows the Age an item needs and which rule decided it |
| `/oalgocraft dump` | writes `oalgocraft_item_ages.tsv` (every item → Age → rule) in the server folder |
| `/oalgocraft boss unlock <players>` | allows using the Singularity Catalyst |

## What a locked item does

An item is locked when the Age it needs is higher than the player's Age. Players in creative mode are exempt
(`exempt_creative`).

| Action | Result |
|---|---|
| Picking it up | refused: the item stays on the ground |
| Holding it in the inventory (given by a command, a hopper, a teammate…) | dropped at the player's feet within 4 ticks (the inventory scan runs every 4 ticks); the dropped stack never despawns, so it is never deleted |
| Right-clicking with it, attacking with it, breaking blocks with it | cancelled |
| Using a machine/container block that belongs to a later Age | cancelled (only blocks with a block entity; doors, beds and buttons stay usable) |
| Clicking it in any container, including shift-click and the crafting result slot | cancelled, so it can't be crafted out of a crafting table or taken out of a machine |
| Crafting it anyway (via any path that fires the crafting event) | the result is dropped on the ground (and never despawns) instead of entering the inventory |
| Name and tooltip on the client | `???` plus "Requires the <Age name>" |
| JEI | hidden; it reappears when the player's Age is raised |
| Travelling to a dimension of a later Age (portals, teleport commands, attunement sigils) | cancelled |

## What has been tested in game

On a dedicated server with a real client (see the README's *Testing status and limits*):

- a locked stack given to the player drops at their feet, can't be picked back up and is marked never to despawn
  (`Age: -32768`);
- a locked item in a chest shows `???` and "Requires the <Age name>" and can't be taken out, while an unlocked item next
  to it can;
- crafting: at Age 1 a Cutting Board (Stone Age) shows in the crafting table's result slot as `???`, but click,
  shift-click and Q all leave it there, with the ingredients still in the grid; at Age 2 the same craft works;
- JEI hides locked items live (104 pages at Age 1, 853 at Age 16), and Jade shows `???`;
- dimension travel is refused before the Age and allowed after it;
- automation (Age 1 player): a vanilla Crafter crafted a Diamond Block (Age 5) and Create Deployers placed Cobblestone
  and Andesite Casing (Ages 2 and 8); the player still couldn't pick the Diamond Block up, and a Diamond Chestplate a
  dispenser put on them was ejected on the next tick and kept on the ground.

Not tested: right-click/attack/block-breaking cancellation (a locked item can't stay in the hand, so it is a second
line of defence), machine blocks of a later Age, and AE2/Refined Storage autocrafting. Accessories slots are
scanned like Curios slots and were tested with an Aether ring in `aether:ring_slot`; the cosmetic slots use the same
code but were not tested.

## Choosing the Age of an item

`config/oalgocraft/ages.json` is the single source of truth. It resolves in this order: `exempt_items` → exact `items`
→ `patterns` (the first match wins) → `tags` → `namespaces` → `fallback_age` (16). See
[ADDING_ITEMS.md](ADDING_ITEMS.md). After editing, run `python scripts/validate_ages.py`, then `/oalgocraft dump` in
game to check the result. The server reads the file at startup.

## Known limits

- Automation that never puts the item in a player's hands is not intercepted: a machine can still *produce* a
  future item and move it with pipes into storage. The player can't take it out, use it or carry it until their
  Age catches up. Tested: a vanilla Crafter (Age 1) crafts items of any Age, and Create Deployers place blocks of any
  Age, because they act without a player's Age. This doesn't skip quests (item tasks count only what is in the
  player's inventory), but such blocks can be built into automation before their Age.
- Quests completed with FTB Quests' admin command (`/ftbquests change_progress`) don't fire the completion event, so
  the Age only catches up at the member's next login. Quests completed in play raise it immediately for every
  online team member.
- Items inside another item (backpack contents, shulker boxes) are checked when they are taken out, not while
  they sit inside.
- Mob drops and loot of a later Age stay on the ground until they despawn.

## Natural spawns by Age

Hostile mobs follow the same map: a mob counts as the Age of its mod's namespace in `ages.json` (vanilla and mods
without a namespace rule count as Age 1). A natural spawn is refused when that Age is above the highest Age of the
non-spectator players within 128 blocks, so an Age 1 player doesn't meet Age 10 mobs around their base. Hostile
means the monster category or any mob that implements `Enemy` (Weeping Angels register as creatures).

- Switch: `"gate_natural_monster_spawns": false` in `ages.json` turns it off (on when the key is missing).
- Check one case: `/oalgocraft spawncheck <entity> <player>` asks the gate as if that mob spawned naturally next to
  the player and prints the mob's Age, the highest nearby Age and the decision.
- Only natural spawns are gated. Spawners, structure spawns, raids, summons and mobs that a mod spawns itself (for
  example Born in Chaos's maggots from dying zombies and its baby spiders, gamerules `maggotsAppearance` and
  `babySpiderSpawn`) are not.
