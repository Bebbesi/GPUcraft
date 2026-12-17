# iceberg — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

- **Source:** `https://github.com/AHilyard/Iceberg` (`26.3`)
- **License:** `CC-BY-NC-ND-4.0`
- **Side:** Both
- **Status:** `COMPILED_GL_CLEAN` (`Iceberg-26.4-neoforge-1.4.3.2.jar` `165,023` bytes, merged into `Iceberg-Suite-26.4.jar` `468,023` bytes; `GL_SCAN=0/0/0/0/0 GL11=0`; note `CC-BY-NC-ND-4.0` — README-only update; `gradle.properties` `26.4` / `26.4.0.32-beta`; Architectury Loom `1.17-SNAPSHOT`).
- **MC 26.4 Client Mixin Fixes:**
  - `iceberg.mixins.json`: removed unused 0-caller `AbstractContainerScreenAccessor` (`@Accessor("hoveredSlot")` removed in MC `26.4`; dependents use `AbstractContainerScreen.getHoveredSlot()`).
  - `iceberg.neoforge.mixins.json :: GuiGraphicsMixin`: updated `makeComponentsMutableForge`, `preRenderTooltipForge`, `postRenderTooltipForge` descriptors from `tooltip(..., Z, ItemStack)V` to MC `26.4` `tooltip(..., I, ItemStack)V` (`int extraSpaceAfterFirstLineIndex`), deriving `boolean extraSpaceAfterFirstLine = extraSpaceAfterFirstLineIndex > 0 && extraSpaceAfterFirstLineIndex < components.size()` and `tooltipHeight = extraSpaceAfterFirstLine ? 0 : -2`.
