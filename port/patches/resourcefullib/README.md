# ResourcefulLib (`7.0.0`) — MC 26.4 RenderPearl/Vulkan Port

- **Upstream:** `Team-Resourceful/ResourcefulLib` (`v7.0.0`, tag `d403b9d246fa2832be937d48d4a8af7c8dd27d23`, MIT)
- **Output Jar:** `ResourcefulLib-7.0.0.jar` (`GL_SCAN=0/0/0/0/0 GL11=0`)

## Root Cause & Source Changes
1. **`common/src/main/java/com/teamresourceful/resourcefullib/client/sysinfo/defaults/OperatingSystem.java`**:
   - Replaced `GL11.glGetString(GL11.GL_VENDOR)` in `accept(SystemInfoBuilder)` with MC `26.4` `RenderSystem.tryGetDevice()` -> `device.getDeviceInfo().vendorName()` (falling back to `"unknown"` when no `GpuDevice` is initialized).
2. **`neoforge/src/main/java/com/teamresourceful/resourcefullib/client/fluid/neoforge/ResourcefulFluidTintSource.java`**:
   - Updated `colorAsStack` signature to NeoForge `26.4.0.32-beta` `FluidTintSource`: `<T extends TypedInstance<Fluid> & DataComponentGetter> int colorAsStack(T stack)`.
3. **Build System (`build.gradle`, `settings.gradle`, `gradle.properties`)**:
   - Migrated from `fabric-loom:1.19.7` / `resourceful-gradle-toolkit:2.0.4` (which required Gradle `>=9.8.0`) to standalone ModDevGradle `2.0.150` on Gradle `9.4.1` / JDK 25, preserving `ServicePlugin` (`-Xplugin:ServicePlugin`), `yabn:1.0.3` + `bytecodecs:1.1.3` JarInJar bundling, and `META-INF/neoforge.mods.toml` metadata.
