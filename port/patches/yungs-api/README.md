# yungs-api — MC 26.4 Port Assessment

- **Modrinth slug:** `yungs-api` (12 pack dependents)
- **License:** `LGPL-3.0-only` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/YUNG-GANG/YUNGs-API`
- **Branch / Commit:** `26.1.2` @ `9fe52c3`
- **Outcome:** `PARTIAL_BLOCKED_WORLDGEN_REWRITE` (**90 javac errors** in `:Common:compileJava`, 0 GL issues)
- **Build environment:** Temurin JDK 25 (`25.0.5.1+2`), Gradle `9.9.4`, ModDevGradle `2.0.150`, NeoForge `26.4.0.32-beta`, NeoForm `26.4-1`
- **Patch saved:** `changes.patch.txt` (UTF-8, relative paths — excludes `:Fabric` because Fabric Loom `1.15.5` throws `NumberFormatException: For input string: "3-mojang"`, bumps ModDevGradle `2.0.141` -> `2.0.150` and NeoForge/NeoForm to `26.4`)
- **No jar emitted.**
- **Main blockers (90 unique errors across 31 files in `Common/`):**
  - `LocateReplacerDataPackResources.java` (13): MC 26.4 `PackResources` / `Pack.ResourcesSupplier` refactor.
  - `AutoRegisterFieldRouter.java` (8): removed `CriterionTrigger` (moved), `PlacementModifierType`, `StructurePlacementType`.
  - `JigsawStructureAssembler.java` (7): MC 26.4 structure/jigsaw API changes.
  - `BeardifierMixin.java` (6) & `NoiseChunkMixin.java` (4): MC 26.4 removed `DensityFunction` / `DensityFunctions`.
  - `NoMagmaInStructuresMixin.java`, `NoDeltasInStructuresMixin.java`, `NoVinesInStructuresMixin.java`, `NoBasaltColumnsInStructuresMixin.java` (14 combined): MC 26.4 worldgen feature mixins.
  - `StructureEntityProcessorBuilder.java` (4) & `IStructureProcessorHelper.java` (1): `StructureProcessorType` is no longer generic.
  - `EnhancedBeardifierHelper.java` (3): `StructureManager.startsForStructure(int, int, ...)` replaces `ChunkPos` overload.
  - Plus smaller deltas in `EnhancedExclusionZone`, `EnhancedRandomSpread`, `LocateCommandMixin`, `YungJigsaw*` pool elements, and `condition/*`.
- **Recommendation:** Requires a dedicated worldgen/structure mixin migration pass (or waiting for YUNG's upstream `26.2`/`26.3`/`26.4` branch).
