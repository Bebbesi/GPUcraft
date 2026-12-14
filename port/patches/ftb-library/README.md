# FTB Library — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream repo:** `https://github.com/FTBTeam/FTB-Library`
- **Base branch:** `feature/26.3`
- **License:** All Rights Reserved (PR-ready patch only; do not redistribute jar/assets)
- **Target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Java `25`, Gradle `9.9.4`, ModDevGradle `2.0.150`, Fabric Loom `1.20.2`
- **Status:** **PASS** — `BUILD SUCCESSFUL in 1m 6s`
- **Built jar:** `ftb-library-neoforge-26.4.0.1.jar` (1,632,397 B, 516 classes)
- **MavenLocal:** `dev.ftb.mods:ftb-library:26.4.0.1-SNAPSHOT` & `dev.ftb.mods:ftb-library-neoforge:26.4.0.1-SNAPSHOT`
- **Bytecode GL/GLFW scan:** `0` hits (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`, `RenderSystem`)
- **Patch:** `changes.patch.txt` (38 files, +108 / -100, UTF-8 without BOM, `NUL=False`, relative paths only)

## Summary of Changes

1. **Build toolchain (`build.gradle`, `gradle.properties`, `gradle-wrapper.properties`):**
   - Gradle `9.7.1` -> `9.9.4` (required by `fabric-loom:1.20.2`).
   - `net.fabricmc.fabric-loom` `1.17-SNAPSHOT` -> `1.20.2` (fixes `NumberFormatException: "3-mojang"` on MC 26.4 LWJGL).
   - `net.neoforged.moddev` `2.0.147` -> `2.0.150`.
   - `minecraft_version=26.4`, `neoforge_version=26.4.0.32-beta`, `fabric_api_version=0.169.4+26.4`.
2. **Rendering (`RenderPipelines` -> `GuiPipeline`, `TextureHandle`, `TextureContents`):**
   - Migrated `RenderPipelines.GUI` / `GUI_TEXTURED` / `GUI_TEXT_HIGHLIGHT` to `net.minecraft.client.gui.GuiPipeline.{DEFAULT, TEXTURED, TEXT_HIGHLIGHT}`.
   - `BulletIconRenderer`: `RenderPipeline` -> `GuiPipeline`.
   - `ImageIconRenderer`: `AbstractTexture` -> `TextureHandle` (`textureView()` / `sampler()`).
   - `EntityImageIcon`: removed `SimpleTexture`, uses `TextureContents.load(...)`.
3. **UI & Widgets:**
   - `Mth.clamp` -> `Math.clamp` across 24 files.
   - `ScreenWrapper`, `MenuScreenWrapper`, `SidebarGroupGuiButton`: updated `extractRenderState` / `extractBackground` / `extractLabels` / `extractContents` to single-arg `GuiGraphicsExtractor` using `graphics.mouseX()`, `graphics.mouseY()`, `graphics.partialTicks()`.
   - `BaseScreen.closeGui`: `mc.mouseHandler.xpos()/ypos()` -> `getScaledXPos/YPos(getWindow()) * getWindow().getGuiScale()`.
   - `BaseContainer`: passed `Slot.Section.INVENTORY` / `Slot.Section.HOTBAR` to `Slot` ctor.
   - `ColorSelectorPanel`: inlined the 16 standard dye colors (since `DyeColor.getTextColor()` was removed in 26.4).
   - `EditConfigScreen`: `FormattedText.getString()` -> `getString(Integer.MAX_VALUE)`.
   - `GuiHelper.playSound`: `SimpleSoundInstance.forUI(Holder.direct(event), pitch, 0.25F)`.
4. **Core / NeoForge APIs:**
   - `FTBLibraryCommands`: `context.getSource().registryAccess()` -> `context.getSource().getServer().registryAccess()`.
   - `ClientUtils` & `FluidStack`: `fluid.isSame(...)` -> `fluid == ...`; `BuiltInRegistries.ITEM.getValue(this.fluid().getBucket())`.
   - `XRegistryNeo`: `entry.getKey()` -> `entry.unwrapKey().orElseThrow()`.
