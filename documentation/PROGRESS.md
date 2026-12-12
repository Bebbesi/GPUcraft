# OalgoCraft build status

## Completed

- Minecraft 1.21.1 / NeoForge 21.1.268 instance with 411 mod jars in the source `mods/` directory.
- Sixteen Age definitions and item-age mapping; new players start at Age 1. Player Age is server-authoritative and shared through the `oalgo_age` scoreboard objective.
- Six custom dimensions and Age travel attunements.
- Sixteen FTB Quests chapters and 338 quest definitions, each Age with a mandatory boss quest. Final quests depend on the chapter's mandatory quests and feed the team-aware Age unlock bridge.
- Custom tiered gear: 224 tools, weapons, and armor pieces; 11 custom material items; 24 relic/progression items; 259 item icons; 32 armor-layer textures.
- Core and client NeoForge mods compile and package. Client title art and one-time startup sound are included in the client jar.
- ComputerCraft, Nourished, Xaero maps, Gravestone, and Nyf's Spiders are present in the selected mod set.
- Dependency scan: 450 declared or nested mod IDs; no missing mandatory dependencies. Gear, quest, Age, and dimension static validators pass.
- `scripts/package.py` builds an install archive while leaving the source `mods/` folder untouched.

## Runtime tests (2026-12-12)

Dedicated test server + production client (official NeoForge installer) joined over the network. Results are in the
README's *Testing status and limits*. Java unit tests (`gw.cmd test`, 11 `AgeRulesTest` cases) pass.

## Still open

- Creating a singleplayer world from the menu (opening an existing world in singleplayer with 10 GB was tested).
- Survival playthrough, boss balance, the catalyst ritual, multi-player teams, machine automation bypasses.
