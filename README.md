# OalgoCraft

OalgoCraft is a Minecraft 1.21.1 NeoForge pack built around sixteen Age chapters, survival and technology progression, exploration dimensions, and server-side item access rules.

## Install the client

1. Install Java 21 and Minecraft **1.21.1** with **NeoForge 21.1.268** in your launcher.
2. Create a fresh instance for that game and loader version, then close the launcher.
3. Extract `OalgoCraft-1.21.1-client.zip` into the instance's game directory so that `mods`, `config`, and `kubejs` sit directly inside it. Use a clean instance to avoid conflicting old configs.
4. Give the instance 8 GB of memory (10 GB for singleplayer) and start it. Details: [INSTALL.md](documentation/INSTALL.md).

For a dedicated server use `OalgoCraft-1.21.1-server.zip` (server-side jars only, with tested `server.properties` and `user_jvm_args.txt` defaults). See [SERVER.md](documentation/SERVER.md).

## OalgoCraft Launcher

Run [Start OalgoCraft Launcher.bat](<Start OalgoCraft Launcher.bat>) to open the minimal Windows launcher. It starts the prepared `_client` installation, supports Microsoft and offline sign-in with one active account, and can check or restore local pack files. See [launcher/README.md](launcher/README.md) for requirements and behavior.

## The Ages

The player begins in Age 1, Primitive. Each Age has an FTB Quests chapter with mandatory and optional quests. The final quest depends on all mandatory quests for that chapter; completing it advances the player's server-side Age. FTB team progress advances online teammates, and the login check reconciles players who were offline when their team finished. Age 16's chapter unlocks the Singularity encounter, which requires the catalyst, all sixteen relics, and the Age 16 arena.

The current chapters contain **338 quests** total. Every Age ends with a mandatory boss quest (Ravager, Evoker, Elder Guardian, Yeti, Frostmaw, Wither, Wilden Chimera, Ferrous Wroughtnaut, Overgrown Colossus, Ender Dragon, Warden, Gatekeeper, Night Lich, Chaos Guardian, Ignis) and Age 16 ends with "The Singularity" (a 4000 HP Ender Guardian) summoned by the catalyst. The six custom dimensions are `oalgocraft:age07`, `age09`, `age13`, `age14`, `age15`, and `age16`; other Ages use dimensions supplied by the included mods.

## Progression systems

- `config/oalgocraft/ages.json` is the central item and dimension age map. Unmapped items use the configured Age 16 fallback.
- The core mod stores player Age in the server scoreboard objective `oalgo_age`, syncs it to the client, gates pickup/use/attack/block breaking/dimension travel, checks crafting output, blocks direct container clicks on locked stacks, ejects locked inventory stacks, masks names and tooltips, and hides future-age items in JEI.
- KubeJS adds 224 tools, weapons, and armor pieces, material items, Age relics, attunements, a guide, and the final catalyst. Textures are original pixel art generated from local templates.
- ComputerCraft is assigned to Age 11. Nourished is included with its nutrition HUD and five food groups enabled. Xaero's maps, Gravestone, and Nyf's Spiders are also in the mod selection.
- The client mod draws the OalgoCraft title screen and plays the supplied `PEGI18.mp3` audio after conversion to Minecraft's supported Ogg format, once per client process.

## Maintaining the pack

- Read [Adding items and Age rules](documentation/ADDING_ITEMS.md) before assigning new items.
- Read [Quest authoring](documentation/QUESTS.md) before editing chapter content.
- [GEAR.md](documentation/GEAR.md) records item counts, tier design, and the KubeJS API checks.
- [CHANGELOG.md](documentation/CHANGELOG.md) records the current implementation.
- Run `python scripts/validate_ages.py`, `python scripts/check_gear.py`, `python scripts/check_quest_content.py`, `python scripts/check_dimensions.py`, and `python scripts/check_deps.py mods` for offline checks.
- Build the Java modules from `modsrc/oalgocraft-core` and `modsrc/oalgocraft-client`. `python scripts/package.py` assembles a fresh install archive without writing to the source `mods/` folder.

## Testing status and limits

Tested on 2026-12-12 with a dedicated server (offline mode, RCON) and the production NeoForge client from the official
installer, 411 jars, joining over the network. Verified in-game:

- Server and client boot without KubeJS or OalgoCraft errors; 16 Ages, 267 item rules, 33 patterns, 8 tags, 205
  namespaces and 27 dimensions load, and the client receives the rules from the server.
- Title screen: OalgoCraft logo, background and buttons; the PEGI18 sound plays once per launch (log line).
- Item lock: a Diamond Pickaxe (Age 5) and a Bronze Sword (Age 4) given at Age 1 are ejected onto the ground (not
  deleted) and can't be picked back up; at Age 5 they stay. In a chest, a locked item shows **???** with "Requires the
  Iron Age", can't be taken, while an unlocked torch from the same chest can. JEI shows 104 pages at Age 1 and 853 at
  Age 16, updating live. Ejected stacks are marked never to despawn (`Age: -32768`).
- Crafting lock: at Age 1 a Cutting Board (Stone Age) appears as **???** in the crafting table result, but click,
  shift-click and Q all leave it there with the ingredients in the grid; at Age 2 the same craft works.
- Dimensions: the Nether is refused at Age 1 and allowed at Age 6; all six custom dimensions are reachable at Age 16;
  the attunement sigil carries the player to the Fractured Realm and back and lands them on solid ground.
- Quests: chapters, dependencies and translations load (776 objects, 1402 strings). Completing the Bronze Age
  prerequisites and handing in the relic raised the player from Age 4 to 5. The Age persisted across a server
  restart, and the login catch-up re-applied the Age from completed quests. The quest book opens in game with English
  titles and locked quests marked "Locked: uncompleted dependencies".
- All 16 boss entities used by the quests spawn; the final boss spawns with 4000 HP. Each mandatory boss can be reached
  at its own Age: their summon items and dimensions unlock by then, and `/locate` on the test world found every boss
  structure (Yeti hideout, Frostmaw, Wroughtnaut chamber, Colossus temple, ancient city, Lich tower, Starlight portal
  ruins with the Gatekeeper, Ignis' burning arena); Draconic Evolution's Chaos Island generated in the End at
  (10000, 0) alongside Nullscape and Enderscape. Overworld structures can be several kilometres away (the Colossus
  temple was 10.5 km out).
- Nutrition screen (J) and HUD with Fruits, Vegetables, Proteins, Grains, Dairy; Xaero's minimap and World Map (M);
  Jade; a death produced a Gravestone obituary and a death marker.
- Keybinds: on a fresh instance Default Options applied all 124 curated defaults and no two in-world actions share a
  key (`scripts/keybinds.py check`); in-game messages show the new keys ("Press ALT + V").
- Singleplayer: with 10 GB the integrated server opened the test world, JEI built in 30 s, and the player's Age was
  restored ("You have entered the Iron Age").

Problems found and fixed while testing: server crash from a core mixin, a fatal KubeJS startup error, quest
dependencies and translations not loading, JEI re-showing locked items, clients kicked with "Timed out" during the
first JEI build and with "Flying is not enabled", the sigil dropping players into the void, 14 keybind collisions,
missing biome names, and the title layout.

Not tested: playing through the Ages in survival, actual boss fights and their balance, the final catalyst ritual
(the summon command itself was tested), two or more players in one FTB team, creating a singleplayer world from the menu (new worlds were
generated by the dedicated server), and automation. The lock covers player actions and container clicks, but not every third-party machine
recipe or automated transfer (pipes, AE2/RS autocrafting); treat machine automation as a possible bypass.
