# Ponder & Catnip (`ponder` / `catnip`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port Notes

## Port Status (Compiled, Published to `mavenLocal()` & GL-Scanned)
- **Artifacts:**
  - `net.createmod.ponder:ponder-neoforge:1.0.99999+mc26.4` -> `_build/port-26-jars/ponder-neoforge-1.0.99999+mc26.4.jar` (`331,193` bytes, SHA-256 `EF3BF827D9F9AD2115586E153071680F11828105BB9F3B9A1744EBA173CD62D2`)
  - `net.createmod.catnip:catnip-neoforge:1.0.99999+mc26.4` -> `_build/port-26-jars/catnip-neoforge-1.0.99999+mc26.4.jar` (`624,095` bytes, SHA-256 `76EDA2C9BA1BAF2B7854046DF47983FB3BB2E10EC41969146A2FA5649AE05132`)
- **Bytecode GL/Vulkan Scan (`scan_gl.py`):** **`GL_SCAN=0/0/0/0/0 GL11=0`** on both `ponder-neoforge` and `catnip-neoforge`.
- **Patch Hygiene (`changes.patch.txt`):** `121` files (`218,039` bytes), `CR=0`, `NUL=0`, `BOM=False` (`git apply --numstat` verified).

## Key MC 26.4 / NeoForge 26.4 Migrations & Runtime Fixes
- **Core / Commands:** Migrated `FlySpeedCommand` (`FloatArgument`) and `ConfigCommand` (`StringArgument`) to MC `26.4` `SerializableArgument` types + NeoForge `26.4` `Commands.hasPermission(...)` / `SuggestionProviders.serverOnly(...)`.
- **Client Vulkan Mixins:**
  - `catnip-common-client:MinecraftMixin`: Retargeted screen-tick wrap from `Minecraft.tick()` -> `Gui`.
  - `catnip-neoforge:LevelRendererMixin`: Updated `allChanged`/`repositionCamera(...)V` -> `invalidateCompiledGeometry`/`repositionCamera(...)Z`.
  - `catnip-common-client:SubmitNodeCollectionMixin`: Removed MC 26.4-deleted `wasUsed`/`clear`.
  - `catnip-common-client:LightingAccessor`: Updated `@Invoker("updateBuffer")` signature to `(Lighting.Entry, Vector3fc, Vector3fc)`.
  - `ponder-common-client:AbstractContainerScreenAccessor`: Updated `@Accessor("hoveredSlot")` -> `@Invoker("getRawHoveredSlot")`.
- **Client `FMLLoadCompleteEvent` Pre-Component-Bind Fix (`PonderTag` / `PonderTagBuilder`):**
  - Root cause: `PonderNeoforgeClient.ModBusClientEvents.loadCompleted` (`FMLLoadCompleteEvent`) invokes `PonderClient.modLoadCompleted()` -> `PonderIndex.registerAll()` before MC `26.4` binds default item data components (`DefaultDataComponentsBoundEvent`), causing `PonderTagBuilder.item(ItemLike, ...)` -> `new ItemStack(item)` to throw `NullPointerException: Components not bound yet` for `create` (`AllCreatePonderTags`) and Create addons.
  - Fix: Updated `PonderTagBuilder` (`Supplier<ItemStack>` `itemIcon` / `mainItem`) and added a lazy `Supplier<ItemStack>` constructor overload + lazy `getItemIcon()` / `getMainItem()` resolution on `PonderTag` (preserving the legacy 4-arg `ItemStack` constructor for binary compatibility).
  - Verified via `VerifyPonderLoadComplete` (`-Xverify:all`, `Dist.CLIENT`): `PRE_BIND_CONFIRMED=true` -> `PONDER_LOAD_COMPLETE_OK=true TAGS=2 SCENES=8`, post-bind `LAZY_TAG_MAIN_ITEM_OK=1 minecraft:redstone`, `CREATE_PONDER_PLUGIN_LINK_OK=true`.
