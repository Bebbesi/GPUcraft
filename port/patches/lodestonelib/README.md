# Lodestone (`team.lodestar.lodestone`) — MC 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream Repository:** `LodestarMC/Lodestone`
- **Upstream Tag / Version:** `1.8.2`
- **License:** `LGPL-3.0-only`
- **Target Runtime:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, MDG `2.0.150`, Java `25`, Gradle `9.4.1`
- **Output Artifact:** `lodestone-26.4-1.8.2.jar` (published to `mavenLocal()` as `team.lodestar.lodestone:lodestone:26.4-1.8.2`)
- **GL Scan (`scan_gl.py`):** `GL_SCAN=0/0/0/0/0 GL11=0`

## Port Summary

1. **Build & Toolchain:** Updated `gradle.properties` and `build.gradle.kts` for MC `26.4`, NeoForge `26.4.0.32-beta`, MDG `2.0.150`, Java `25`, Curios `18.0.0-beta.2+26.4`, and removed legacy Parchment mappings.
2. **Rendering, Shaders & Post-Processing (RenderPearl / RenderPipelines):**
   - Migrated all shaders to GLSL `#version 330` with shared UBO uniform layout (`assets/lodestone/shaders/include/lodestone_uniforms.glsl`, `LodestoneBindGroupLayouts`) and removed legacy geometry shaders.
   - Ported `LodestoneShaders`, `LodestoneShaderRegistry`, `ShaderHolder`, `ExtendedShaderInstance` (cross-module `ModList`/`JarContents` `.json` loading), `LodestoneRenderTypes`, `StateShards`, `RenderTypeProvider`, `LodestonePostProcessEffects`, `PostProcessHandler`, `PostProcessor` (lazy `mc()` & null-safe reload/init guards), `BloomPostProcessor`, `PhysicallyBasedBloomPostProcessor`, and `assets/lodestone/post_effect/{bloom,pb_bloom}.json` (MC 26.4 scalar float `UniformValue` schema) to `RegisterRenderPipelinesEvent`, `RenderPipeline`, `AddClientReloadListenersEvent`, and RenderPearl `GpuTextureView` / `CommandEncoder` APIs.
   - Ported `VFXBuilders`, `LodestoneBufferSource`, `LodestoneMultiBufferSource`, `LodestoneGuiElementRenderState`, `LodestoneUniformGuiElement`, `GuiRendererMixin` (`StagedVertexBuffer.Draw previousDraw`), `ClientLevelMixin` (`playBreakingSound`), `LodestoneModels`/`LodestoneParser` (resource-pack reload listener + classpath asset fallback during `FMLClientSetupEvent`), and `LodestoneArmorModel` onto MC 26.4 `GuiGraphicsExtractor`, `RenderPipelines`, and `HumanoidModel<HumanoidRenderState>`.
   - Ported particle renderers and behaviors (`LodestoneWorldParticle`, `LodestoneScreenParticle`, `LodestoneWorldParticleRenderType`, `LodestoneScreenParticleRenderType`, `WorldParticleBuilder`, billboard/directional/spark behaviors).
3. **Registries, Blocks, Items, Enchantments, Recipes, Commands & Networking:**
   - Migrated `ResourceLocation` -> `Identifier`, `FastColor` -> `ARGB`, `HolderLookup.Provider` -> `HolderGetter.Provider` where required (`BlockEntity.getUpdateTag`), `CompoundTag` / NBT `ValueInput`/`ValueOutput` APIs, `ClientTooltipComponent` -> `GuiGraphicsExtractor`, `AbstractSoundInstance.getIdentifier()`, and `VertexConsumer` (`setColor(int)`, `setUv3`, `setLineWidth`).
   - Migrated `LodestoneWorldEventTypes` to `RegistryBuilder` + `NewRegistryEvent`, `LodestoneLogBlock` stripping to `DataComponents.BLOCK_TRANSFORMER` (`BlockTransformers.AXE`), `LodestoneFuelItem` / `LodestoneFuelBlockItem` to `DataComponents.COOKING_FUEL`, `LodestoneItemProperties` attribute preservation/no-repair onto `DataComponentInitializers.Initializer`, `LodestoneRecipeSerializers` / `NBTCarryRecipe` / `LodestoneInWorldRecipe` to MC 26.4 `Recipe`/`RecipeSerializer` APIs, `ListActiveWorldEventsCommand` to `net.minecraft.commands.arguments.IntegerArgument`, `LodestoneEnchantmentComponents` `ContextKeySet` to standalone `ContextKeySet.Builder.build()` (avoiding post-freeze `LootContextParamSets.register`), and `LodestoneModelBuilder` / datagen providers to MC 26.4 JSON conventions.
   - Updated Access Transformers under `src/main/resources/META-INF/*.cfg` and `lodestone.mixins.json` (`JAVA_25`).
