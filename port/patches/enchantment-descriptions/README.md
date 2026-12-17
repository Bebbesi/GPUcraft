# enchantment-descriptions — MC 26.4 Port

- **Modrinth slug:** `enchantment-descriptions`
- **License:** `LGPL-2.1-only` (verified in repo `LICENSE`)
- **Upstream repo:** `https://github.com/Darkhax-Minecraft/Enchantment-Descriptions`
- **Branch / Commit:** `26.3` @ `9548950`
- **Outcome:** `PASS`
- **Built jar:** `EnchantmentDescriptions-neoforge-MC26.4-26.4.0.0.jar` (`79,212` bytes; merged into `Darkhax-Suite-26.4.jar`, `446,596` bytes)
- **Build environment:** Temurin JDK 25, Gradle `9.9.4`, `net.darkhax.mmc` `26.4.0.1`, `prickle-neoforge-26.4:26.4.0.1`
- **Result:** `BUILD SUCCESSFUL in 13s` (0 errors, 0 warnings)
- **Bytecode GL/GLFW/RenderSystem scan:** `GL_SCAN=0/0/0/0/0 GL11=0` (`scan_gl.py`)
- **Patch:** `changes.patch.txt` (UTF-8, relative paths — `build.gradle.kts`, `build-config.json`, generated `neoforge.mods.toml`, and removal of unused 0-caller `AccessorAbstractContainerScreen` whose `@Accessor("hoveredSlot")` field was removed in MC `26.4`)
- **Notes:** Runtime dependency `prickle` `26.4.0.1` is already available on Modrinth for NeoForge 26.4.
