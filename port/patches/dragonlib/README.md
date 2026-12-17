# dragonlib — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/MisterJulsen/MC-DragonLib2` (branch `mc/1.21.1-v3`, commit `ae7ce60`)
- **License**: `LGPL-3.0-only` verified in repo `LICENSE` and `gradle.properties` (Modrinth metadata lists `GPL-3.0-or-later`)
- **26.x branches**: None (latest is `mc/1.21.1-v3` / `mc/1.21.1-v3-dev`)
- **GL / RenderSystem / GLFW hits**: **162** (`GL11`/`GL15`/`GL20`/`GL30`/`GLFW`/`RenderSystem` across `common/` + `neoforge/`)
- **Status**: `DEFERRED_TOOLING_AND_VULKAN` (Architectury Loom + custom `mod-build-tools` + large Vulkan/`lwjgl-sdl` GUI rewrite)

## Details
Large multi-loader GUI/networking library (`348` Java files, `14` mixins currently `JAVA_17`):
- Uses `dev.architectury.loom:1.9-SNAPSHOT`, `architectury-plugin:3.4-SNAPSHOT`, `com.gradleup.shadow:9.0.0`, and `net.mrjulsen.mod-build-tools:2.0.4`.
- 38 `import dev.architectury` references (Architectury `23.2.3+neoforge` exists on 26.4).
- Also bundles `fuzs.forgeconfigapiport:forgeconfigapiport-neoforge:21.1.1`.
- **162 GL / RenderSystem / GLFW references**: incompatible with MC 26.4's native Vulkan renderer (`RenderPearl`) and `lwjgl-sdl` (replacing GLFW). Requires a dedicated multi-session port or upstream MC 26.x update.
- 14 mixins in `dragonlib.mixins.json` target 1.21.1 rendering internals (`BakedGlyphAccessor`, `FontAccessor`, `ItemRendererMixin`, `ModelBakeryAccessor`, `MouseHandlerMixin`, `ScreenAccessor`, `StringSplitterAccessor`, `TextureManagerMixin`, `ClientboundCustomPayloadPacketAccessor`, `ServerboundCustomPayloadPacketAccessor`, `AbstractWidgetAccessor`, `MinecraftMixin`, `ItemMixin`, `LevelChunkMixin`).

No source modifications applied; no jar emitted.
