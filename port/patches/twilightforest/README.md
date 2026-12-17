# The Twilight Forest (`twilightforest`) — MC 26.4 Port

- **Upstream Repo:** `https://github.com/TeamTwilight/twilightforest` (`latest` branch @ `becc346`, mod version `4.12`)
- **License:** `LGPL-2.1` (`GNU LESSER GENERAL PUBLIC LICENSE Version 2.1`)
- **Target Platform:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JDK `25`
- **Build Artifact:** `twilightforest-26.4.0-4.12-universal.jar` (`26,415,256` B, includes shaded `beanification-fml-connector:1.0.3` and nested `META-INF/jarjar/twilightforest.asm-4.12.jar`)
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` Bytecode Scan:** `0/0/0/0/0` (`GL11=0`, including nested `META-INF/jarjar/twilightforest.asm-4.12.jar`)
- **Status:** Compiled (`0` javac errors/warnings under `-Werror`), `shadowJar` & GL/Vulkan scan passed; pending R3 live MC 26.4 server boot verification.

## Changes Applied
- Checked out upstream `TeamTwilight/twilightforest` `latest` (`26.4`, `becc346`) which already targets MC `26.4` / RenderPearl (`TFRenderPipelines`, `AuroraRenderer`, `TFSkyRenderer`, `CloudEvents`, `OverlayHandler`), JEI `32.4.0.8`, Curios `18.0.0-beta.2+26.4`, and Jade (`9042207`).
- Updated `gradle.properties` `neoforge_version` from `26.4.0.31-beta` to pinned `26.4.0.32-beta` (`changes.patch.txt`).
- Verified `:asm:compileJava`, `:compileJava` (`-Xlint:all,-classfile,-processing,-deprecation,-this-escape -Werror`), `:jarJar`, and `:shadowJar` succeed cleanly on Temurin JDK 25.
