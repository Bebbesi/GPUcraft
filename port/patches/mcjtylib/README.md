# mcjtylib (`McJtyMods/McJtyLib`) — MC 26.4 / NeoForge Port (Partial / Blocked)

- **Source:** `https://github.com/McJtyMods/McJtyLib`
- **Branch:** `26.3_neo` (no `26.4_neo` branch upstream yet)
- **License:** MIT
- **Toolchain migrated:** Gradle `9.9.4`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, JEI `32.4.0.8` (26.4 API), TOP `26.3_neo-16.0.2-3` (`compileOnly`).
- **Status:** Partial — build succeeds through `createMinecraftArtifacts` and `:compileJava` errors reduced from >100 (javac cap) to **87 errors**. Not yet publishable to `mavenLocal()`, so downstream `rftools-base` and `xnet` (build files already migrated in `_build/port-src/`) could not be built yet.

## Fixes already applied (in `changes.patch.txt`)
- Migrated `build.gradle` from `net.neoforged.gradle.userdev` 7.1.39 + remote `gradletools.gradle` to `net.neoforged.moddev` `2.0.150`
- Bumped `gradle-wrapper.properties` to `gradle-9.9.4-bin.zip`, `gradle.properties` and `META-INF/neoforge.mods.toml` to MC `26.4` / NeoForge `26.4.0.32-beta`
- Updated `RenderPipelines` / `RenderPipeline` package imports (`net.minecraft.client.renderer.pipeline.RenderPipelines`, `com.mojang.blaze3d.pipeline.RenderPipeline`)
- Updated `SoundType` -> `BlockSoundSets`, `Mth.clamp` -> `Math.clamp`, `KeyEvent` 4-arg ctor
- Updated `Slot` / `ResourceHandlerSlot` ctors with `Slot.Section` (`BaseSlot`, `CraftingSlot`, `GhostOutputSlot`, `GhostSlot`, `GenericContainer`)
- Updated `Screen.extractRenderState(GuiGraphicsExtractor)` using `graphics.mouseX()`, `graphics.mouseY()`, `graphics.partialTicks()` (`BaseScreen`, `GuiItemScreen`)
- Updated `MouseHandler.xpos()/ypos()` -> `getScaledXPos/getScaledYPos(window)` (`GuiTools`, `Window`, `IconManager`)
- Updated `Player.openMenu(MenuProvider, Consumer)` -> `MenuProvider.writeClientSideData` (`BaseBlock`, `GuiTools`)
- Replaced removed `DyeColor.getTextColor()` with explicit RGB switch (`ColorSelector`)
- Replaced `FluidType.BUCKET_VOLUME` with `1000` (`FluidTools`), removed unused `IClientFluidTypeExtensions` import (`RenderHelper`)
- Updated `BlockEntity.getUpdateTag` to `HolderGetter.Provider` (`GenericTileEntity`)

## Remaining 87 errors (require full MC 26.4 / NeoForge 26.4 rewrite)
1. **`RenderPipelines` factory refactor** (`RenderHelper`, `AbstractLabel`, `AbstractImageLabel`, `AbstractWidget`, `ImageIcon`, `TrueTypeFont`): `GUI_TEXTURED` and `*_SNIPPET` constants removed; `RenderPipelines` now uses `gui(GuiParameters)` etc.
2. **`CustomRenderTypes.java`**: `OitPipelineSet` and `registerOitPipelineSet` removed.
3. **`RenderBufferSource.java`**: `createRenderPass` now expects `RenderPassLayout` instead of raw `GpuTextureView`.
4. **`TrueTypeFont.java`**: `DynamicTexture` removed in MC 26.4.
5. **`GenericGuiContainer.java`**: `RegisterMenuScreensEvent` removed; `getHoveredSlot()` returns `SlotWidget`; `extractSlot`/`extractTooltip`/`extractRenderState(4 args)`/`isHovering(Slot, double, double)` removed.
6. **`DataGen.java` + providers**: `DataGenerator.getPackOutput()`, `addProvider(boolean, ...)`, `GatherDataEvent.getWorldLookupProvider()`, `getDefaultPackGenerator()`, `JsonCodecProvider` removed/rewritten.
7. **`ItemStackTools.java` (~18 errors)**: removed `Tags.Items.*` constants (`GLASS_BLOCKS`, `GLASS_PANES`, `CHESTS`, `COBBLESTONES`, `ORES_*`, etc.).
