# rftools-utility — MC 26.4 Port

- **Modrinth slug:** `rftools-utility`
- **License:** `MIT`
- **Upstream repo:** `https://github.com/McJtyMods/RFToolsUtility`
- **Branch / Commit:** `26.3_neo`
- **Outcome:** `BLOCKED` (upstream dependency chain `mcjtylib` -> `rftools-base` not yet built in `mavenLocal()`)
- **Build environment:** Temurin JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta`
- **Blocker details:**
  1. Per `@w6-puzzles-mcjty` (board #72), `mcjtylib` (`26.3_neo`) has **87 remaining compile errors** requiring deep MC/NeoForge 26.4 rendering/GUI/DataGen/Tags rewrites (`RenderPipelines`, `OitPipelineSet`, `RenderPassLayout`, `DynamicTexture`, `RegisterMenuScreensEvent`, `DataGen`, `Tags.Items.*`).
  2. `rftools-base` (`26.3_neo`) is build-migrated to ModDevGradle `2.0.150` / NeoForge `26.4.0.32-beta`, blocked on `mcjtylib` publishing to `mavenLocal()`.
  3. `rftools-utility` requires both `com.github.mcjty:mcjtylib:26.4-11.0.6` and `com.github.mcjty:rftoolsbase:26.4-9.0.4` in `mavenLocal()`.
- **Patch:** `changes.patch.txt` (UTF-8 no BOM, relative paths)
- **Summary of prepared changes:**
  1. `gradle.properties`: bumped `version` to `26.4-10.0.3`, added `minecraft_version=26.4`, `neo_version=26.4.0.32-beta`, `mcjtylib_version=26.4-11.0.6`, `rftoolsbase_version=26.4-9.0.4`.
  2. `gradle/wrapper/gradle-wrapper.properties`: bumped wrapper `9.2.1` -> `9.9.4`.
  3. `src/main/resources/META-INF/neoforge.mods.toml`: bumped required ranges for `neoforge` (`[26.4.0.32-beta,)`), `mcjtylib` (`[26.4-11.0.4,)`), `rftoolsbase` (`[26.4-9.0.0,)`), and `minecraft` (`[26.4]`).
- **Next step:** Once `mcjtylib` and `rftools-base` publish to `mavenLocal()`, convert `build.gradle` from `net.neoforged.gradle.userdev` + remote `gradletools.gradle` to standalone `net.neoforged.moddev 2.0.150` (mirroring `rftools-base/build.gradle`) and compile.
