# FTB Quests — Minecraft 26.4 Port Assessment

- **Upstream repo:** `https://github.com/FTBTeam/FTB-Quests`
- **Most recent branch found:** `1.21.11/dev` (**no `26.x` branch exists upstream yet**)
- **License:** All Rights Reserved (PR-ready patch only; do not redistribute jar/assets)
- **Status:** **BLOCKED_UPSTREAM_BRANCH** (no jar emitted)

## Blockers

1. **No `26.x` / `feature/26.3` branch yet** — `FTB-Quests` is 4 major MC versions behind `FTB-Library` (`feature/26.3`) and `FTB-Teams` (`feature/26.3`).
2. **Build system migration required:** `1.21.11/dev` still uses `architectury-loom` `1.13-SNAPSHOT`, `architectury-plugin` `3.4-SNAPSHOT`, `architectury-api` `19.0.1`, Java `21`, and `shadow` `7.1.0`, whereas `FTB-Library` and `FTB-Teams` `feature/26.3` completely dropped Architectury in favor of plain `common`/`fabric`/`neoforge` with Fabric Loom `1.20.2` + ModDevGradle `2.0.150` + Java `25`.
3. **Codebase scale:** 342 Java files (310 `common`, 19 `neoforge`) tightly coupled to MC `1.21.11` GUI/render/command/data APIs and `ftb-library 2111.1.1` / `ftb-teams 2111.1.1`.

## Recommended Next Step

Wait for `FTBTeam/FTB-Quests` to publish its `feature/26.3` (or `26.x`) branch dropping Architectury (matching `FTB-Library` and `FTB-Teams`), then apply the same mechanical `26.3` -> `26.4` migration (`fabric-loom:1.20.2`, `moddev:2.0.150`, Gradle `9.9.4`, `GuiPipeline`, `Math.clamp`, `TextureHandle`, `extractRenderState(GuiGraphicsExtractor)`).
