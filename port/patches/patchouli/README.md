# Patchouli (Minecraft 26.4 / NeoForge 26.4.0.32-beta)

- **Upstream:** `VazkiiMods/Patchouli` (`26.1` branch baseline), version `26.4-94`
- **License:** `CC-BY-NC-SA-3.0` (non-OSS license: source patch diff intentionally omitted per repo policy)
- **Built Artifact:** `Patchouli-26.4-94-NEOFORGE.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`) + `mavenLocal()` `vazkii.patchouli:patchouli-neoforge:26.4-94`
- **Key 26.4 Changes:**
  - Updated Gradle/MDG toolchain (`2.0.150`, MC `26.4`, NeoForm `26.4-1`, NeoForge `26.4.0.32-beta`, Java `25`), dropped Fabric module for NeoForge 26.4 target, wired live JEI 26.4 jar.
  - Migrated RenderPipelines -> `GuiPipeline`, `Minecraft.screen`/`setScreen`/`getToastManager()` -> `mc.gui.*`, `KeyEvent.scancode()` -> `keycode()`, `AbstractWidget.isHoveredOrFocused()` -> `isHovered() || isFocused()`.
  - Migrated `PictureInPictureRenderer<MultiblockPiPRenderState>` (`renderToTexture(..., SubmitNodeCollector)`, `lighting()`, `Vec3.atCenterOf`), removed obsolete `AccessorMultiBufferSource` and `GhostBuffers`, migrated `MultiblockVisualizationHandler` to `SubmitNodeCollector`, `SubmitCustomGeometryEvent`, and `Holder.direct(SoundEvent)`.
  - Migrated criteria triggers (`net.minecraft.advancements.triggers.*`), `LootItemCondition.CODEC`, `ContextMap.builder().set(...)`, `VanillaRegistries.createWorldLookup()`, `RegisterHudLayersEvent`/`VanillaHudLayers`, `RegisterEvent` for `ClientRegistries.*`, `Prediction.SERVER_ONLY`, and `GuiGraphicsExtractor` methods (`extractRenderState`, `extractBackground`, `tooltip` 7th arg).
  - Pre-boot audit fix: replaced `com.mojang.brigadier.arguments.IntegerArgumentType` with `net.minecraft.commands.arguments.IntegerArgument`, `.requires(...)` lambda with `Commands.hasPermission(...)`, and `.suggests(...)` lambda with `SuggestionProviders.serverOnly(...)` in `OpenBookCommand`.
  - Client Vulkan fix: migrated `MixinInventoryScreen` (`patchouli_xplat.mixins.json`) target from `InventoryScreen` to `AbstractRecipeBookScreen` (`init()V` with `instanceof InventoryScreen` guard) matching MC `26.4` inheritance where `InventoryScreen` inherits `init()` from `AbstractRecipeBookScreen`.
  - Early-crash NPE guard: added defensive null/Throwable guards (`mc == null || mc.gui == null`, `book`/`contents`/`entry` null checks) in `BookCrashHandler.appendToCrashReport`/`get` so early `Minecraft.<init>` crashes write `crash-reports/` cleanly before `mc.gui` or Patchouli books are initialized.
