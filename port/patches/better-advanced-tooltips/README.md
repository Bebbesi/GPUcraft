# better-advanced-tooltips — MC 26.4 Port

- **Modrinth slug:** `better-advanced-tooltips`
- **License:** `MIT` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/latvian-dev/better-advanced-tooltips`
- **Branch / Commit:** `2603` @ `bc60d25`
- **Outcome:** `PASS`
- **Built jar:** `better-advanced-tooltips-2604.1.1-local.1797492811.jar` (`37,624` B)
- **Build environment:** Temurin JDK 25, Gradle `9.4.1`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` Bytecode Scan:** `0/0/0/0/0` (`GL11=0`)
- **Patch:** `changes.patch.txt` (UTF-8 no-BOM, LF, relative paths, `0` local paths)
- **Summary of changes:**
  1. `build.gradle`: bumped ModDevGradle `2.0.148` -> `2.0.150`.
  2. `gradle.properties`: bumped `mod_version` `2603.1.1` -> `2604.1.1`, `neoforge_version` `26.3.0.76` -> `26.4.0.32-beta`, `org.gradle.jvmargs=-Xmx1536m`.
  3. `BATClientEventHandler.java`: `bucket.content` -> `bucket.getContent()`, `SpawnEggItem.getType(stack)` -> `TypedEntityData.getType(stack)`.
  4. `CreativeModeInventoryScreenMixin.java`: updated `@ModifyExpressionValue` target method from removed `getTooltipFromContainerItem` to MC `26.4` `SlotWidget.TooltipProvider` lambda `lambda$new$4` (`(Slot, ItemStack) -> Tooltip`), where `CreativeModeTabs.tabs()` is invoked.
