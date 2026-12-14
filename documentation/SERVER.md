# Dedicated server

## OalgoCraft Server app (from a clone of the repository)

`Start OalgoCraft Server.bat` opens **OalgoCraft Server** (`serverlauncher/`), the [GPUcraft](https://github.com/Bebbesi/GPUcraft)
server manager adapted to this pack. It needs the .NET 8 Desktop Runtime (the SDK for the first build), Java 21 (a full JDK:
it builds `oalgocraft-core` from `modsrc/`) and Python 3.9+. The GitHub repository is private, so it works from a clone
(`git clone https://github.com/Bebbesi/oalgocraft.git`), not from a download link.

On the **Server** page, **Install / update OalgoCraft** sets up the server folder (default `_dedicated/`), then you
accept the EULA and press **Start server**. The app has a console for commands, a graceful stop, a dashboard with CPU,
RAM, players and GPU telemetry, the mods list, world selection and backups. Its differences from GPUcraft are listed in
[serverlauncher/README.md](../serverlauncher/README.md).

### The installer underneath: `scripts/server_loader.py`

The app's install button runs `python scripts/server_loader.py --dir <folder> --no-start`. The script also works on
its own, headless or on Linux (`./start-server.sh`), and then starts the server in the terminal as well. Every step is
skipped when it is already up to date (about 15 s of checks):

1. checks Java 21 or newer; with `--update` it runs `git pull --ff-only` on the clone first.
   With Java 25 or newer (`--java <path>`) it writes `-XX:+UseCompactObjectHeaders` into `user_jvm_args.txt`, which
   keeps about 8 % less live heap on the server (PERFORMANCE.md, RAM pass 4), and takes the flag out again when the
   server is started with Java 21, which refuses it. A `user_jvm_args.txt` you wrote yourself is never changed: the
   loader only warns if it has the flag and Java is older than 25. The OalgoCraft Server app still accepts Java 21
   only, so through the app the flag is never written;
2. installs NeoForge (the version in `scripts/modlist.lock.json`, now 21.1.268);
3. puts the server-side mods of the lock into `mods/`, checked against their sha hashes. It reuses `_build/cache` and
   `mods/` and downloads the rest from Modrinth and maven.ftb.dev. Jars it installed that left the lock are removed;
   jars you added yourself stay. `oalgocraft-core` is rebuilt with Gradle when its sources changed;
4. copies `config/`, `defaultconfigs/` and `kubejs/`: new files, and files the pack changed since the last install.
   Files the pack didn't change keep your edits and what mods rewrote themselves (FTB Quests saves its chapters, many
   mods reformat their configs). When the pack updates a file whose server copy differs, the server copy is saved
   first under `.oalgocraft-loader-backup/<date>/`. On the first run in a folder the loader did not install, every
   pack file counts as changed;
5. writes `server.properties` (only if missing) and `user_jvm_args.txt` (only if missing, or with `--xms`/`--xmx`);
6. without `--no-start`: asks once to accept the [Minecraft EULA](https://aka.ms/MinecraftEULA) (`--accept-eula`
   skips the question), then starts the server in the console. Type `stop` there to stop it.

The world, `server.properties`, ops, whitelist and bans are never touched. Options (all of them:
`python scripts/server_loader.py --help`):

| Option | Effect |
|---|---|
| `--dir <folder>` | install somewhere else than `_dedicated/` |
| `--update` | `git pull` the clone before installing |
| `--xmx 10` / `--xms 4` | heap in GB (default 2/8; 8 is the tested minimum) |
| `--restart` | restart after a crash (not after `stop`, nor after a crash within the first minute) |
| `--no-start` / `--start-only` | only install or update / only start |
| `--rebuild-core` | rebuild `oalgocraft-core` even when it looks current |

The loader's `server.properties` is the release one (online mode on, no RCON), not the test server's below.

## Setup (from the server zip)

1. Install Java 21 or newer. Java 25 is recommended: add `-XX:+UseCompactObjectHeaders` to `user_jvm_args.txt` for
   about 8 % less live heap. Only with Java 25 or newer; Java 21 refuses the flag and the server does not start, so
   the zip's file leaves it out.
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

OalgoCraft Server (above) is GPUcraft with the pack install built in; use it rather than stock GPUcraft. Stock GPUcraft
can still host the pack: its zip import only takes packs that contain a `run.bat`, and the OalgoCraft server zip has
none, so:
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
