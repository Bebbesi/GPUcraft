# zero-core2 (`ZeroNoRyouki/ZeroCore2`) — MC 26.4 Port Notes

- **Slug:** `zerocore2`
- **Upstream Source:** `ZeroNoRyouki/ZeroCore2` (`2.4.21` / MC `1.21.1`)
- **License:** `All rights reserved` (restricted; source and patch files are kept out of the public `port/` repository tree; local build workspace lives in `_build/port-src/zerocore2/`)
- **Target:** Minecraft `26.4` / NeoForge `26.4.0.32-beta` / ModDevGradle `2.0.150` / JDK `25`
- **Maven Coordinates Published Locally (`mavenLocal()`):** `it.zerono.mods.zerocore:ZeroCore2:26.4-2.4.21`
- **Output Artifact:** `ZeroCore2-26.4-2.4.21.jar`
- **GL Verification:** `GL_SCAN=0/0/0/0/0 GL11=0` (`scan_gl.py`)

## Port Summary
- Updated build tooling to MDG `2.0.150`, JDK `25` (`options.release = 25`), Minecraft `26.4`, NeoForge `26.4.0.32-beta`, and published `ZeroCore2:26.4-2.4.21` to `mavenLocal()`.
- Eliminated all legacy OpenGL/GLFW/RenderSystem/mixin accessors: removed `zerocore.mixins.json` `client.GuiGraphicsAccessor` (`GuiGraphicsAccessor.java`), migrated UI/text input off GLFW onto `InputConstants`/`MouseButtonEvent`/`KeyEvent`/`CharacterEvent`, migrated `AbstractControl`/`ModContainerScreen`/`AbstractWindowsManager`/`RichText` onto `GuiGraphicsExtractor` + `GuiElementRenderState`/`BlitRenderState`/`GuiPipeline` + `Matrix3x2fStack`, and migrated `VoxelShapeHighlighter`/`ClientProxy` onto `ExtractBlockOutlineRenderStateEvent` + `SubmitNodeCollector` + `AddClientReloadListenersEvent` + `ClientLevel.setSectionRangeDirty`.
- Migrated dynamic models (`AbstractDynamicBakedModel`, `BlockVariantsModel`, `CuboidPartVariantsModel`, `ModModelKey`, `ModBakedModelSupplier`, `MissingModel`) onto `DynamicBlockStateModel`, `StandaloneModelKey<BlockStateModel>`, `BlockStateModelPart`/`SimpleModelWrapper`/`QuadCollection`, and `ModelEvent.{RegisterStandalone,ModifyBakingResult}`.
- Migrated fluid rendering (`SimpleFluidTypeRenderProperties.toUnbakedFluidModel()`, `TintedBucketItem`, `FluidTankRenderer`, `FluidHelper`), VertexConsumers (`TintingRenderTypeBufferWrapper`, `ISpriteAwareVertexBuilder`, `VertexBuilderWrapper`), and NeoForge Transfer API adapters (`ForgeEnergyAdapter`, `FluidTank`, `ItemStackHolder`, `TileEntityItemStackHandler`, `FluidHandlerForwarder`, `ItemHandlerForwarder`, `RecipeIngredientSourceWrapper`, `RecipeResultTargetWrapper`).
- Updated block/item/entity/command/codec APIs (`BlockSoundSets`, 4-arg `isViewBlocking`, `CompoundTag` `Optional` getters, `Math.clamp`, `Permissions.COMMANDS_GAMEMASTER`, `ExtendedMenuSupplier`/`IMenuProviderExtension`, `IModRecipe`, `assets/zerocore/items/debugtool.json`).
- Migrated `FluidStackRecipeResult` and `ItemStackRecipeResult` (`CODECS`, internal storage, `getId()`, `getAmount()`, `asSlotDisplay()`, `toString()`, lazy `getResult()`) onto `FluidStackTemplate` and `ItemStackTemplate` (`FluidStackTemplate.CODEC` / `STREAM_CODEC` and `ItemStackTemplate.CODEC` / `STREAM_CODEC`), deferring `FluidStackTemplate.create()` / `ItemStackTemplate.create()` until runtime recipe execution so `RegistryDataLoader` never constructs `FluidStack`/`ItemStack` before NeoForge binds `DataComponents` to `Holder<Fluid>`/`Holder<Item>`.
- Registered client-side payload handlers for bidirectional `zerocore:tile_command` (`TileCommandMessage`) and `zerocore:internal_command` (`InternalCommandMessage`) via `RegisterClientPayloadHandlersEvent` in `ClientProxy`.
