# mekanism-curios (Mekanism Curios)

- **Upstream**: https://github.com/TonimatasDEV/MekanismCurios
- **Branch/Base**: `ver/1.21.1` (18 Java files, `modVersion=1.2.2`)
- **License**: `MIT` (verified locally)
- **Status**: `COMPILED` (30 errors -> 0 errors; ported cleanly to MC 26.4 + NeoForge `26.4.0.32-beta` + Mekanism `10.8.0` Transfer API + Curios `18.0.0-beta.2+26.4`)

## Key changes (`changes.patch.txt`)
- `build.gradle.kts` / `gradle.properties`: `moddev 2.0.150`, JDK 25, local 26.4 jars (`Mekanism-26.4-10.8.0.homebaked.jar`, `curios-neoforge-18.0.0-beta.2+26.4.jar`).
- `util/KeyBinding.java`: removed `org.lwjgl.glfw.GLFW` -> `InputConstants.Type.KEYBOARD`, `InputConstants.KEY_Y/U/I`, `KeyMapping.Category.register(Identifier...)`.
- `MekanismCuriosClient.java`: `ClientPacketDistributor.sendToServer(...)`, dropped removed `bus = EventBusSubscriber.Bus.MOD`.
- `networking/OpenSlotActionPacket.java`: `ResourceLocation` -> `Identifier`.
- `util/CuriosSlots.java`: `NeoForgeStreamCodecs.enumCodec(CuriosSlots.class)` with `FriendlyByteBuf`.
- `mixins/MekanismItemContainerMixin.java`: `inventory.selected` -> `inventory.getSelectedSlot()`.
- `networking/QuickTeleportActionPacket.java`: ported to `FrequencyAware` (`mekanism.common.component`), `FrequencyTypes.TELEPORTER`, `ItemAccess.forStack`, `Transaction.openRoot()`, `AutomatedEnergyHandler.manual(Capabilities.ENERGY.getCapability(itemAccess))`, `ServerLevel`, `TeleportTransition.DO_NOTHING`.

## Output
- `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\mekanismcurios-26.4-1.2.2.jar` (99,475 bytes)
- GL/LWJGL bytecode scan: `opengl=0 opengles=0 glfw=0 other=0` (**0/0/0**)
- Patch: `port/patches/mekanism-curios/changes.patch.txt` (19,362 bytes, UTF-8 no BOM, LF, `NUL=False`)
