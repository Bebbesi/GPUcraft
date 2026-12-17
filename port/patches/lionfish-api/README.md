# lionfish-api (Lionfish API) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream source:** `https://github.com/lender544/Lionfish-API` (updated to `lionfishapi-3.1.jar` NeoForge 1.21.1 baseline per `modlist.lock.json`, license: `LGPL-3.0-only`)
- **Artifact:** `lionfishapi-26.4-3.1.jar` (`com.github.L_Ender:lionfishapi:26.4-3.1`, published to `mavenLocal()`)
- **Patch diff:** `changes.patch.txt`
- **GL/GLFW scan (`scan_gl.py`):** `0/0/0/0/0 GL11=0`

## Summary of 26.4 Changes
- Migrated build to `net.neoforged.moddev:2.0.150` (`validateAccessTransformers = true`), NeoForge `26.4.0.32-beta`, Java 25, Gradle `9.4.1`/`8.x` toolchain.
- Cleared stale 1.20.1 SRG entries in `META-INF/accesstransformer.cfg` and updated `META-INF/neoforge.mods.toml` for NeoForge `26.4.0` / MC `[26.4,26.5)`.
- Updated `EntityMixin` (`StandOnFluidEvent` hook on `Entity.move` `collide(Vec3)`): dropped stale hardcoded `index = 3` (which points to `ProfilerFiller` in 26.4) in favor of `INVOKE_ASSIGN` on `Entity.collide(Vec3)` (`ordinal = 1`), updated `entity.level()` and `entity.resetFallDistance()`.
- Removed obsolete `ItemBlockRenderTypesMixin` (`ItemBlockRenderTypes` removed in MC 26.4; unused by Cataclysm).
- Decoupled `BasicEntityModel<T extends Entity>` from `EntityModel<S>` (which is now `EntityRenderState`-bound with `final root()` and `final renderToBuffer()`) while keeping its `RenderTypes::entityCutout`, `renderType`, `renderToBuffer`, and `setupAnim(T, ...)` API intact for Cataclysm's entity models; updated `AdvancedEntityModel#animate` for 26.4 `AnimationState.getTimeInMillis(ageInTicks)`.
- Migrated `ResourceLocation` -> `Identifier`, `PoseStack.mulPose` -> `PoseStack.rotate`, `RenderType` -> `net.minecraft.client.renderer.rendertype.RenderType`, `Minecraft.getTimer()` -> `getDeltaTracker()`, `Mth.clamp(float,...)` -> `Math.clamp`, `@EventBusSubscriber` (`Bus` removal), and `OptifineWarningScreen` (`GuiGraphicsExtractor`, `extractRenderState(GuiGraphicsExtractor)`, `TextAlignment.CENTER`, `ActiveTextCollector.ClickableStyleFinder`, `ClickEvent.OpenUrl`, `MouseButtonEvent`).
