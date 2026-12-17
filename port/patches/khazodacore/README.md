# khazodacore — MC 26.4 / NeoForge `26.4.0.32-beta` Port (dep for `bronze`)

- **Source:** `https://github.com/khazoda-mods/khazodacore` (branch `26.4`)
- **License:** `GPL-3.0-only`
- **Output jar:** `khazodacore-neoforge-1.0.4+26.4.jar` (43 classes, published to `mavenLocal()`)
- **Bytecode scan:** 0 `org/lwjgl/opengl/`, 0 `org/lwjgl/opengles/`, 0 `org/lwjgl/glfw/`, 0 `GlStateManager`, 0 `blaze3d/opengl`
- **Status:** `COMPILED` + `mavenLocal()`
- **Changes:** Bumped `neoforge_version=26.4.0.32-beta`; disabled `fabric` subproject (`fabric-loom` cache access) and `mustRunAfter(project(':fabric').tasks.named('runDatagen'))`.
- **Patch:** `changes.patch.txt` (UTF-8 no BOM, LF)
