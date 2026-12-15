# moonlight — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/MehVahdJukaar/Moonlight` (`26.1.2`)
- **MC / NeoForge target:** `26.4` / `26.4.0.32-beta` (`neoformVersion = "26.4-1"`, `neoForge.neoFormRuntime.version = 2.0.31`, JDK 25)
- **Dependency resolved:** `net.mehvahdjukaar:codecui-{common,neoforge}:26.4-1.4.12` (published to `mavenLocal()`).
- **GL scan (`common` + `neoforge`, `548` `.java`):** `0/0/0/0/0` (`opengl`/`opengles`/`glfw`/`GlStateManager`/`blaze3d/opengl`).
- **Artifacts:** `:common:createMinecraftArtifacts` **UP-TO-DATE (GREEN)**, `:common:transformAccessWidener` **UP-TO-DATE (GREEN)**.
- **Status:** **In progress — `:common:compileJava` reduced `746 → 574 → 496` errors (`-250`, `-33.5%`) across `128` files (0 jars built yet).**

## Wave 27 Completed Fixes (`78` modified files)

1. **`RegSupplier<T>` vs `sealed interface Holder<T>` RESOLVED:**
   - In MC 26.4 (including NeoForge-patched), `Holder<T>` is `public sealed interface Holder<T> permits Holder.Direct, Holder.Reference`, while `Holder.Reference<T>` is `non-sealed` (same pattern used by NeoForge's `DeferredHolder`).
   - Converted `RegSupplier<T>` to `public abstract class RegSupplier<T> extends Holder.Reference<T> implements Supplier<T>` (with `protected RegSupplier(ResourceKey<T> key) { super(Holder.Reference.Type.STAND_ALONE, null, key, null); }`).
   - Updated `OptRegSupplier<A>` (`extends RegSupplier<A>`) and `RegHelperImpl.Wrapper<T>` (`public static final class Wrapper<T> extends RegSupplier<T>` with `registryObject()` accessor).
2. **Verified MC 26.4 package/class/method relocations (bulk pass 1 — 58 files):**
   - `net.minecraft.advancements.CriteriaTriggers` → `net.minecraft.advancements.triggers.CriteriaTriggers`
   - `net.minecraft.advancements.criterion.{SimpleCriterionTrigger,StatePropertiesPredicate,EntityPredicate,ItemPredicate}` → `net.minecraft.advancements.triggers.SimpleCriterionTrigger` / `net.minecraft.advancements.predicates.*`
   - `net.minecraft.resources.{RegistryFileCodec,RegistryFixedCodec}` → `net.minecraft.core.registries.codec.*`
   - `net.minecraft.client.renderer.RenderPipelines` → `net.minecraft.client.renderer.pipeline.RenderPipelines`
   - `com.mojang.blaze3d.textures.{AddressMode,FilterMode,GpuSampler,GpuTexture,GpuTextureView}` → `com.mojang.renderpearl.api.textures.*`
   - `com.mojang.blaze3d.buffers.GpuBuffer` → `com.mojang.renderpearl.api.buffers.GpuBuffer`
   - `com.mojang.blaze3d.systems.CommandEncoder` → `com.mojang.renderpearl.api.commands.CommandEncoder`
   - `Mth.clamp(` → `Math.clamp(` (`85` calls)
3. **Verified MC 26.4 API updates (bulk pass 2 — 38 files):**
   - `RenderPipelines.GUI_TEXTURED` → `GuiPipeline.TEXTURED` (`30` refs)
   - `Commands.LEVEL_GAMEMASTERS` → `CommandPermissionLevels.LEVEL_GAMEMASTERS` (`5` refs)
   - `mc/minecraft.setScreen(...)` / `.screen` → `.gui.setScreen(...)` / `.gui.screen()` (`29` + `5` refs)
   - `net.minecraft.core.RegistryCodecs` → `net.minecraft.core.registries.codec.RegistryCodecs`
   - `com.mojang.blaze3d.systems.GpuDevice` → `com.mojang.renderpearl.api.device.GpuDevice`
   - `com.mojang.blaze3d.buffers.GpuFence` → `com.mojang.renderpearl.api.commands.GpuFence`
   - `net.minecraft.core.dispenser.DispenseItemBehavior` → `net.minecraft.core.dispenser.DispenseBehavior`

## Remaining Blockers (`496` errors in `128` files)

- **Texture / RenderPearl rewrite (top files):** `RenderableDynamicTexture.java` (`27`), `MLRenderTypes.java` (`22`), `MipmappedDynamicTexture.java` (`13`), `DynamicTextureRenderer.java` (`12`), `AnimatedGuiItem.java` (`9`), `QuickPictureInPicture.java` (`8`).
- **MC 26.4 renames / removals:** `SoundType` → `BlockSoundSet`/`BlockSoundSets` (`9`), `DispenseItemBehavior` / `DISPENSER_REGISTRY` / `DispenserHelper` (`19`), `WeatheringCopperBlocks`/`WeatheringCopperItems` (`16+`), `ItemInHandRenderer` → `FirstPersonHandsAndItemsRenderer` (`9`), `PlacementModifierType` → `PlacementModifierTypes` (`6`), `LootPoolSingletonContainer` (`6`), `AbstractPackResources` (`6`), `RegHelper` (`26`), `FakeLevel` (`13`).
- **Patch:** `port/patches/moonlight/changes.patch.txt` (`126,020` B, `78` files, UTF-8 no-BOM, LF, `CR=0`, `NUL=0`).
