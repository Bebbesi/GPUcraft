# bronze — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **Source:** `https://github.com/khazoda-mods/bronze` (branch `26.1`)
- **License:** `GPL-3.0-only`
- **Dependency:** `khazodacore` `1.0.4+26.4` (compiled & published to `mavenLocal()`)
- **Output jar:** `bronze-neoforge-2.3.0+26.4.jar` (292 KB, 32 classes)
- **Bytecode scan:** 0 `org/lwjgl/opengl/`, 0 `org/lwjgl/opengles/`, 0 `org/lwjgl/glfw/`, 0 `GlStateManager`, 0 `blaze3d/opengl`
- **Status:** `COMPILED`
- **Key fixes:**
  - MDG `2.0.150`, MC `26.4`, NeoForge `26.4.0.32-beta`, `neo_form=26.4-1`; disabled `fabric` subproject.
  - `SoundType` -> `BlockSoundSet` / `BlockSoundSets`; `PushReaction.DESTROY` -> `POPPED`; `isViewBlocking` 4-arg predicate.
  - `Entry<AxeItem/ShovelItem/HoeItem>` -> `Entry<Item>`.
  - `LootTables`: `ints`/`floats` `UniformGenerator`/`ConstantValue` wrapped in `Holder.direct(...)`.
  - `FarmersDelightKnife`: `Item.Properties.tool(...)` instead of `BuiltInRegistries.acquireBootstrapRegistrationLookup`.
  - `Sickle`: `SoundEvents.HUD_BUBBLE_POP`, `SwingAnimation.DEFAULT`, `playerDestroy(ServerLevel, ServerPlayer, ...)`, `getSounds(level).breakSound()`.
  - `HumanoidModelMixin`: `Mth.clamp` -> `Math.clamp`.
  - `TrowelConversionReloadNeoForge`: `event.getServerResources().getRegistryLookup()`.
  - Dropped cosmetic `ItemInHandRendererMixin` (first-person trowel dig animation; `ItemInHandRenderer` moved in 26.4).
- **Patch:** `changes.patch.txt` (UTF-8 no BOM, LF)
