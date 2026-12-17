# sophisticated-core (`P3pp3rF1y/SophisticatedCore`) — MC 26.4 / NeoForge Port

- **Upstream:** `https://github.com/P3pp3rF1y/SophisticatedCore`
- **Base branch:** `26.3` (`5c0c737e`)
- **License:** All Rights Reserved (documentation-only `README.md`; no patch/jar/asset redistribution)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, JDK `25`, Gradle `9.9.4`, ModDevGradle `2.0.150`
- **Status:** **PASS** — `BUILD SUCCESSFUL in 35s` (`jar` + `publishToMavenLocal`; bundled in `Sophisticated-Suite-26.4.jar`, `0/0/0/0/0` GL, `GL11=0`)
- **Suite artifact:** `_build/port-26-jars/Sophisticated-Suite-26.4.jar` (`5,435,123` B, `4,006` entries, `1,759` classes, 3 mods: `sophisticatedcore`, `sophisticatedbackpacks`, `sophisticatedstorage`, sha256 `ad9199d4bf0284ca4c00a288ffac2c8b8e509d6b935f927e58bee74ee7e2e0de`)
- **MavenLocal:** `net.p3pp3rf1y:sophisticatedcore:26.4-1.5.48.-SNAPSHOT`
- **Bytecode GL/GLFW scan:** `0/0/0/0/0 GL11=0`

## Key Migrations (`26.3` -> `26.4`)
- **Build:** Upgraded wrapper to Gradle `9.9.4`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`; disabled unavailable `org.openrewrite.rewrite:7.35.0` & remote `code-quality.gradle`; excluded optional `compat/reliquary/**` (requires GitHub Packages auth).
- **Rendering/GUI:** `net.minecraft.client.renderer.RenderPipelines` -> `GuiPipeline` (`TEXTURED`/`DEFAULT`) and `pipeline.RenderPipelines`; `RenderPipeline` pkg move to `com.mojang.blaze3d.pipeline.RenderPipeline`; `RenderSetup.builder(stage -> ...)`; `extractRenderState`/`extractBackground`/`extractContents`/`extractLabels` single-arg `GuiGraphicsExtractor` using `mouseX()`/`mouseY()`/`partialTicks()`; `WidgetBase`/`Tab`/`SettingsTabControl`/`InventoryScrollPanel` `narrationPriority(NarrationTrigger)`; `CorrelatedCraftingReiLayout.VariantWidget` overload; `tooltip(..., 0)`; dropped `ClientHooks.getTooltipFont` & `IClientItemExtensions.getFont`.
- **Screens/Slots:** `Slot` & `ResourceHandlerSlot` constructors migrated to include `Slot.Section`; `StorageScreenBase` & `SettingsScreen` migrated to `getRawHoveredSlot()` and local `hoveredSlot`/`lastClickSlot`/`isQuickCrafting`/`customQuickCraftSlots` fields.
- **Fluids:** `FluidType.BUCKET_VOLUME` -> `FluidInstance.BUCKET_VOLUME`; `ModFluids` unified onto single `BaseFlowingFluid` with `Fluid.Properties.of()` & `ExtendedFluidProperties`; `RegisterFluidModelsEvent.register(fluid, unbaked)`; `FluidTooltipHelper` uses `fluid.getHoverName()` and `builtInRegistryHolder().is(...)`.
- **Misc API:** `Mth.clamp` -> `Math.clamp`; `MouseHandler.xpos()/ypos()` -> `getScaledXPos/YPos(window)`; `SimpleSoundInstance.forUI(Holder, float, float)`; `ColorHelper.getTextureDiffuseColor(DyeColor)`; `Holder.getKey()` -> `unwrapKey().orElseThrow()`; `ControllerBlockEntityBase.getUpdateTag(HolderGetter.Provider)`; `Registries.CREATIVE_MODE_TAB` directly; `DataGenerators.gatherData` disabled (datagen only).

## Caveats
- **Client Registrations (`ClientEventHandler`):** `ClientRegistries.PARTICLE_PROVIDER` -> `ModParticles::registerProviders`; `ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE` -> `sophisticatedcore:ender_linker_bound` (`EnderLinkerBound.MAP_CODEC`); `RegisterRenderPipelinesEvent.registerStaticPipeline(BlockHighlightRenderHelper.THICK_HIGHLIGHT_PIPELINE, RenderPassLayouts.COLOR_DEPTH)`; `RegisterFluidModelsEvent` registers `ModFluids.XP_STILL` still/flowing textures (`xp_still`, `xp_flowing`) and tint (`0xD9FFFFFF`), replacing removed `IClientFluidTypeExtensions`.
- `compat/reliquary/**` excluded due to GitHub Packages auth requirement.
