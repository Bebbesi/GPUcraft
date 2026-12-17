# ironsable (Ironsable) — BLOCKED_DEPS (Minecraft 26.4 / NeoForge 26.4.0.32-beta)

- **Status:** `BLOCKED_DEPS` (`sable` unported / unavailable for MC `26.4`)
- **Upstream artifact inspected:** `ironsable-1.3.0.jar` (`modId = "ironsable"`, author `duble`, license `All Rights Reserved` / `LicenseRef-duble`)
- **License note:** All Rights Reserved (`LicenseRef-duble`) — no patch diff (`changes.patch.txt`) is committed; no jar was emitted because core ship-physics functionality cannot be compiled or preserved without `sable`.
- **Upstream GL/GLFW scan (`scan_gl.py`):** `ironsable-1.3.0.jar` (`119` classes) = `0/0/0/0/0 GL11=0`.

## Blocking Dependency Analysis
- `META-INF/neoforge.mods.toml` declares `sable` (`type = "required"`, `versionRange = "[2.0.3,2.0.7)"`) alongside `irons_spellbooks`.
- Bytecode inspection of `ironsable-1.3.0.jar` (`119` classes) confirms `40` classes directly depend on `dev.ryanhcode.sable.*` (physics sublevels, ship hull hit/clip conversion via `BlockGetterMixin`, and sublevel entity attachment via `EntityStickExtension`), and `46` classes depend on `io.redspace.ironsspellbooks.*`.
- Neither `sable` nor a 26.4 port of `sable` exists in the server modpack or `SPEC.md`. Direct inspection of `sable-neoforge-1.21.1-2.0.6.jar` (12.99 MB, `LicenseRef-PolyForm-Shield-License-1.0.0`, no 26.x release) confirms **826 classes**, **389 mixins** (`sable.mixins.json` + `sable-neoforge.mixins.json`) across `LevelRenderer`/`RenderChunkRegion`/`ModelBlockRenderer`/`ParticleEngine`/Sodium/Iris/Flywheel/Create, **`GL_SCAN=8/0/0/3/0 GL11=1`** (raw OpenGL staging/render buffers), plus bundled **`veil-neoforge-1.21.1-4.3.2.jar`** (3.36 MB, **956 classes**, **`GL_SCAN=170/0/4/35/0 GL11=34`**) and `sable_rapier-1.21.1-2.0.6.jar` (7.61 MB) — an unbounded rendering-engine rewrite off OpenGL onto MC `26.4` `renderpearl`/Vulkan.
- Per benchmark integrity rules, no stubbed or stripped-down jar was fabricated to force compilation.
