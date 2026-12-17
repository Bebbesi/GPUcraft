# irons-spells-incantation (Voice Spells / Incantation) — MC 26.4 / NeoForge 26.4.0.32-beta

- **Mod ID:** `incantation`
- **Mod Version:** `0.10.6+26.4-neoforge`
- **License:** MIT
- **Status:** PORTED (`BUILD SUCCESSFUL`, `GL_SCAN=0/0/0/0/0 GL11=0`)
- **Output Jar:** `incantation-0.10.6+26.4-neoforge.jar`
- **Source Build Task:** `:26.4-neoforge:jar` (`irons-spells-incantation`)

## Summary of Port Changes
- Added Stonecutter `26.4-neoforge` target (`settings.gradle.kts`, `stonecutter.gradle.kts`, `versions/26.4-neoforge/gradle.properties`) and updated `build.neoforge.gradle.kts` to NeoForge ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, JDK 25, JNA `5.19.1-mojang`.
- Migrated `ResourceLocation` -> `Identifier`, `ModConfig.Type.SERVER` -> `ModConfig.Type.SYNCED`, `FMLEnvironment.dist` -> `FMLEnvironment.getDist()`, and NeoForge networking to `ClientPacketDistributor.sendToServer`.
- Updated `VoiceCastTrigger` / `ModTriggers` to `net.minecraft.advancements.triggers.*`, `LootItemCondition.CODEC`, and `Optional<Holder<LootItemCondition>>` player field.
- Updated `VoiceSpellsCommands` permission check to `Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER))`.
- Updated `Player` / `Minecraft` / `ServerLevel` calls (`player.level().getServer()`, `player.isSwinging()`, `mc.gui.screen()`, `mc.gui.hud.isHidden()`, `mc.setScreenAndShow(...)`, `sendOverlayMessage`/`sendSystemMessage`, `SimpleSoundInstance.forUI(..., 1.0F, 1.0F)`).
- Migrated client rendering and all 11 GUI screens + HUD overlay to MC 26.4 (`GuiGraphicsExtractor`, `GuiPipeline.TEXTURED`, `Button.Plain`, `InputWithModifiers`/`MouseButtonEvent`, `HudLayer` via `RegisterHudLayersEvent`, `KeyMapping.Category` via `RegisterKeyMappingsEvent.registerCategory`, `InputConstants.Type.KEYBOARD`, `Theme.Label`).
- Verified zero legacy OpenGL usage via `scan_gl.py` (`GL_SCAN=0/0/0/0/0 GL11=0`).
