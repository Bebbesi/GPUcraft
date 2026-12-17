# atlas-lib — MC 26.4 / NeoForge 26.4.0.32-beta Port Notes

- **Upstream**: `https://github.com/SmileycorpMC/Atlas-Lib` (branch `1.21`, commit `a0349da`)
- **License**: `LGPL-2.1-only` (verified in `LICENSE`)
- **26.x branches**: None
- **GL / RenderSystem / GLFW hits**: 0
- **Status**: **PASS** (`BUILD SUCCESSFUL in 24s`, 0 errors, 1 deprecation warning)
- **Built jar**: `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\Atlas-Lib-26.4-1.1.14.jar` (96,114 bytes)
- **Patch**: `changes.patch.txt` (21 files, UTF-8, no BOM, relative paths)

## Summary of Changes
- **Build & metadata**: Migrated NeoGradle `7.0.142` -> ModDevGradle `2.0.150`, Gradle `9.9.4`, Java toolchain `25`, MC `26.4`, NeoForge `26.4.0.32-beta`, `loader_version_range=[13,)`.
- **Access transformer**: Updated `f_38281_`/`f_38279_` on `Boat` to Mojmap `lastYd`/`status` on `net.minecraft.world.entity.vehicle.boat.AbstractBoat`.
- **API migrations**:
  - `ResourceLocation` -> `Identifier` (`Metal`, `MetalShape`, `PlayerTextureRenderer`, `RenderingUtils`).
  - `PlayerTextureRenderer`: Replaced removed Apache `HttpClient` with `java.net.http.HttpClient`; migrated to `PlayerSkin` record + `PlayerModelType` + `ClientAsset.Texture.texturePath()` + `mc.services().sessionService()` + `SkinManager.createLookup`.
  - `RenderingUtils`: `BakedModel` -> `BlockStateModel`, `BakedQuad` -> `geometry.BakedQuad`, `RenderTypes.solidMovingBlock()`, added missing `quads.add(builder.bakeQuad())`; `drawText` uses `Font.prepareText` (note: callers should migrate to `GuiGraphicsExtractor.text` since MC 26.4 removed `Font.drawInBatch`/`DisplayMode`).
  - `FoliageBlockColour`/`GrassBlockColour`: `BlockColor` -> `BlockTintSource`; `FoliageItemColour`: `ItemColor` -> `ItemTintSource` with `MapCodec`.
  - `ToolSet`: `Tier`/`SwordItem`/`HoeItem`/`AxeItem`/`ShovelItem` -> `ToolMaterial` + `Item.Properties.sword/hoe/pickaxe/axe/shovel`.
  - `ArmourSet`: `ArmorItem`/`Tier`/`ObfuscationReflectionHelper` -> `ArmorMaterial`/`ArmorType` + `Item.Properties.humanoidArmor`.
  - `DataType`: `CompoundTag::get*` -> `get*Or(key, default)` for Optional NBT getters.
  - `DataUtils`: `ItemStack.save`/`parseOptional` -> `ItemStack.OPTIONAL_CODEC` with `NbtOps`; `getList("Inventory", 10)` -> `getListOrEmpty("Inventory")`; `FMLLoader.getLoadingModList()` -> classloader `getResourceAsStream`.
  - `FileLogger`: `ClickEvent.OpenFile` / `HoverEvent.ShowText`.
  - `BlockUtils`: `EntityType.OCELOT`/`PARROT` -> `EntityTypes.OCELOT`/`PARROT`.
  - `PropertyString`: Added `getInternalIndex(String)`.
  - `VecMath`: `Direction.getNearest(Vec3)` -> `Direction.getApproximateNearest(Vec3)`.
  - `FuelHandler` / `AtlasLib`: Removed `FurnaceFuelBurnTimeEvent` listener (kept `FUEL_MAP` API) and (Wave 5 fix) removed dangling `NeoForge.EVENT_BUS.register(FuelHandler.INSTANCE)` from `AtlasLib` constructor.

## Known Caveats
- Not yet runtime boot-tested on MC 26.4 server/client.
- `RenderingUtils.drawText` prepares text without drawing (MC 26.4 removed `Font.drawInBatch`).
- `FuelHandler` event hook removed pending NeoForge 26.4 data-map/fuel event migration.
