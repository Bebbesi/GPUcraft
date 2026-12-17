# powah — MC 26.4 Port

- **Modrinth slug:** `powah`
- **License:** `LGPLv3` (verified in `META-INF/neoforge.mods.toml`)
- **Upstream repo:** `https://github.com/Technici4n/Powah`
- **Branch / Commit:** `port-26.4` @ `c7f2765`
- **Outcome:** `PASS` (`:compileJava` + `:jar` + `:assemble` succeeded; 0 compile errors)
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\Powah-26.4.0-alpha.jar` (2,706,956 bytes)
- **Bytecode scan:** `0` `org/lwjgl/opengl/`, `0` `org/lwjgl/glfw/`, `0` `GlStateManager`
- **Build environment:** Temurin JDK 25, Gradle `9.9.4` (wrapper), NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, `POWAH_VERSION=v26.4.0-alpha`
- **Note:** Only `spotlessJavaCheck` failed due to one unused import (`owmii.powah.Powah`) in `CurioTagsProvider.java`. Runtime deps: `cloth_config`, `guideme`.
- **Patch:** `changes.patch.txt` (5,241 bytes, UTF-8 no BOM, `NUL=False`, relative paths)
- **Summary of changes:**
  1. `gradle.properties`: bumped `neoforge_version` `26.4.0.21-beta` -> `26.4.0.32-beta`.
  2. `settings.gradle`: bumped `net.neoforged.moddev` & `net.neoforged.moddev.repositories` `2.0.148` -> `2.0.150`.
  3. `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `8.14.3` -> `9.9.4`.
  4. `FluidCoolant.java` / `MagmatorFuel.java`: `bucketItem.content` -> `bucketItem.getContent()`.
  5. `CurioTagsProvider.java` / `PowahModelProvider.java` / `TagsProvider.java`: dropped removed `modId` constructor argument on `ItemTagsProvider`, `BlockTagsProvider`, and `ModelProvider`.
