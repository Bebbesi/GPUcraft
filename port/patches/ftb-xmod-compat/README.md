# FTB XMod Compat — Minecraft 26.4 Port Assessment

- **Upstream repo:** `https://github.com/FTBTeam/FTB-XMod-Compat`
- **Most recent branch found:** `1.21.11/dev` (**no `26.x` branch exists upstream yet**)
- **License:** All Rights Reserved (PR-ready patch only; do not redistribute jar/assets)
- **Status:** **BLOCKED_DEPS_AND_BRANCH** (no jar emitted)

## Blockers

1. **No `26.x` branch yet** — `1.21.11/dev` still uses `architectury-loom` `1.13-SNAPSHOT`, `architectury-api` `19.0.1`, Java `21`, and `shadow` `7.1.2`.
2. **Hard compile-time dependencies unavailable on MC 26.4** (in `neoforge/build.gradle`):
   - `dev.ftb.mods:ftb-quests-neoforge` (blocked — see `port/patches/ftb-quests/README.md`)
   - `dev.ftb.mods:ftb-chunks-neoforge`
   - `dev.ftb.mods:ftb-ranks-neoforge`
   - `dev.ftb.mods:ftb-essentials-neoforge`
   - `dev.ftb.mods:ftb-filter-system-neoforge`
   - `me.shedaniel:RoughlyEnoughItems-neoforge`
   - `dev.latvian.mods:kubejs-neoforge`
   - `curse.maven:magic_coins`
   - `net.darkhax.gamestages:GameStages-Forge-1.20.1`

## Recommended Next Step

Port after `FTB-Quests`, `FTB-Chunks`, `FTB-Ranks`, `FTB-Essentials`, and `FTB-Filter-System` have `26.x` branches upstream.
