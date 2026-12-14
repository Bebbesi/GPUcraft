# effortless-building — MC 26.4 Port Notes

- **Modrinth slug:** `effortless-building`
- **License:** `LGPL-3.0-only` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/Requios/effortless-building-multi`
- **Branch / Commit:** `26.3`
- **Outcome:** `BLOCKED_API_REWRITE` (43 javac errors in `common` alone, plus `neoforge` untested)
- **Key blockers on MC 26.4 / NeoForge `26.4.0.32-beta`:**
  1. `RenderPipelines` moved to `net.minecraft.client.renderer.pipeline.RenderPipelines`, `GUI_TEXTURED` removed/renamed.
  2. `RadialMenuGuiElement` implements `GuiElementRenderState` with RenderPearl `pipeline()` return type change.
  3. `SoundType` replaced by `net.minecraft.world.level.block.sounds.BlockSoundSet` / `BlockState.getSounds(LevelReader)`.
  4. `Fluid.isSame(...)` removed.
  5. `SimpleSoundInstance.forUI(Holder<SoundEvent>, float)` signature changed.
  6. `Slot` constructor signature changed (`RandomizerMenu`).
  7. `Screen.extractRenderState(GuiGraphicsExtractor, int, int, float)` -> `extractRenderState(GuiGraphicsExtractor)` across 4 screens; `MouseHandler.xpos()/ypos()` removed.
- **No jar emitted.**
