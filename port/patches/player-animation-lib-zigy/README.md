# player-animation-lib-zigy (ZigyTheBird Player Animation Library)

- **Upstream**: https://github.com/PlayerAnimationLibrary/PlayerAnimationLibrary
- **Branch/Base**: `main` @ `fd1af98` (`v1.3.1+mc.26.x`) — official 26.4-capable branch (`modId = "player_animation_library"`)
- **License**: `MIT` (verified from repo `LICENSE`)
- **Status**: `COMPILED_AND_SCANNED` (`0/0/0/0/0` GL/Vulkan scan; pending R3 live server boot)

## Build
- Workspace project: `_build/port-src/player-animation-lib-zigy/`
- Toolchain: Temurin JDK 25 (`25.0.5.1+2`), Gradle `9.4.1`, `org.redlance.graft:0.2.3`, NeoForge `26.4.0.32-beta`
- Built jar: `_build/port-26-jars/PlayerAnimationLib-1.3.1+mc.26.x-26.4-neoforge.jar` (nested `META-INF/jars/`: `PlayerAnimationLibCore-1.3.1+mc.26.x.jar`, `smalt-0.1.0-pal.5.jar`, `services-1.5.3.jar`, `mochafloats-{parser,lexer,runtime}-6.3.0.jar`)
- Maven Local publications (`mavenLocal()`, `com/zigythebird/playeranim/`):
  - `com.zigythebird.playeranim:PlayerAnimationLibCore:1.3.1+mc.26.x`
  - `com.zigythebird.playeranim:PlayerAnimationLibNeo:1.3.1+mc.26.x:26.4-neoforge`
- Diff patch: [changes.patch.txt](changes.patch.txt)

## Changes Applied
- `gradle.properties`:
  - Pinned `neoforge_version = 26.4.0.32-beta` (up from `26.4.0.0-beta`), lowered `org.gradle.jvmargs=-Xmx1536m`, and set `earth.terrarium.cloche.allow-maven-artifact-id=true`.
- `minecraft/build.gradle`:
  - Added `include(project(":core")) { transitive = false }` inside `graft.common.includes` so `PlayerAnimationLibCore` (`FMLModType: GAMELIBRARY`) is packaged into `META-INF/jars/` of `264NeoforgeIncludeJar`.
  - Registered `neoforge264` `MavenPublication` (`artifactId = "PlayerAnimationLibNeo"`) publishing `264NeoforgeIncludeJar` to `mavenLocal()` without triggering `remap264*` (`client_mappings` does not exist on unobfuscated MC 26.4).
- `PalVersionCompat` / `Pal26_4VersionCompat` / `PalPre264VersionCompat` / `PlayerAnimCommands`:
  - Added `PalVersionCompat.getInteger(CommandContext<?>, String)` (implemented via `net.minecraft.commands.arguments.IntegerArgument.getInteger` on 26.4 and `IntegerArgumentType.getInteger` on pre-26.4) and migrated `PlayerAnimCommands` away from direct `com.mojang.brigadier.arguments.IntegerArgumentType` bytecode references (`0` hits in the 26.4 jar; no `.requires(...)` lambdas).

## Bytecode GL/Vulkan Scan
- `PlayerAnimationLib-1.3.1+mc.26.x-26.4-neoforge.jar` (incl. all nested `META-INF/jars/*.jar`): `GL_SCAN=0/0/0/0/0 GL11=0`
- `PlayerAnimationLibCore-1.3.1+mc.26.x.jar`: `GL_SCAN=0/0/0/0/0 GL11=0`
