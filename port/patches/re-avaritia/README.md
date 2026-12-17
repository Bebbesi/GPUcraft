# re-avaritia — MC 26.4 Port

- **Modrinth slug:** `re-avaritia`
- **License:** `MIT`
- **Upstream repo:** `https://github.com/Nova-Committee/Re-Avaritia`
- **Base branch / commit:** `neo/26.3` @ `ef72cd5`
- **Outcome:** **COMPILED (`GL_SCAN=0/0/0/0/0 GL11=0`)**
- **Build environment:** Temurin JDK 25, Gradle `9.4.1`, Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **Artifact:** `Re-Avaritia-neoforge-26.4-1.4.4-release.jar` (`3,884,669 B`, `0` nested JiJ jars, `GL_SCAN=0/0/0/0/0 GL11=0`)
- **Patch:** `changes.patch.txt` (`296,378 B`, UTF-8 no BOM, LF `CR=0`, `NUL=0`, relative paths only)

## Summary of Changes

1. **Build & platform (`gradle.properties`, `gradle/libs.versions.toml`, `build.gradle`):**
   - Pinned `minecraft_version=26.4`, `minecraft_version_range=[26.4,26.5)`, `neo_version=26.4.0.32-beta`, `neo_version_range=[26.4.0.32-beta,)`, `moddevgradle=2.0.150`, and Java `25`.
   - Excluded offline 26.3 datagen providers (`init/data/provider/**`, `init/data/AvaritiaData.java`); pre-generated resources in `src/generated/resources/` are preserved and migrated for 26.4 recipes.
2. **MC 26.4 RenderPearl, GUI, sound, item/block, and NeoForge API port:**
   - Migrated client renderers, shaders, particles, `RenderType`/`PreparedRenderType`/`RenderSystem` hooks, screens (`GuiGraphicsExtractor`), `BlockSoundSets`, NeoForge client registration events, and transfer/entity/crafting/registry APIs to MC `26.4` / NF `26.4.0.32-beta`.
3. **Client mixin audit & fix (`avaritia.mixins.json`, 15/15 verified):**
   - Fixed `committee.nova.mods.avaritia.mixin.client.RenderSystemMixin#avaritia$setActivePipeline`: added missing 2nd parameter `com.mojang.renderpearl.api.pipeline.RenderPassLayout.Subpass` to `@Inject(method = "getCompiledPipeline", at = @At("RETURN"))` so its descriptor matches MC `26.4` `RenderSystem.getCompiledPipeline(RenderPipeline, RenderPassLayout$Subpass)CompiledRenderPipeline`.
   - Verified all remaining 14 mixins in `avaritia.mixins.json` (`EnchantmentHelperMixin`, `IItemStackExtensionMixin`, `ItemMixin`, `ItemStackMixin`, `NetherWartBlockMixin`, `PlayerMixin`, `ServerPlayerDeathMixin`, `RecipeManagerMixin`, `MappedRegistryAccessor`, `ServerPlayerGameModeAccessor`, `ApplyExhaustionMixin`, `JeiModIdHelperMixin`, `RenderPassMixin`, `RenderTypeMixin`) against MC `26.4`, NeoForge `26.4.0.32-beta`, and JEI `32.4.0.8`.
4. **Client particle provider registration (`AvaritiaClient.java`):**
   - Registered `ClientRegistries.PARTICLE_PROVIDER` entries for both `avaritia:charge` (`ChargeParticle.Factory::new`) and `avaritia:shockwave` (`ShockwaveParticle.Provider::new`) via `ParticleResources.instantiateSpriteParticleRegistration(...)` in `registerClientRegistries(RegisterEvent)`, fixing the `ParticleResources.buildProviderLookup` NPE during `Minecraft.<init>`.
5. **Genuine Vulkan + OIT Shader Wiring (`13/13` shaders, `7/7` pipelines, `3/3` atlases):**
   - Wired `AvaritiaShaders.onRegisterShaders` genuinely on MC `26.4` RenderPearl Vulkan:
     - Registered `COMPRESSED_CHEST_GUI` via `RenderPipelines.MATRICES_FOG_SNIPPET` + `event.registerStaticPipeline(..., RenderPassLayouts.COLOR_ONLY, RenderPassLayouts.COLOR_DEPTH)` and wired `CompressedChestItemRender#guiCutout` to use it.
     - Registered all `6` translucent effect pipelines (`COSMIC_SHADER`, `COSMIC_ARMOR_SHADER`, `HELL_SHADER`, `ETERNAL_SHADER`, `UNSTABLE_SHADER`, `BLACK_HOLE_SHADER`) via `RenderPipelines.dynamicPipeline` + `RenderPipelines.finishDynamicPipeline` (`supportsOit = true`) and `event.registerDynamicPipelines` (`registrar.registerOit(...)` + `registrar.register(nonOit, COLOR_DEPTH, COLOR_ONLY)`), calling `AvaritiaRenderTypes.reloadEffectTypes()`.
   - Restored `AvaritiaRenderTypeHelper.textured` (`RenderSetup.builder(AvaritiaShaders.pipelineProvider(pipeline))` for OIT-capable pipelines; `RenderSetup.nonOitBuilder` for opaque `COMPRESSED_CHEST_GUI`) and added `AvaritiaShaderUniforms.registerPipeline` so all OIT + non-OIT pipeline permutations bind `AvaritiaCosmic` cleanly.
   - Updated all `6` translucent `.fsh` (`cosmic`, `hell`, `eternal`, `unstable`, `black_hole`, plus optional `resourcepacks/avaritia/.../cosmic.fsh`) with `#include <minecraft:oit.glsl>`, `#ifndef OIT_ALPHA_ONLY layout(location = 0) out vec4 fragColor;`, and `#ifdef OIT_ACCUMULATE` / `#ifdef OIT_ALPHA_ONLY` (`executeAlphaOnlyPhase` / `sampleColorForAccumulation`), and guarded `Sampler2` with `#ifndef OIT_ALPHA_ONLY` in all `6` `.vsh` files (`13/13` jar shaders verified `#version 330` + `GL_ARB_separate_shader_objects`, `0` `#moj_import`). Verified `atlases/{halo,blocks,chests}.json` textures exist.
