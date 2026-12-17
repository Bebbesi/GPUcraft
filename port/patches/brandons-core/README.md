# BrandonsCore MC 26.4 / NeoForge 26.4.0.32-beta Port

- **Upstream:** `brandon3055/BrandonsCore` (`1.21.1` branch, mod version `3.2.1.9999`)
- **Port target:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, Java `25`, `CodeChickenLib` `26.4-4.6.1.1`
- **License:** CoFH "Don't Be a Jerk" License (All Rights Reserved — README-only patch entry; no source patch distributed)
- **Output artifact:** `BrandonsCore-26.4-3.2.1.9999.jar` (published to `mavenLocal()` as `com.brandon3055.brandonscore:BrandonsCore:26.4-3.2.1.9999`)

## Key Changes
1. **Build & Dependencies:** Configured Java 25 toolchain, NeoForge `26.4.0.32-beta`, and `io.codechicken:CodeChickenLib:26.4-4.6.1.+` via `mavenLocal()`.
2. **NeoForge 26.4 Transfer API & Capabilities:**
   - Added MC 26.4 compatibility layers (`INBTSerializable`, `IItemHandler`, `IItemHandlerModifiable`, `ItemStackHandler` backed by `ItemStacksResourceHandler` + `Transaction.openRoot()`).
   - Ported `IOPStorage` / `OPStorage` / `OPWrappers` / `EnergyUtils` / `TileCapabilityManager` to `Capabilities.Energy.{BLOCK, ITEM}` (`EnergyHandler`, `ItemAccess.forStack`, `SnapshotJournal<Long>`).
   - Ported `SlotCheckValid` onto `ResourceHandlerSlot` with `Slot.Section.CONTAINER`.
3. **MC 26.4 Core & Serialization:**
   - Updated `TileBCore`, `InventoryDynamic`, `Managed*`, `Filter*`, `WorldEntity*`, `MultiBlockManager` to `ValueInput`/`ValueOutput`, `Codec`/`StreamCodec`, `SavedDataType`, `SimpleJsonResourceReloadListener`, `CompoundTag.get*Or`/`read`/`store`.
   - Updated commands (`CommandTPX`, `BCUtilCommands`, `BCClientCommands`) to `PermissionCheck`, `Relative`, `TeleportTransition`, `NameAndId`, `UserNameToIdResolver`, `IdentifierArgument`, `net.minecraft.commands.arguments.{IntegerArgument,StringArgument}` (`SerializableArgument`, replacing `com.mojang.brigadier.arguments.*ArgumentType` across `BCUtilCommands` and `BCClientCommands`), and `SuggestionProviders.serverOnly(...)` (`ServerOnlyCustomSuggestion`) for all 3 server `.suggests(...)` providers in `BCUtilCommands`.
   - Ported `LivingEntityMixin` onto `LivingEntity#canGlide(boolean)` & `updateFallFlying()` and `ElytraLayerMixin` onto `WingsLayer#submit` + `AvatarRenderState`.
4. **RenderPearl Graphics, UI & Shaders:**
   - Replaced all legacy GL11 (`ScissorHelper`), `SimpleTexture`/`TextureUtil`/`RenderSystem.recordRenderCall` (`ThreadedImageDownloader` -> `TextureProvider<TextureContents, TextureResources>`), `MultiBufferSource`, `RenderStateShard`, `RenderGuiEvent`, and `RegisterShadersEvent` (`BCShader`, `BCShaders`) usages with MC 26.4 RenderPearl equivalents (`SubmitNodeCollector`, `SubmitCustomGeometryEvent`, `ExtractBlockOutlineRenderStateEvent`, `RenderTypes`, `RenderHudEvent`, `AddClientReloadListenersEvent`, `GuiElementRenderState`, `TextureSetup`).
   - Rebuilt and republished against `CodeChickenLib-26.4-4.6.1.1` (`PacketCustomChannel` `RegisterClientPayloadHandlersEvent` fix for `brandonscore:network` clientbound payload handlers).
   - Verified zero LWJGL OpenGL/GLFW/shader compilation violations (`GL_SCAN=0/0/0/0/0 GL11=0`, `JiJ: []`).
