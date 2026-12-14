# better-library — MC 26.4 Port Notes

- **Modrinth slug:** `better-library` (`better_lib`)
- **License:** `MIT` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/Reggarfgod/Better_Lib`
- **Branch / Commit:** `Multi-Ver` (`26.3/neoforge`)
- **Outcome:** `BLOCKED_API_REWRITE` (100+ javac errors across custom UI framework & datagen)
- **Key blockers on MC 26.4 / NeoForge `26.4.0.32-beta`:**
  1. `Mth.clamp(...)` removed -> `Math.clamp(...)` (Java 21+).
  2. `RenderPipelines` moved to `net.minecraft.client.renderer.pipeline.RenderPipelines` (fixed locally).
  3. `DynamicTexture` removed by RenderPearl -> `TextureProvider` / `TextureManager.registerProvider`.
  4. `Screen.extractRenderState(GuiGraphicsExtractor, int, int, float)` -> `extractRenderState(GuiGraphicsExtractor)`.
  5. `AbstractWidget.visible` is now `protected`, `isHoveredOrFocused()` removed.
  6. `DataGenerator.getPackOutput()` / `addProvider(...)` and `GatherDataEvent` lookup methods changed in 26.4.
- **No jar emitted.**
