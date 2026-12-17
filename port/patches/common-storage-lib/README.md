# common-storage-lib — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/terrarium-earth/Common-Storage-Lib` (branch `1.21.x`, commit `69dd639`)
- **License**: `MIT` (verified in `LICENSE`)
- **26.x branches**: None (latest is `1.21.x`)
- **GL / RenderSystem / GLFW hits**: 0
- **Status**: `DEFERRED_TOOLING_AND_API` (Architectury Loom multi-module + NeoForge 26.4 Transfer API rewrite)

## Details
Multi-module Kotlin DSL Architectury Loom project (`187` total Java files; `129` excluding `fabric`/`test`):
- `core/common` (49), `core/neoforge` (28)
- `data/common` (3), `data/neoforge` (13)
- `lookup/common` (3), `lookup/neoforge` (8)
- `resources/common` (31), `resources/neoforge` (4)

Blockers for a clean single-pass port:
1. **Build tooling**: Uses `dev.architectury.loom:1.9-SNAPSHOT`, `architectury-plugin:3.4-SNAPSHOT`, `com.teamresourceful.resourcefulgradle`, `tech.thatgravyboat:commonats:2.0`, and `net.msrandom:multiplatform-processor:1.0.7` (20 `import net.msrandom` hits). Must be restructured to pure ModDevGradle `2.0.150` + Gradle `9.9.4` + Java `25`.
2. **Storage API rewrite**: 25 direct references to `net.neoforged.neoforge.items` / `fluids` / `energy`, which NeoForge 26.4 replaced with the new Transfer API (`ResourceHandler<ItemResource>`, `FluidResource`, etc.).

No source modifications applied; no jar emitted.
