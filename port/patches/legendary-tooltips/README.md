# legendary-tooltips — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

- **Source:** `https://github.com/AHilyard/LegendaryTooltips` (`26.3`)
- **License:** `CC-BY-NC-ND-4.0`
- **Side:** Client-only
- **Status:** `COMPILED_GL_CLEAN` (`LegendaryTooltips-26.4-neoforge-1.6.3.jar` `63,559` bytes, merged into `Iceberg-Suite-26.4.jar` `468,023` bytes; `GL_SCAN=0/0/0/0/0 GL11=0`; note `CC-BY-NC-ND-4.0` — README-only update; `gradle.properties` `26.4` / `26.4.0.32-beta`; depends on `iceberg` + `prism`).
- **MC 26.4 Client Mixin Fixes:**
  - Moved `GuiGraphicsMixin` from `legendarytooltips.mixins.json` (`common`) to `legendarytooltips.neoforge.mixins.json` (`neoforge`) targeting `GuiGraphicsExtractor.tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ILnet/minecraft/world/item/ItemStack;)V` with `int extraSpaceAfterFirstLineIndex, ItemStack itemStack, CallbackInfo info` (matching MC `26.4` `tooltip(..., int, ItemStack)` called directly by `setTooltipForNextFrameInternal`).
