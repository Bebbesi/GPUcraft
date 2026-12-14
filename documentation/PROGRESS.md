# OalgoCraft build status

## Completed

- Minecraft 26.4 / NeoForge 26.4.0.32-beta target (port in progress: [PORT_26_4.md](PORT_26_4.md)); instance with 428 mod jars in the source `mods/` directory (411 at the first test pass).
- Sixteen Age definitions and item-age mapping; new players start at Age 1. Player Age is server-authoritative and shared through the `oalgo_age` scoreboard objective.
- Six custom dimensions and Age travel attunements.
- Sixteen FTB Quests chapters and 338 quest definitions, each Age with a mandatory boss quest. Final quests depend on the chapter's mandatory quests and feed the team-aware Age unlock bridge.
- Custom tiered gear: 224 tools, weapons, and armor pieces; 11 custom material items; 24 relic/progression items; 259 item icons; 32 armor-layer textures.
- Core and client NeoForge mods compile and package. Client title art and one-time startup sound are included in the client jar.
- ComputerCraft, Nourished, Xaero maps, Gravestone, and Nyf's Spiders are present in the selected mod set.
- Dependency scan: 450 declared or nested mod IDs; no missing mandatory dependencies. Gear, quest, Age, and dimension static validators pass.
- `scripts/package.py` builds an install archive while leaving the source `mods/` folder untouched.

## Runtime tests (2026-12-12)

Dedicated test server + production client (official NeoForge installer) joined over the network, plus singleplayer.
Results are in the README's *Testing status and limits*. Java unit tests (`gw.cmd build`, 13 `AgeRulesTest` cases)
pass. Verified in the second pass: all 16 chapters raise the Age exactly once (`scripts/progression_test.py`), the
catalyst ritual and final boss, a new singleplayer world created from the menu, two players sharing Age and quests in
one FTB party with login catch-up (`scripts/team_test.py`), and Crafter/Deployer/dispenser automation against the
lock. Server and client logs were audited (`scripts/audit_log.py`); the real problems found were fixed (see the
changelog).

Third pass: the pack was rebuilt on a second Windows PC from official downloads (411 mods hash-checked, NeoForge
21.1.268 installer, Gradle 8.14.3, Minecraft libraries and assets) and everything above was run again there: the
offline validators, the unit tests, the server boot and registry dump, the 16-chapter progression test, the ritual
and final boss, automation against the lock, the two-player party test and a new world from the menu. The release
archives rebuilt there contain the same files. One bug was found and fixed: the final-boss unlock was lost on death
(see the changelog).

Fourth pass, on the second PC: the Codex (7,049 optional quests), classes (Pufferfish's Skills, 2 points per Age),
13 quality-of-life and performance mods, Chemica, Power Grid and TFMG Community Edition, and a natural spawn gate by
Age. `scripts/feature_test.py` (lock, classes, spawn gate, force-loading) and the 16-chapter progression test pass
with a client online; the Codex and the class tree render in game. Found and fixed: The Hordes froze the world while
the server was empty, Chemica broke 12 recipes (11 of them Create's ore crushing), and Power Grid tried a native
solver library that doesn't exist on Windows. Server JVM, storage and GPU options were measured (PERFORMANCE.md,
GPU_EVALUATION.md).

## Still open

- A survival playthrough (quest tasks other than the relic hand-ins were completed with the admin command), boss
  fights and balance (the final guardian takes ~7 HP per 500-damage hit).
- Claiming quest rewards from the quest book, AE2/RS autocrafting.
- The release archives on a clean PC and through the OalgoCraft Launcher.
- Chemica, Power Grid and TFMG machines in play; individual class skills; Italian quest text in game.
- Born in Chaos still spawns its maggots and baby spiders at any Age (they are "summoned", not natural spawns).
- Crash Assistant `help_link` is still `CHANGE_ME` (the pack author's support link).
