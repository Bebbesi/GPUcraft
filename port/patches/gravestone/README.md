# gravestone (Gravestone Mod)

- **Artifact**: `gravestone-neoforge-1.0.42+26.4.jar` (`1.0.42`, MC `26.4`)
- **License**: `All rights reserved` (verified from `META-INF/neoforge.mods.toml`) — `README.md` only; no decompiled source or diff committed.
- **Status**: `BUILT` (`gravestone-neoforge-1.0.42+26.4.jar`, `331775` bytes, `GL_SCAN=0/0/0/0/0 GL11=0`)

## Build
- Standalone decompiled workspace (local build dir, not committed): `port-src/gravestone-nf26.4/`
- Toolchain: JDK 25, Gradle `9.4.1`, `net.neoforged.moddev:2.0.150`, `neoforge:26.4.0.32-beta`
- Result: `BUILD SUCCESSFUL in 8s` (`0` errors)
- Output jar: `port-26-jars/gravestone-neoforge-1.0.42+26.4.jar` (`331,775` bytes)

## Fixes applied (NeoForge `26.4.0.32-beta` compatibility)
- `GravestoneClientMod`: migrated removed `DeferredClientRegister.BlockEntityRenderers` / `DeferredClientRegister.EntityRenderers` to `DependentDeferredRegister.createBlockEntityRenderers("gravestone")` and `DependentDeferredRegister.createEntityRenderers("gravestone")`, registered on `eventBus`.
- `corelib.inventory.ContainerFactoryTileEntity`: migrated removed `net.neoforged.neoforge.network.IContainerFactory` to `net.neoforged.neoforge.network.ExtendedMenuSupplier<T>`.
- `corelib.inventory.TileEntityContainerProvider`: migrated removed 2-arg `ServerPlayer.openMenu(MenuProvider, Consumer<RegistryFriendlyByteBuf>)` to 1-arg `serverPlayer.openMenu(MenuProvider)` paired with `IMenuProviderExtension#writeClientSideData(AbstractContainerMenu, RegistryFriendlyByteBuf)` writing `tileEntity.getBlockPos()`.
- `tileentity.render.GravestoneRenderer`: fixed decompiled default interface super call (`BlockEntityRenderer.super.extractRenderState(...)`).
- Recompilation type/generic cleanups from bytecode decompilation in `Death`, `CommonRegistry`, `EnergyUtils`, `TagUtils`, `GhostPlayerEntity`, and `ServerConfig`.
