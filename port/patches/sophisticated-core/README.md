# sophisticated-core (`P3pp3rF1y/SophisticatedCore`) — MC 26.4 / NeoForge Port

- **Upstream:** `https://github.com/P3pp3rF1y/SophisticatedCore`
- **Base branch:** `26.3` (`5c0c737e`)
- **License:** All Rights Reserved (PR-ready patch only; do not redistribute jar/assets)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, JDK `25`, Gradle `9.9.4`, ModDevGradle `2.0.150`
- **Status:** **PASS** — `BUILD SUCCESSFUL in 1m 34s` (`jar` + `publishToMavenLocal`)
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\sophisticatedcore-26.4-1.5.48.-SNAPSHOT.jar` (1,944,536 B, 871 classes)
- **MavenLocal:** `net.p3pp3rf1y:sophisticatedcore:26.4-1.5.48.-SNAPSHOT`
- **Bytecode GL/GLFW scan:** `0` `org/lwjgl/opengl/`, `0` `org/lwjgl/glfw/`, `0` `GlStateManager`
- **Patch:** `changes.patch.txt` (121,561 B, 2,091 lines, UTF-8 no BOM, `NUL=False`, relative paths)

## Key Migrations (`26.3` -> `26.4`)
- **Build:** Upgraded wrapper to Gradle `9.9.4`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`; disabled unavailable `org.openrewrite.rewrite:7.35.0` & remote `code-quality.gradle`; excluded optional `compat/reliquary/**` (requires GitHub Packages auth).
- **Rendering/GUI:** `net.minecraft.client.renderer.RenderPipelines` -> `GuiPipeline` (`TEXTURED`/`DEFAULT`) and `pipeline.RenderPipelines`; `RenderPipeline` pkg move to `com.mojang.blaze3d.pipeline.RenderPipeline`; `RenderSetup.builder(stage -> ...)`; `extractRenderState`/`extractBackground`/`extractContents`/`extractLabels` single-arg `GuiGraphicsExtractor` using `mouseX()`/`mouseY()`/`partialTicks()`; `WidgetBase`/`Tab`/`SettingsTabControl`/`InventoryScrollPanel` `narrationPriority(NarrationTrigger)`; `CorrelatedCraftingReiLayout.VariantWidget` overload; `tooltip(..., 0)`; dropped `ClientHooks.getTooltipFont` & `IClientItemExtensions.getFont`.
- **Screens/Slots:** `Slot` & `ResourceHandlerSlot` constructors migrated to include `Slot.Section`; `StorageScreenBase` & `SettingsScreen` migrated to `getRawHoveredSlot()` and local `hoveredSlot`/`lastClickSlot`/`isQuickCrafting`/`customQuickCraftSlots` fields.
- **Fluids:** `FluidType.BUCKET_VOLUME` -> `FluidInstance.BUCKET_VOLUME`; `ModFluids` unified onto single `BaseFlowingFluid` with `Fluid.Properties.of()` & `ExtendedFluidProperties`; `RegisterFluidModelsEvent.register(fluid, unbaked)`; `FluidTooltipHelper` uses `fluid.getHoverName()` and `builtInRegistryHolder().is(...)`.
- **Misc API:** `Mth.clamp` -> `Math.clamp`; `MouseHandler.xpos()/ypos()` -> `getScaledXPos/YPos(window)`; `SimpleSoundInstance.forUI(Holder, float, float)`; `ColorHelper.getTextureDiffuseColor(DyeColor)`; `Holder.getKey()` -> `unwrapKey().orElseThrow()`; `ControllerBlockEntityBase.getUpdateTag(HolderGetter.Provider)`; `Registries.CREATIVE_MODE_TAB` directly; `DataGenerators.gatherData` disabled (datagen only).

## Caveats
- Not yet runtime-tested on a dedicated server/client.
- `ClientEventHandler.registerConditionalItemModelProperties`, `registerFluidClientExtension`, `ModParticles.registerFactories` (`RegisterParticleProvidersEvent` removed), and `registerRenderPipelines` (`registerStaticPipeline` needs `RenderPassLayout`) are stubbed out pending upstream 26.4 equivalents.
- `compat/reliquary/**` excluded due to GitHub Packages auth requirement.
