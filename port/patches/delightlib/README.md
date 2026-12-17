# Delight Lib (`delightlib`) — Minecraft 26.4 / NeoForge 26.4.0.32-beta Port

- **Mod ID:** `delightlib`
- **License:** MIT
- **Built artifact:** `delightlib-26.05.01-26.4-neoforge.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)
- **MavenLocal coordinate:** `com.axperty.delightlib:delightlib:26.05.01-26.4-neoforge`
- **Dependencies:** `farmersdelight` (`26.4-1.3.0`)

## Summary of 26.4 Changes
1. **Build & Toolchain:** Updated to MDG `2.0.150`, NeoForge `26.4.0.32-beta`, Minecraft `26.4`, Java `25`, Gradle `9.4.1`, and `vectorwing.farmersdelight:farmers-delight:26.4-1.3.0`.
2. **Compatibility & Builders (`DelightAddon`, `DelightApi`, `*Builder`):**
   - Added `DelightApi` delegating to `DelightAddon.create(...)` for addon compatibility.
   - Set `ResourceKey<Item>` / `ResourceKey<Block>` IDs via `.setId(...)` on all item and block `Properties` created by `KnifeBuilder`, `FoodBuilder`, `CabinetBuilder`, `PlaceableFoodBuilder`, `CrateBuilder`, `BagBuilder`, and `CropBuilder` (explicit crop `Properties` replacing `ofFullCopy(Blocks.WHEAT)`).
   - Lazy-registered `cabinetBlockEntityType` inside `DelightAddon.addCabinetBlock(...)` and guarded capability/setup listeners so addons without cabinets (e.g., `moredelight`) do not register an empty `BlockEntityType`.
   - Migrated `Tier` -> `ToolMaterial` (`ModItems.knifeItem(t)`), `FoodProperties` + `Consumable` (`DataComponents.CONSUMABLE`, `usingConvertsTo`), `SoundType` -> `ResourceKey<BlockSoundSet>` (`BlockSoundSets`), `ItemNameBlockItem` -> `BlockItem`, and `Capabilities.Item.BLOCK` with `VanillaContainerWrapper.of(be)`.
3. **Cabinet Block & Block Entity (`DelightCabinetBlock`, `DelightCabinetBlockEntity`):**
   - Removed `codec()`/`CODEC`, updated `affectNeighborsAfterRemoval`, `getAnalogOutputSignal`, `PiglinAi.angerNearbyPiglins(serverLevel, player, true)`, `ValueInput`/`ValueOutput` serialization, `ContainerUser` `startOpen`/`stopOpen`, `Identifier`, and `Direction.getUnitVec3i()`.
4. **Datagen Hook (`DelightAddon`):** Updated `GatherDataEvent.Client` listener to `event.addProvider(...)`.
