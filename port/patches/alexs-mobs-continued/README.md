# alexs-mobs-continued

- **Upstream**: https://github.com/Codx-org/AlexsMobsContinued
- **Branch/Base**: `main` @ `e0dda18` (v2.2.3, Stonecutter multi-version tree; highest NeoForge node is `neoforge("26.3")`, no `26.4` node)
- **License**: `GPL-3.0-only` (Modrinth metadata; `stonecutter.properties.toml` notes `LGPL-3.0`)
- **Status**: `BLOCKED_MISSING_DEP_AND_VERSION`

## Findings
- Uses Stonecutter `0.9.2` with `build-logic` and `org.gradle.java.home=/usr/lib/jvm/java-21-openjdk` hardcoded in `gradle.properties`.
- Hard dependency on **`codx:codxlib:1.6.0-neoforge+26.3`** from `mavenLocal()` (source repo: https://github.com/Codx-org/codxlib, `main` @ `5bc0ab9`), which is not yet ported or built for MC 26.4 / NeoForge `26.4.0.32-beta`.
- Large content mod (5,183 files in repo); requires porting `codxlib` to 26.4 first, then adding a `neoforge("26.4")` Stonecutter node and migrating all MC 26.3 → 26.4 rendering/registry/sound/fluid/GUI APIs.
