# kubejs

- **Upstream**: https://github.com/KubeJS-Mods/KubeJS
- **Branch/Base**: `2603` (commit `ada579b`, MC `26.1.2` / NeoForge `26.1.2.110`, 913 Java files, Java 25)
- **Target**: MC `26.4` / NeoForge `26.4.0.32-beta` / Temurin JDK `25.0.5.1`
- **License**: `LGPL-3.0-only` (verified locally)
- **Status**: `IN_PROGRESS_BLOCKED` (`createMinecraftArtifacts` PASS; **385** `javac` errors across **124** files, down from 429 / 129)

## Completed in `changes.patch.txt` (13,806 B, UTF-8, no BOM, `NUL=False`)
- `gradle.properties`: bumped to `minecraftVersion=26.4`, `neoforgeVersion=26.4.0.32-beta`, `neoforgeVersions=[26.4.0.32-beta,)`, `rhinoVersion=2101.2.8-local.1797283071`.
- `build.gradle.kts`: ModDevGradle `2.0.150`, added `mavenLocal()`, bumped JEI API to `32.4.0.8` (resolves on `maven.blamejared.com`), added `-Xmaxerrs 2000`.
- `gradle/wrapper/gradle-wrapper.properties`: bumped to cached `gradle-9.9.0-all.zip`.
- `src/main/resources/META-INF/accesstransformer.cfg`: commented out 3 removed targets (`ArgumentTypeInfos.BY_CLASS`, `Minecraft$GameLoadCookie` class & `<init>`), updated `SetComponentsFunction.<init>` to `(Ljava/util/Optional;Lnet/minecraft/core/component/DataComponentPatch;)V`.
- `dev/latvian/mods/kubejs/level/ruletest/*` (5 files): migrated `RuleTest` from abstract class + `RuleTestType` to MC 26.4 interface + `MapCodec<? extends RuleTest>` registered on `Registries.RULE_TEST_TYPE`, `test(BlockState, BlockPos, RandomSource)`.
- `dev/latvian/mods/kubejs/gui/KubeJSScreen.java`: updated `RenderPipelines` import to `net.minecraft.client.renderer.pipeline.RenderPipelines`.

## Remaining Error Breakdown (385 errors / 124 files)
Top missing symbols / breaking API clusters from MC `26.1.2 -> 26.4` & NeoForge `26.1.2.110 -> 26.4.0.32-beta`:
1. **`SoundType` -> `BlockSoundSet`** (36 hits across 8 files: `SoundTypeWrapper`, `BlockBuilder`, `CropBlockBuilder`, `BlockBehaviourMixin`, etc.).
2. **`FluidType` / `FLUID_TYPES` / `IClientFluidTypeExtensions` removed** (28+ hits): replaced in NeoForge 26.4 by `ExtendedFluidProperties` + `IClientFluidExtensions` + `RegisterFluidModelsEvent`.
3. **`NumberProvider` / `ConstantValue` / `UniformGenerator`** (27+ hits across 7 files): split into `loot/providers/number/{ints,floats}/`.
4. **Removed NeoForge client registration events** (15+ hits): `RegisterRenderers`, `RegisterMenuScreensEvent`, `RegisterParticleProvidersEvent`, `RegisterConditionalItemModelPropertyEvent`, `ModifyRecipeJsonsEvent`, `IContainerFactory`.
5. **GLFW -> SDL3** (4 hits): `org.lwjgl.glfw.GLFW` removed in MC 26.4 (`MinecraftClientKJS.java`, `GLFWInputWrapper.java` — replaced by `org.lwjgl.sdl.SDLKeyboard` / `SDLMouse` in `InputConstants`).
6. **`Minecraft.screen`/`setScreen` -> `minecraft.gui.screen()`/`gui.setScreen(...)`**, `Screen`/`AbstractWidget`/`AbstractSelectionList.Entry` `extractRenderState` signature drop of `(mx, my, delta)`, `GuiPipeline.TEXTURED`.
7. **`FurnaceFuel`/`FURNACE_FUELS` & `Compostable`/`COMPOSTABLES`** (10+ hits): NeoForge data maps removed/replaced; `net.minecraft.world.item.component.Compostable` now wraps `ResolvableInt`.
8. **`advancements.criterion.*` -> `advancements.predicates.*`** (5 files) and `AbstractPackResources` removed (`VirtualResourcePack`).
9. **Other**: `getKey()` (14), `registryAccess()` (6), `entrySet()` (5), `OAK` (5), `SharedSuggestionProvider` (7), `Mth.clamp` -> `Math.clamp` (6).

## Next Steps
- Complete the remaining 9 clusters (recommended as a dedicated KubeJS 26.4 branch or waiting for upstream `KubeJS-Mods/KubeJS` 26.4 branch).
- Note: `rhino` (`rhino-2101.2.8-local.1797283071.jar`) is already built, verified (0 GL/GLFW hits), and published to `mavenLocal()`.
