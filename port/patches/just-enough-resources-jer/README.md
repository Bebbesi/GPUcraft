# just-enough-resources-jer — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

- **Source:** `https://github.com/way2muchnoise/JustEnoughResources` (`26.1`, `CommonApi` + `Common` + `NeoForge` merged into standalone ModDevGradle project, 129 Java files, `0/0/0/0/0` GL)
- **License:** `LicenseRef-Dont-Be-a-Jerk`
- **Side:** Client-only
- **Status:** `BUILT` (**0 errors**, 1 warning, `BUILD SUCCESSFUL in 29s`)

## Build
- Standalone project: `_build/port-src/just-enough-resources-jer-nf26.4/`
- Toolchain: JDK 25 (`Temurin 25.0.5.1`), Gradle `9.9.4`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`, JEI `32.4.0.8`
- Artifact: `_build/port-26-jars/JustEnoughResources-NeoForge-26.4-1.10.1.local.jar` (`298,974` B, GL=`0/0/0/0/0`)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8 no-BOM, LF, relative paths, 943 lines)

## Port Notes
- Added `jeresources.util.Tuple` compat shim; replaced `net.minecraft.util.Tuple` imports in 3 registry impl files.
- Migrated loot number providers to MC 26.4 `ContextIntProvider` / `ContextFloatProvider` (`Holder<...>`), `UniformContainerBase` (reflection helper for `weight`), `LootConditionHelper`, `ILootTableHelper`, `neoforge/LootTableHelper`.
- Updated `EntityTypes.{VILLAGER,WANDERING_TRADER,SHEEP}`, `cubemob.{Slime,MagmaCube}`, `VanillaRegistries.createWorldLookup()`, `TradeSet.trades()`, `Language.getInstance().has(...)`, `MouseHandler.getScaledXPos(...)`, `ModConfig.Type.SYNCED`, `Block.getDrops(...)`, `ServerLevel` / `ClientLevel` constructors, `GuiPipeline.TEXTURED`, `PoseStack.rotate(...)`, `Math.clamp(...)`, `PreviewGeometryBounds.setUv3(...)`, `SubmitNodeCollection(false, null)`.
- Removed `BlockBehaviour.getCloneItemStack` from `accesstransformer.cfg` (caused NeoForm recompile error) and switched `MapKeys` to `state.getCloneItemStack(...)`.
