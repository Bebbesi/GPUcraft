# Changelog

## OalgoCraft 1.21.1 development handoff — 2026-12-12

- Selected Minecraft 1.21.1 with NeoForge 21.1.268 and assembled the existing 411-mod instance.
- Added the 16 Age item/dimension map, validator, and server-authoritative core progression mod with FTB Teams quest completion integration.
- Added six custom datapack dimensions, Age travel attunements, and the Age 16 catalyst-gated Ender Guardian encounter.
- Added 16 FTB Quests chapters with 327 quests (now 338), mandatory/optional branches, 15 Age unlock links, and English/Italian quest text.
- Added 224 custom gear items, 11 custom base materials, and 24 progression items, with 259 generated item icons and 32 armor layer textures.
- Added the custom OalgoCraft title screen, original layered background and logo, and one-time startup audio using the provided MP3 converted to Ogg.
- Confirmed ComputerCraft, Nourished, Xaero's Minimap/World Map, Gravestone, and Nyf's Spiders are in the selected mod set.
- Added offline checks for dependencies, Age coverage, dimensions, gear, and quests, plus a release archive builder that leaves the source `mods/` directory unchanged.
- Verified Java compilation and JAR packaging for both custom mods. Static checks pass.

## Testing pass — 2026-12-12

- Fixed: `AbstractContainerMenuMixin` crashed the server (`@Shadow` without refmap); now uses a cast.
- Fixed: KubeJS startup error from a repair ingredient registered too early; repair items are now tags filled by
  `oalgocraft_repair_tags.js`.
- Fixed: FTB Quests dropped every dependency (long list) and failed to read the lang file; the generator writes hex
  string lists and a wrapped SNBT compound.
- Added: a mandatory boss quest for every Age (338 quests); bosses picked from mods available in that Age.
- Fixed: JEI re-showed locked items; hidden items are now tracked per item.
- Fixed: `oalgocraft check` rejected namespaced ids; added `/oalgocraft dump`.
- Fixed: Ages of gravestone, lootr and nourished (Age 1), two recipes using items from a later Age, `ender_eye` ids.
- Fixed: clients timed out while JEI built its index on join; `oalgocraft-core` gives keep-alive a 120 s grace,
  and the server package sets `-Dneoforge.readTimeout=120` and `allow-flight=true`.
- Fixed: the attunement sigil read the height of unloaded chunks as the void and dropped players; it now loads the
  arrival chunk and builds a landing pad only over a real void column (in testing there was always terrain, so the
  pad itself was never needed).
- Fixed: stacks the Age lock drops (ejected or crafted) could despawn after 5 minutes; they now never despawn and skip
  the toss event, so no other mod can cancel the drop and lose them.
- Added: curated default keybinds (34 moves, `scripts/keybinds.py`, applied through Default Options).
- Changed: JEI tooltip search needs the `#` prefix (faster index build, less memory).
- Added: biome names for the 11 custom biomes (English and Italian).
- Title screen: the vanilla logo and splash no longer draw over the OalgoCraft logo; icon buttons keep their icons.
- Startup sound: unregistered client-only sound event (the registry is synced from the server) at full volume.
- Documentation: INSTALL, SERVER, ITEM_RESTRICTIONS; measured memory requirements.

## Testing pass 2 — 2026-12-12

- Fixed: the dedicated server's watchdog killed it during a login: the first chunks after a start or `/reload` stall
  the server for 30–80 s (Biolith indexing biome features). `server.properties` now ships `max-tick-time=180000`.
- Fixed: clients were still kicked with "Timed out" when JEI took 2.2 minutes on join. The core mod's keep-alive grace
  default and the server's `-Dneoforge.readTimeout` are now 300 s; two clients then stayed connected through 2.3 and
  2.5-minute builds.
- Fixed: the client log grew by 20 GLFW "Invalid key -1" errors a second: Effortless Building polls its radial-menu
  key every tick and the curated defaults left it unbound. It now defaults to Right Ctrl (`scripts/keybinds.py`);
  0 errors afterwards.
- Fixed: 867 JEI "broken recipe" errors (Iron's Spellbooks Arcane Anvil): Cataclysm Spellbooks' Technomancy Upgrade
  Orb points at an upgrade-orb type the mod doesn't ship; added `technomancy_power` in `kubejs/data`. 0 afterwards.
- Fixed: Open Parties and Claims was set to Argonauts guilds and Prometheus permissions, neither installed, so claims
  used OPAC's own parties instead of the FTB party; it now uses `ftb_teams` and `permission_api`.
- Fixed: Hexerei willow vines loot table (old shears condition), the Create Deco placard recipe (invalid ingredient)
  and Malum's grim talc milling recipe (pre-Create 6 output format), as overrides in `kubejs/data`.
- Changed: summoning the final boss no longer prints "Summoned new The Singularity" in chat.
- Added: `/oalgocraft dump` also writes item, block, entity, dimension and biome id lists.
- Test tools: `scripts/progression_test.py` (all 16 chapters over RCON), `scripts/team_test.py`,
  `scripts/audit_log.py` (groups log errors and sorts out the harmless ones); `launch_client.py` gives each client a
  private config copy (two instances sharing `config/` made Quark rewrite its config in a loop), records the real
  game PID and takes `--game-dir` and `--jvm-arg`; the window helpers only touch the client they launched.
- Verified in game: Age progression through all 16 chapters, the catalyst ritual and final boss, a new world created
  from the menu, two players sharing Age in an FTB party with login catch-up, and automation against the lock (see
  the README).

## Testing pass 3 (second PC) — 2026-12-12

- Rebuilt the pack on a second Windows PC from official downloads only and re-ran the offline checks, the unit tests
  and every in-game test of pass 2 there; the results match pass 2.
- Fixed: a player who died after finishing the Age of Singularity chapter could not use the Singularity Catalyst
  ("Complete the Age of Singularity chapter before using this catalyst.") until they logged out and back in. The
  unlock flag lived in the player's persistent data, which NeoForge doesn't copy to the respawned player; the core
  mod now copies it on `PlayerEvent.Clone`. Reproduced before the fix (unlock, die, respawn: refused) and checked
  after it (same steps: the catalyst goes on to the arena check).
- Verified: summoning the final boss shows only "The Singularity guardian has awakened." in chat.
- Fixed: `scripts/package.py` packed the Python bytecode caches (`scripts/__pycache__`) that running the scripts leaves
  behind; it now skips them.

## Pass 4: content, classes, performance and new mods — 2026-12-12

All in-game checks below ran on the second PC (dedicated server plus the production client).

- Added: the **Codex**, 7,049 optional quests in 162 chapters (one chapter group per Age) generated from the game's
  registries and recipes by `scripts/gen_codex.py`: crafting chains per mod, resources, a bestiary, an atlas of
  biomes and landmark structures, all in English and Italian. Verified: the chapter groups sync to the client and
  render in the quest book (English checked in game, Italian not).
- Added: **classes**. Six classes with skill trees from Pufferfish's Skills (`scripts/gen_classes.py`, see
  [CLASSES.md](CLASSES.md)); every finished Age grants 2 class points. Verified: points go 1, 3, 5 ... 33 over the
  16 chapters, `puffish_skills` admin commands add and reset points, and the skills screen opens with the tree.
