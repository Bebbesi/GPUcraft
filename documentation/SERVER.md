# Dedicated server

## Setup

1. Install Java 21.
2. Download the **NeoForge 21.1.268** installer from https://neoforged.net and run
   `java -jar neoforge-21.1.268-installer.jar --installServer` in an empty folder.
3. Extract `OalgoCraft-1.21.1-server.zip` into that folder: `mods/` (server-side jars only, client-only mods are
   already left out), `config/`, `defaultconfigs/`, `kubejs/`, plus a default `server.properties` and
   `user_jvm_args.txt`. Let them overwrite the installer's `user_jvm_args.txt`.
4. `user_jvm_args.txt` ships with `-Xms4G -Xmx8G -Dneoforge.readTimeout=120`. 6 GB is the minimum; keep the
   `readTimeout` line (see below).
5. `server.properties` ships with `allow-flight=true`. Keep it: jetpacks, flight spells, the Aether and
   dimension teleports otherwise get players kicked with "Flying is not enabled on this server" (seen in testing).
6. Start once with `run.bat` / `run.sh`, accept `eula.txt`, and start again.

The first start takes 2–3 minutes (about 370 mods). The server is ready when the log shows `Done (...)! For help, type "help"`.

## Things to know

- A joining client builds JEI's index for 30–40 s (up to ~2 minutes on a reconnect with little memory) and doesn't
  answer the server meanwhile. Vanilla kicks it with "Timed out" after 15–30 s; this happened in testing. The
  `oalgocraft-core` mod extends the keep-alive grace to 120 s (`-Doalgocraft.keepAliveSeconds=<n>` changes it), and
  `-Dneoforge.readTimeout=120` does the same for the network read timeout. With both, the test client stayed
  connected.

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

## Local test server (for pack developers)

`python scripts/setup_test_server.py` builds `_server/` from the pack, using hard links and junctions.
`python scripts/mc_server_test.py --fresh --cmd "oalgocraft dump"` starts it headless (offline mode, RCON on 25575),
runs the commands and summarises the errors in the log.
