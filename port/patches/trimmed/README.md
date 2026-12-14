# trimmed (Trimmed)

- **Upstream**: https://github.com/dhyces/trimmed
- **Branch/Base**: `1.21.3` (commit `31ed30b`, `common` + `neo` `api`/`main` merged into standalone ModDevGradle project, 107 Java files, 0 GL/LWJGL calls)
- **License**: `MIT` (verified locally from repo `LICENSE`)
- **Status**: `BLOCKED_API_REWRITE` (**100+ javac errors** — hit default `javac` cap of 100; no jar emitted)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\trimmed-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD FAILED in 4m 28s` (100+ errors, hit javac cap)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8, relative paths, 72 modified files: `ResourceLocation` -> `Identifier`, mixin `compatibilityLevel` -> `JAVA_25`, standalone `neoforge.mods.toml`)

## Confirmed MC 26.4 blockers
- **Removed item model / override pipeline**: MC 26.4 replaced `net.minecraft.client.resources.model.BakedModel` and `ModelResourceLocation` (used throughout `ItemOverrideProvider`, `SimpleItemOverrideProvider`, `AnyTrimItemOverrideProvider`, `ComponentItemOverrideProvider`, `ModelHelper`, etc.) with the new `ItemModel` / `ClientItem` pipeline.
- **Registry/package refactor in `KeyResolvers.java`**: `PlacementModifierType`, `RuleTestType`, `Schedule`, `StructurePlacementType`, `StructureProcessorType`, `VillagerProfession`, `VillagerType`, `EntitySubPredicate`, `ItemSubPredicate`, `CriterionTrigger` moved/changed.
- **Datagen API rewrite**: `NeoBaseMapDataProvider`, `ModelSourceDataProvider`, `NeoBaseClientTagDataProvider`, `BaseTrimDatagenSuite`, `ItemOverrideDataProvider`, `Client*MapDataProvider`.
- **Recommendation**: Wait for upstream 26.x rewrite or redesign trimmed's item-override core against MC 26.4 `ClientItem` / `ItemModel` APIs.
