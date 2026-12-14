# MC 26.4 port: better-library and farmers-delight

- **Compiled 2 open-source MC 26.4 NeoForge mods** (JDK 25, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, 0 OpenGL calls):
  - `better-library` (`MIT`, `better_lib-neoforge-26.4-2.1.3.jar`, ported from `Reggarfgod/Better_Lib` `Multi-Ver` @ `0390813`): updated Gradle `9.6.0` / ModDevGradle `2.0.150`, `GatherDataEvent` (`event.addProvider` / `event.registries()`), and 26 UI/rendering files (`GuiGraphicsExtractor` / `extractRenderState`, `RenderPipelines`, `TextureProvider`, `Math.clamp`, widget visibility/hover APIs). Patch saved in `port/patches/better-library/changes.patch.txt` (31 files).
  - `farmers-delight` (`MIT`, `FarmersDelight-26.4-1.3.3-fix8.jar`, ported from `BuaichiZY/FarmersDelight_26_Neo.ver` `26.2` @ `0066398`): updated from Wave 2 `FAILED_COMPILE` to `COMPILED` with `JEI 32.4.0.8` (`compileOnly`), `ResourceHandlerRecipeInput` + `ItemStacksResourceHandler` transfer migration, `GuiGraphicsExtractor` / `RegisterHudLayersEvent` client updates, and worldgen/block/item/loot/mixin updates (excluding optional `crafttweaker`/`emi`/`data` sources). Patch saved in `port/patches/farmers-delight/changes.patch.txt` (90 files).
- Updated `port/PORT_QUEUE.md`, `port/patches/better-library/README.md`, `port/patches/farmers-delight/README.md`, and `documentation/PORT_26_4.md`.
- The 1.21.1 pack is unchanged.