- Added quality-of-life and performance mods: Almanac, Alternate Current, Attributes, Create Smart Bounds,
  Enchantment Descriptions, Explorer's Compass, Nature's Compass, Leaves Be Gone, Let Me Despawn, Overflowing Bars,
  Particle Core, Ping Wheel and Pufferfish's Skills.
- Added: **Chemica** 0.7.1 and **Create: Power Grid** 0.6.2, and replaced Create: The Factory Must Grow 1.2.0 with
  **TFMG Community Edition** 1.3.3a, its maintained fork (Chemica needs it, as does Create: High Technology).
  Chemica and Power Grid are Age 9, TFMG stays Age 8. Verified: the server and the client boot, the client joins,
  and the registry dump has the 352 new items; the recipe and log errors are the same as before the swap except as
  fixed below.
- Fixed: Chemica replaces 11 of Create's ore-crushing recipes (iron, gold, copper, redstone, emerald, lead, nickel
  ...) in the old 1.20 format, which Create 6 can't parse, so those ores could no longer be crushed at all; its
  caustic soda mixing recipe uses a fluid ingredient type NeoForge 21.1 doesn't have. `scripts/fix_chemica_recipes.py`
  writes the 12 recipes again in `kubejs/data` (Create's own recipe plus Chemica's by-product). Checked: the 12 parse
  errors are gone after a restart; the remaining recipe errors are the same 75 as before the new mods.
- Changed: Power Grid's circuit solver uses its Java backend. The native one ships no Windows library and logged an
  `UnsatisfiedLinkError` at every start before falling back to Java anyway.
- Added: **natural spawn gate**. A hostile mob from a mod whose Age is above the highest Age of the players within
  128 blocks no longer spawns naturally (`gate_natural_monster_spawns` in `ages.json`, on by default; vanilla and
  unmapped mods count as Age 1). `/oalgocraft spawncheck <entity> <player>` shows the decision. Verified at Age 1
  and Age 10 with six entity types, and by a census of every natural spawn for 2 minutes at night: at Age 1, 2 of 71
  hostile spawns were from a later Age, both Born in Chaos mobs that the mod itself spawns as "summoned" (maggots
  from dying zombies, baby spiders), which the gate leaves alone; at Age 16, 26 of 72 were.
- Fixed: The Hordes' `pauseEventServer = true` cancelled the whole world tick while no player was online (clock,
  entities, force-loaded chunks, block entities), not only the day cycle and hordes its description names. It is
  `false` now; hordes still follow player play time (`hordeEventByPlayerTime`), so nothing attacks an empty server.
  Verified: with nobody online the world clock runs and a force-loaded chunk ticks its entities (60 ticks of item
  age in 60 game ticks).
- Changed, from the mob study: the Age 12 Gatekeeper quest asks for the disc the Gatekeeper drops; the Age 16 kill
  quest only counts the guardian named "The Singularity" (an unnamed Ender Guardian no longer completes it);
  Deeper and Darker's Otherside is Age 11; ender pearls are Age 4 and glowstone dust Age 5; new worlds and the test
  server use `difficulty=normal`. Verified on the server: both quest tasks, and the item Ages with `oalgocraft check`.
- Performance: the core mod looks Ages up in a flat array and scans inventories every 4 ticks, staggered per player;
  server JVM profiles, storage settings and the GPU evaluation were measured with `scripts/bench_server.py`,
  `profile_server.py` and JFR. See [PERFORMANCE.md](PERFORMANCE.md) and [GPU_EVALUATION.md](GPU_EVALUATION.md).
- Test tools: `scripts/feature_test.py` (lock, classes, spawn gate, force-loading), a scroll op in
  `click_window.py`, `drop_mods.py` no longer re-resolves every mod (it used `fetch_mods.py resolve`, which picks the
  newest version of everything) and only unlocks the mods it drops.

## Not verified in-game

See the README's *Testing status and limits*: a survival playthrough, boss fights and balance, claiming quest rewards
from the quest book, Curios slots and AE2/RS autocrafting against the lock, the release archives on a clean PC,
Chemica and Power Grid machines in play, and the Italian quest text in game.
