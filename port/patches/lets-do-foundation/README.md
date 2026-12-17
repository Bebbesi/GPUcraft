# lets-do-foundation — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Status:** PORTED & BUILT LOCALLY (not redistributed in git due to `LicenseRef-All-Rights-Reserved` / `Custom` license)
- **Source:** `https://github.com/Let-s-Do-Collection/Foundation`
- **License:** `LicenseRef-All-Rights-Reserved` (`Custom` in `neoforge.mods.toml`)
- **Output JAR (staged in `_build/port-26-jars/` & published to `mavenLocal()`):** `letsdo-foundation-neoforge-26.4-1.1.0.jar`
- **Workspace:** `_build/port-src-lan/projects/lets-do-foundation`
- **GL Scan:** `GL_SCAN=0/0/0/0/0 GL11=0`

## Summary of Port Changes
- Built for Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Architectury `[23.0.0,)`, Java 25 (`Gradle 9.4.1`, `ModDevGradle 2.0.150`), and published to local Maven (`mavenLocal()`) for downstream `[Let's Do]` content modules.
- Ported Foundation shared client/server APIs (banner/storage/stack/wardrobe/mimic/wood renderers, `TexturedArmorItem`, `ArmorModels`, `CreativeSideTabs`, `LetsDoConfigScreen`, `SetTextPacket`, and `CompletionistBannerRenderer`).
- No source code, patches, or JAR artifacts are committed to this repository due to `ARR` / `Custom` licensing.

## Client Vulkan Boot Fix (2026-12-17)
- `FoundationClientNeoForge.beforeClientSetup(RegisterEvent)`: stopped calling `FoundationClient.registerBlockEntityRenderers()` on the first `RegisterEvent` (`minecraft:attribute`) before `minecraft:block_entity_type` (`foundation:sink` / `foundation:stack`) was registered; moved BER registration directly onto `event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER)` (`event.register(...)` using `FoundationBlockEntities.SINK.getId()` and `STACK.getId()`).
