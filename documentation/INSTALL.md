# Installing and launching OalgoCraft

## Requirements

- Minecraft Java Edition 1.21.1, **NeoForge 21.1.268**, Java 21 or newer (the official launcher and
  Prism/CurseForge/Modrinth App include Java 21).
- **Java 25 is recommended**: with the JVM flag `-XX:+UseCompactObjectHeaders` the game keeps about 0.5 GB less in
  memory (documentation/PERFORMANCE.md, RAM pass 4). The OalgoCraft Launcher adds the flag by itself when it finds
  Java 25 or newer. In other launchers add it to the JVM arguments by hand, **only with Java 25 or newer**: Java 21
  refuses the flag and the game does not start.
- Memory (measured on the test build, about 410 mods): **8 GB** (`-Xmx8G`) to join a server, **10 GB** (`-Xmx10G`) for
  singleplayer (the world runs in the same process). With 5 GB the game ran out of memory while JEI built its index.
  The PC needs about 2 GB of RAM more than the heap: about 10 GB for `-Xmx8G`, 12 GB for `-Xmx10G`.
- The OalgoCraft Launcher has a memory slider, 8 GB by default, from 4 GB up to the PC's RAM minus 2 GB. Set it to 10 GB
  for singleplayer.
- About 2 GB of disk space for the instance.

## Client: Prism Launcher / MultiMC (recommended)

1. *Add Instance* → Minecraft **1.21.1** → loader **NeoForge 21.1.268**.
2. *Edit* → *Settings* → *Java*: Maximum memory 8192 MB (10240 MB for singleplayer). With Java 25 or newer, choose
   it under *Java installation* and add `-XX:+UseCompactObjectHeaders` to the JVM arguments.
3. *Open folder*. In the instance's `minecraft/` folder (`.minecraft/`), extract `OalgoCraft-1.21.1-client.zip` so that
   `mods/`, `config/`, `defaultconfigs/` and `kubejs/` sit directly inside it.
4. Start the instance.

## Client: official launcher

1. Run the NeoForge 21.1.268 installer (https://neoforged.net) → *Install client*.
2. In the launcher create an *Installation* with version `neoforge-21.1.268`, choose a separate *Game directory*
   (for example `%APPDATA%\.minecraft-oalgocraft`) and under *More options* set `-Xmx8G` (`-Xmx10G` for singleplayer) in the JVM arguments. With Java 25 or newer installed, point *Java executable*
   at it and also add `-XX:+UseCompactObjectHeaders`.
3. Extract `OalgoCraft-1.21.1-client.zip` into that game directory and start.

## What to expect on the first launch

- Loading takes 2–4 minutes.
- On the title screen you'll hear the OalgoCraft startup sound (PEGI18) once per launch. The title screen has the
  OalgoCraft logo, an animated background and custom buttons.
- In a world: open the FTB Quests book (the button at the top-left of the inventory, or the item) and start from the
  *Primitive Age* chapter. Xaero's Minimap is on screen (`M` opens the World Map, `Y` the minimap settings). The *Nutrition* screen
  (Nourished, `J`) shows Dairy, Fruit, Grain, Protein and Vegetable.
- On the first join to a server, or when a world loads, JEI builds its recipe index for 30–40 seconds; the game
  can look frozen meanwhile. That is expected.

## Keybinds

Many mods use the same default keys (R, V, G, H...), so the pack moves the colliding ones through the Default Options
mod (`config/defaultoptions/keybindings.txt`): on a fresh instance no two actions that work in the
world share a key. Keys
that only work in a menu, a vehicle, or with a specific item or armor equipped may still share a key with a gameplay
action; that is how those mods are designed. The main moves:

| Action | Key |
|---|---|
| Iron's Spellbooks spell wheel | `Alt+R` (Point Blank keeps `R` for reload) |
| Simple Voice Chat menu | `Alt+V` (Iron's Spellbooks keeps `V` for casting) |
| Open Parties and Claims party screen | `Alt+G` (Curios keeps `G`) |
| Mekanism HUD toggle | `Alt+H` (Accessories keeps `H`) |
| Xaero new waypoint | `Alt+N` (Mekanism item mode keeps `N`) |
| Immersive Engineering magnet | `Alt+S` (`S` is walk backwards) |
| Nourished diet edit mode | `Alt+J` |
| Quark: variant selector / lock rotation / change hotbar | `Ctrl+R` / `Alt+K` / `Alt+Z` |
| Jetpacks (both jetpack mods) | engine `Alt+E` / `Ctrl+G`, hover `Alt+O` / `Ctrl+H`, throttle `Alt+,` `Alt+.` |
| MekaSuit head/chest/legs/feet modes | unbound: use the Module Tweaker (`\`) |

The full list is in `scripts/keybinds.py`. Default Options does not change an existing `options.txt`; to apply the
list to yours run `python scripts/keybinds.py apply <path to options.txt>`.

## Multiplayer

Players connect to a server with the same client zip. Rules and Ages come from the server, so no extra setup is
needed. For the server see [SERVER.md](SERVER.md).

## Updating

Replace `mods/`, `kubejs/` and `config/ftbquests/` with those from the new zip. Keep `saves/` and your `options.txt`. Check `documentation/CHANGELOG.md` for changes to the Age rules.
