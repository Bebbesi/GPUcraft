# mekanism-lasers (Mekanism Lasers)

- **Upstream**: https://github.com/Ominox0/mekanism_lasers
- **Branch/Base**: `master` (47 Java files, `minecraft_version=1.21.1`, `neo_version=21.1.224`, `mekanism_version=10.7.19.85`)
- **License**: `All-Rights-Reserved` (`gradle.properties`)
- **Status**: `BLOCKED_API_REWRITE` (not built; static scan flagged `Action` x6 files, `MultiBufferSource` x2 files, `GuiGraphics` x3 files, `ResourceLocation` x4 files; requires MC 26.4 native Vulkan render rewrite + Mekanism 10.8 Transfer API rewrite)

## Notes
- Uses legacy `net.neoforged.gradle.userdev` 7.0.185.
- Deferred in favor of lighter/cleaner Mekanism addons pending upstream 26.x support.
