# item-highlighter — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

- **Source:** `https://github.com/AHilyard/Highlighter` (`26.3`)
- **License:** `CC-BY-NC-ND-4.0`
- **Side:** Client-only
- **Status:** `COMPILED_GL_CLEAN` (`Highlighter-26.4-neoforge-1.2.3.jar` `30,091` bytes, merged into `Iceberg-Suite-26.4.jar` `468,023` bytes; `GL_SCAN=0/0/0/0/0 GL11=0`; note `CC-BY-NC-ND-4.0` — README-only update; `gradle.properties` `26.4` / `26.4.0.32-beta`; depends on `iceberg`).
- **MC 26.4 Client Mixin Fixes:**
  - `highlighter.mixins.json :: HudMixin`: dropped removed `DeltaTracker` param from `renderSlot` to match MC `26.4` `Hud.extractSlot(GuiGraphicsExtractor, int, int, Player, ItemStack, int)`.
  - `highlighter.neoforge.mixins.json`: replaced `AbstractContainerScreenMixin` (`renderSlotContents` removed in MC `26.4`) with `SlotWidgetMixin` (`@Mixin(SlotWidget.class)`) injecting into `extractWidgetRenderState(GuiGraphicsExtractor)` after `GuiGraphicsExtractor.itemDecorations`, rendering at screen-space `(getX() + 1, getY() + 1)` via `Highlighter.renderNewItemMark(graphics, slot, getX() + 1, getY() + 1)`.
