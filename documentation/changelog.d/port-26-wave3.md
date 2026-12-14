# MC 26.4 port wave 3

- **BUMP mods (`port/BUMP_REPORT.md`, `port/modlist.26.4.lock.json`)**: downloaded and SHA-512 verified **108/108** NeoForge 26.4 jars from Modrinth (including 4 newly bumped client mods: `sodium`, `sodium-extra`, `reeses-sodium-options`, `immediatelyfast`), GL-scanned all 108 jars (+ `META-INF/jars/`), and passed dedicated server boot test (**`Done (9.377s)!`** with **74** jars: 69 `BUMP` + 5 ported `Mekanism*` and `noisiumforked`).
- **8 new open-source MC 26.4 jars compiled into git-ignored `_build/port-26-jars/`** (16 total ported/own jars):
  - `appliedenergistics2-26.4.0-homebaked.jar` (`LGPL-3.0`, official `26.4` branch, 0 patches)
  - `Bookshelf-neoforge-MC26.4-26.4.0.0.jar` (`LGPL-2.1-only`, from `26.3`)
  - `AttributeFix-neoforge-MC26.4-26.4.0.0.jar` (`LGPL-2.1-only`, from `26.3`, 0 Java edits)
  - `EnchantmentDescriptions-neoforge-MC26.4-26.4.0.0.jar` (`LGPL-2.1-only`, from `26.3`, 0 Java edits)
  - `getittogetherdrops-neoforge-26.4-1.4.jar` (`MIT`, 1-line fix `SERVER` -> `SYNCED`)
  - `ritchiesprojectilelib-neoforge-26.4-2.1.2+mc26.4-neoforge.jar` (`MIT`)
  - `CerbonsAPI-NeoForge-26.4-1.5.0+mc26.4-neoforge.jar` (`LGPL-3.0-only`)
  - `Atlas-Lib-26.4-1.1.14.jar` (`LGPL-2.1-only`)
- **Adversarial review (`port/REVIEW_SCASSABALLE.md`)**: applied critical/high fixes to `oalgocraft-core` (`AgeJeiPlugin` restore cache, `CoreEvents` NBT/parseInt/bitmask, `curios` beta version range), `oalgocraft-client` (`TitleScreenMixin` UV-offset pan + `START_NANOS`, `TitleButtonMixin` single `Minecraft.getInstance()` + keyboard focus), and `port/platform/` (verified Java 25 LTS flags: `-XX:+UseCompactObjectHeaders`, `-XX:+UseStringDeduplication`, `-XX:+DisableExplicitGC`, `-Dneoforge.readTimeout=300`, `-Dfile.encoding=UTF-8`, optional `-AotCache`; fixed `run-client.ps1` `JAVA_TOOL_OPTIONS` and `--args` bugs).
- Documented `hybrid-api` as ARR (rejected despite Modrinth MIT tag), plus partial/deferred notes for `playeranimator`, `trimmed`, `yungs-api`, `formicapi`, `azimuth-api`, `common-storage-lib`, `platform`, `dragonlib`.
- The 1.21.1 pack is unchanged.
