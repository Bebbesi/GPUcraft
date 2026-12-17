# item-borders — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

- **Source:** `https://github.com/AHilyard/ItemBorders` (`26.3`)
- **License:** `CC-BY-NC-ND-4.0`
- **Side:** Client-only
- **Status:** `COMPILED_GL_CLEAN` (`ItemBorders-26.4-neoforge-1.3.3.jar` `23,448` bytes, merged into `Iceberg-Suite-26.4.jar` `468,023` bytes; `GL_SCAN=0/0/0/0/0 GL11=0`; note `CC-BY-NC-ND-4.0` — README-only update; `gradle.properties` `26.4` / `26.4.0.32-beta`; depends on `iceberg` + `prism`).
- **MC 26.4 Client Mixin Fixes:**
  - `itemborders.mixins.json :: HudMixin`: dropped removed `DeltaTracker` param from `renderSlotBackground` & `renderSlotForeground` to match MC `26.4` `Hud.extractSlot(GuiGraphicsExtractor, int, int, Player, ItemStack, int)`.
  - `itemborders.neoforge.mixins.json`: replaced `AbstractContainerScreenMixin` (`extractSlot`/`renderSlotContents` removed in MC `26.4`) with `SlotWidgetMixin` (`@Mixin(SlotWidget.class)`) injecting into `extractWidgetRenderState(GuiGraphicsExtractor)` after `extractSlotHighlight` (`ordinal = 0`) for background borders (`!overItems`) and after `GuiGraphicsExtractor.itemDecorations` for foreground borders (`overItems`), rendering at screen-space `(getX() + 1, getY() + 1)` via `ItemBorders.renderContainerBorder(...)`.
