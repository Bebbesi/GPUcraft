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

## Not verified in-game

See the README's *Testing status and limits*: survival playthrough, boss balance, catalyst ritual, multi-player teams, creating a singleplayer world from the menu, and machine automation remain untested.
