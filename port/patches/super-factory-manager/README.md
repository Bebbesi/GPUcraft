# super-factory-manager — MC 26.4 Port Assessment

- **Modrinth slug:** `super-factory-manager`
- **License:** `MPL-2.0`
- **Upstream repo:** `https://github.com/TeamDman/SuperFactoryManager`
- **Branch:** `26.1.2` (`4.34.0`, MC `26.1.2`, NeoForge `26.1.2.72`)
- **Outcome:** `BLOCKED_CUSTOM_LOCKFILE_BUILDSYSTEM`
- **Size:** 1,148 Java files under `platform/minecraft/src/`
- **No jar emitted.**

## Blockers
- Uses a custom versioned NeoGradle `7.1.27` lockfile buildsystem (`gradle/plugins/${minecraft_version}/plugin-classpath.txt` and `gradle/dependencies-from-lock.gradle`) with no `26.4` plugin classpath or lockfile.
- Modrinth API returned transient HTTP 500 during Wave 14 sweep.

## Recommendation
Re-check Modrinth for an upstream `26.4` jar once the transient Redis error clears, or wait for upstream `26.4` branch with lockfile.
