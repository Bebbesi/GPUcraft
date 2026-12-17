# open-parties-and-claims — MC 26.4 Port

- **Modrinth slug:** `open-parties-and-claims`
- **License:** `LGPL-3.0-only`
- **Upstream repo:** `https://github.com/thexaero/open-parties-and-claims`
- **Branch / Commit:** `26.3` @ `bd4d16f`
- **Outcome:** **`BLOCKED (>100 compile errors)`** — hit `javac` 100-error cap across `45` files during `:Common:compileJava` on MC 26.4 / NeoForge `26.4.0.32-beta` (MC 26.4 joined artifacts prepared cleanly via NeoGradle).
- **Build environment target:** Temurin JDK 25, Gradle `9.9.4`, NeoForge `26.4.0.32-beta` (uses NeoGradle `net.neoforged.gradle.userdev 7.1.39`)
- **Patch:** `changes.patch.txt` (`2,911 B`, UTF-8 no BOM, `NUL=False`, relative paths)
- **Summary of prepared changes:**
  1. `gradle.properties`: bumped `minecraft_version` `26.3` -> `26.4`, `minecraft_version_range` `>=26.4 <26.5`, `neoforge_version` `26.4.0.32-beta`, `neoforge_version_range` `[26.4.0.32-beta, 26.5)`.
  2. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.4.1` -> `9.9.4`.
  3. `NeoForge/src/main/resources/META-INF/neoforge.mods.toml`: changed minecraft `versionRange` from `${forge_minecraft_version_range}` to `${minecraft_version_range}`.
  4. `settings.gradle`: removed `"Fabric"` and `"Forge"` subprojects (Fabric Loom `1.16.3` fails with `NumberFormatException: For input string: "3-mojang"`).
  5. `build.gradle`: guarded `System.getenv("local_mod_maven")` against `null` inside `publishing.repositories`.
- **Exact MC 26.4 compile blockers (first 100 errors, 45 files in `:Common:compileJava`):**
  - `Commands.LEVEL_GAMEMASTERS` (35x): moved to `CommandPermissionLevels.LEVEL_GAMEMASTERS` / `Commands.hasPermission(...)` (note: also avoid lambda predicates in `.requires(...)` per runtime crash fix in Wave 7/8).
  - `net.minecraft.commands.SharedSuggestionProvider` (19x): removed/replaced -> migrate to `SuggestionContext.suggest(...)`.
  - `net.minecraft.core.dispenser.DispenseItemBehavior` (6x): removed in 26.4 (`MixinDispenserBlock`).
  - `net.minecraft.client.renderer.RenderPipelines` (7x): removed/replaced -> migrate to `GuiPipeline` (`PartyScreen`, `GuiPlayerIconUtils`, `TexturedButton`).
  - `isHoveredOrFocused()` (1x), `addRenderableOnly(T)` (1x).
