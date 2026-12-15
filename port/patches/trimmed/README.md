# trimmed (Trimmed)

- **Upstream**: https://github.com/dhyces/trimmed
- **Branch/Base**: `1.21.3` (commit `31ed30b`, `common` + `neo` `api`/`main` merged into standalone ModDevGradle project, 105 Java files, **0/0/0/0/0 GL/GLES/GLFW/GSM/B3D calls**)
- **License**: `MIT` (verified locally from repo `LICENSE`)
- **Status**: `BLOCKED_API_REWRITE` (**148 javac errors**, down from **266** in Wave 29; no jar emitted)

## Build
- Standalone project: `C:\Users\SHC\Desktop\bebbe\_build\port-src\trimmed-nf26.4\`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Build command: `compileJava --no-daemon -Dorg.gradle.jvmargs=-Xmx1536m -Dorg.gradle.workers.max=2` (with `-Xmaxerrs 1000`)
- Result: `EXIT=1` — **148 errors** (down from 266; `createMinecraftArtifacts UP-TO-DATE`)
- Diff patch: [changes.patch.txt](changes.patch.txt)

## Wave 29 fixes applied
- Added `options.compilerArgs += ['-Xmaxerrs', '1000']` to `build.gradle` for full error visibility.
- `NeoPlatformHelper.java`: `FMLLoader.getDist()` / `FMLLoader.isProduction()` → `FMLLoader.getCurrent().*`, `.location()` → `.identifier()`.
- Replaced `ResourceKey.location()` → `.identifier()` across 9 files (`KeyResolver`, `AnyTrimItemOverrideProvider`, `BaseTrimDatagenSuite`, `ClientRegistryTagAppender`, `ClientRegistryMapDataProvider`, `RegistryMapAppender`, `ClientRegistryTagDataProvider`, `KeyResolvers`, `Utils`).
- `ClientMapManager.java` & `ClientTagManager.java`: migrated `PreparableReloadListener.reload(...)` to MC 26.4 `SharedState` signature.
- `ItemOverrideReloadListener.java`, `ModelSourceLoader.java`, `ModelTemplateManagerImpl.java`: removed boolean arg from `GsonHelper.parse(...)`.
- `OpenPalettedPermutations.java`: migrated `SpriteSource` to `codec()`, `DiscardableLoader.get(...)`, 3-arg `SpriteContents`, and `Palette`-based `createPaletteMapping(...)`.
- `KeyResolvers.java`: migrated 66 of 68 registry type errors to MC 26.4 `BuiltInRegistries` / `Registries` (`MapCodec<? extends ...>`, `SerializableArgument.Type`, `MaterialCondition`/`MaterialRule`, `DataComponentPredicate.Type`, dynamic `CatVariant`/`FrogVariant`/`WolfVariant`/`DecoratedPotPattern`, `npc.villager.*`, `advancements.triggers.CriterionTrigger`, `advancements.predicates.entity.EntitySubPredicate`; removed obsolete `BLOCK_TYPE` and `SCHEDULE`).

## Remaining MC 26.4 blockers (148 errors)
- **Item model / override pipeline rewrite (~43 errors)**: MC 26.4 removed `BakedOverrides`, `BakedModel`, `ModelResourceLocation`, and `ModelEvent.RegisterAdditional` (`BakedOverridesMixin`, `ItemOverrideProvider`, `SimpleItemOverrideProvider`, `AnyTrimItemOverrideProvider`, `ComponentItemOverrideProvider`, `ItemOverrideRegistry`, `NeoClientHelper`, `ClientHelper`, `ModelHelper*`, `ClientUtil`, `NeoTrimmedClient`).
- **Datagen API rewrite (~70 errors)**: `ExistingFileHelper` removed in NeoForge 26.4 (`TrimDatagenSuite`, `BaseTrimDatagenSuite`, `NeoBase*DataProvider`, `ModelSourceDataProvider`, `ItemOverrideDataProvider`, `Client*DataProvider`, plus `TrimMaterial` / `SmithingTrimRecipeBuilder` / `InventoryChangeTrigger`).
- **Misc (~35 errors)**: `CodecUtil` (7), `TrimmedSpriteSourceTypes` (4), `InfoToast` (4), `KeyResolvers` (2), `MapHandler` (2), `RegistryMapAppender` (2), `TrimmedClient` (2), `TrimModelSource` (1).
