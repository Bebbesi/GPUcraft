# platform — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/ItsBlackGear/Platform` (branch `1.21.1`, commit `aad0b6c`; note `main` is `1.19.2`)
- **License**: `LGPL-3.0-only` (verified in `LICENSE.md`)
- **26.x branches**: None (only `1.16.5`, `1.20.1`, `1.21.1`, `main`)
- **GL / RenderSystem / GLFW hits**: 0 in `common/` and `neoforge/` (7 only in `fabric/`)
- **Status**: `DEFERRED_TOOLING` (Architectury Loom + `@ExpectPlatform` transformer + 45-line AccessWidener)

## Details
Multi-loader Architectury Loom project (`261` total Java files; `195` in `common/` + `neoforge/`):
- `common/src` (146 Java files)
- `neoforge/src` (49 Java files)
- No external mod dependencies on NeoForge (only `net.neoforged:neoforge`).

Blockers for a clean single-pass port:
1. **Build tooling**: Uses `dev.architectury.loom:1.11-SNAPSHOT`, `architectury-plugin:3.4-SNAPSHOT`, and `com.github.johnrengelman.shadow:8.1.1`.
2. **`@ExpectPlatform` weaving**: 26 files in `common/` use `dev.architectury.injectables.annotations.ExpectPlatform`, which requires either Architectury's transformer or manual rewiring of all 26 call sites to the NeoForge implementations.
3. **AccessWidener -> AccessTransformer**: `common/src/main/resources/platform.accesswidener` (45 lines) targets 1.21.1 classes/methods (e.g. `FogRenderer$FogData`, `BuiltInRegistries.registerSimple`, `Sheets.createSignMaterial`, `SpawnPlacements`).

No source modifications applied; no jar emitted.
