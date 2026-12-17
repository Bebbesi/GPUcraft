# Biolith (`biolith`) — MC 26.4 / NeoForge `26.4.0.32-beta`

- **Upstream repo:** `https://github.com/TerraformersMC/Biolith` (`26.3` branch)
- **Status:** **COMPILED**
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\biolith-neoforge-3.8.0-beta.2+26.3.99cccd3.jar`
- **Changes:**
  - `build.gradle` & `gradle-wrapper.properties`: bumped `org.relativitymc.neo-loom` to `1.19.5` and Gradle to `9.9.3` (fixes `NumberFormatException: "3-mojang"`).
  - `gradle.properties`: `enabled_platforms=neoforge`, `minecraft_version=26.4`, `neoforge_version=26.4.0.32-beta`.
  - `neoforge/build.gradle`: wired local `TerraBlender-neoforge-26.4-26.3.0.0.10.jar` (`compileOnly`).
  - `biolith.classtweaker` & `BiolithDescribeCommand.java`: `BiomeResolver` -> `NoiseBiomeResolver`.
  - `BiomePerimetersImpl.java`: `world.getUncachedNoiseBiome` -> `world.getUncachedBiome`.
  - Replaced `Mth.clamp(...)` with `Math.clamp(...)` in `DimensionBiomePlacement.java`, `BiolithGeneralConfig.java`, `EndBiomePlacement.java`, `BiomePerimetersImpl.java`.
- **Patch:** `changes.patch.txt`
