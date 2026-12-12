# Dedicated server

## Setup

1. Install Java 21.
2. Download the **NeoForge 21.1.268** installer from https://neoforged.net and run
   `java -jar neoforge-21.1.268-installer.jar --installServer` in an empty folder.
3. Extract `OalgoCraft-1.21.1-server.zip` into that folder: `mods/` (server-side jars only, client-only mods are
   already left out), `config/`, `defaultconfigs/`, `kubejs/`, plus a default `server.properties` and
   `user_jvm_args.txt`. Let them overwrite the installer's `user_jvm_args.txt`.
4. `user_jvm_args.txt` ships with `-Xms2G -Xmx8G`, tuned G1 settings and `-Dneoforge.readTimeout=300`. `-Xmx8G` is
   the minimum: 6 GB ran out with several players joining at once. The heap starts at 2 GB and grows only when needed. Keep the `readTimeout` line (see below). The
   measurements behind these values, and when ZGC is worth it, are in [PERFORMANCE.md](PERFORMANCE.md).
5. `server.properties` ships with `allow-flight=true`. Keep it: jetpacks, flight spells, the Aether and
   dimension teleports otherwise get players kicked with "Flying is not enabled on this server" (seen in testing).
   It also sets `max-tick-time=180000`: the first chunks generated after a start or `/reload` block the server for
   30–80 s while Biolith indexes the biome features of this many worldgen mods, and with the vanilla 60 s the
   watchdog crashed the test server during a login.
6. Start once with `run.bat` / `run.sh`, accept `eula.txt`, and start again.

The first start takes 2–3 minutes (about 370 mods). The server is ready when the log shows `Done (...)! For help, type "help"`.

## Things to know

- A joining client builds JEI's index for 30–40 s, and for over 2 minutes on a slow or busy PC (2.2 minutes measured
  with two clients and the server on one machine), and doesn't answer the server meanwhile. Vanilla kicks it with
  "Timed out" after 15–30 s, and JEI rebuilds on every join, so a slow PC would never get in. The `oalgocraft-core`
  mod extends the keep-alive grace to 300 s (`-Doalgocraft.keepAliveSeconds=<n>` changes it), and
  `-Dneoforge.readTimeout=300` does the same for the network read timeout. With 120 s a client was kicked after a
  2.2-minute JEI build; with 300 s see the README's *Testing status and limits*. The cost: a client that really
  dropped stays listed as online for up to 5 minutes.

- Player Ages are stored in the world's scoreboard (`oalgo_age`). Back up `world/` like any other server.
- `config/oalgocraft/ages.json` and `config/oalgocraft/age_unlock_quests.json` are read at startup. Clients receive the
  rules automatically, so players don't need to install any config.
- Quests are in `config/ftbquests/quests/`. Edit them through `quests/content/*.json` + `scripts/gen_quests.py` (see
  [QUESTS.md](QUESTS.md)), not by hand.
- Teams: players who join the same FTB team (`/ftbteams party create`, `/ftbteams party invite`) share quest progress
  and therefore their Age.
- Useful commands for operators are listed in [ITEM_RESTRICTIONS.md](ITEM_RESTRICTIONS.md).
- Known harmless startup errors: missing loot tables for optional mods in Steam 'n' Rails, Supplementaries'
  faucet/rubber compat, a few recipes from mods for absent integrations (ProductiveBees, Primity, Hexerei loot),
  mixin warnings "Error loading class" for optional targets, Curios "example" slot.

## Using GPUcraft

[GPUcraft](https://github.com/Bebbesi/GPUcraft) can host this server. Its zip import only takes packs that contain a
`run.bat`, and the OalgoCraft server zip has none, so:
1. Install the server with GPUcraft, using NeoForge **21.1.268**.
2. Stop the server.
3. Extract `OalgoCraft-1.21.1-server.zip` over the server folder.

GPUcraft's memory setting rewrites only `-Xms`/`-Xmx` in `user_jvm_args.txt`; the G1 and `readTimeout` lines stay.
Don't let it install WGAccel (its CPU-only mode still loads WGAccel's CPU changes) until the trial in
[GPU_EVALUATION.md](GPU_EVALUATION.md#2a-wgaccel-an-existing-gpu-world-generation-mod-found-2026-12-12-not-yet-trialled)
has been run.

## Pre-generating the world

Generating new terrain is the most expensive thing the server does: about 15 chunks per second on an 8-core
Ryzen 7 9700X (see PERFORMANCE.md). Generate the area players will explore before they arrive, with Chunky (included):

```
chunky radius 2000
chunky start
```

Chunky uses every core and can be paused (`chunky pause`) and resumed (`chunky continue`). A 2,000-block radius is
62,500 chunks, which takes roughly 70 minutes on that machine.

## Local test server (for pack developers)

`python scripts/setup_test_server.py` builds `_server/` from the pack, using hard links and junctions.
`python scripts/mc_server_test.py --fresh --cmd "oalgocraft dump"` starts it headless (offline mode, RCON on 25575),
runs the commands and summarises the errors in the log.
