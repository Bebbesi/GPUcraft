# kubejs

- **Upstream**: https://github.com/KubeJS-Mods/KubeJS
- **Branch/Base**: `2603` (MC `26.1.2`, NeoForge `26.1.2.110`, 913 Java files, Java 25)
- **License**: `LGPL-3.0-only` (verified locally)
- **Status**: `DEFERRED_LARGE_DELTA`

## Notes
Latest on `maven.latvian.dev` is `kubejs-neoforge:26.1.2-8.0.9` (with `rhino:2101.2.8-build.91`). Uses `net.neoforged.moddev:2.0.138` + `com.almostreliable.almostgradle:2.1.1`. Because of its size (913 Java files) and the major NeoForge `26.1.2 -> 26.4.0.32-beta` API breaks (`net.neoforged.neoforge.items` removed, worldgen/rendering/events refactored, `archVersion` bump), defer to upstream `KubeJS-Mods` 26.4 branch or a dedicated multi-agent migration pass.
