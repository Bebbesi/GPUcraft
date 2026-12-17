# Cut Through (`cut-through`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **Source:** `https://github.com/Fuzss/cutthrough` (branch `26.3.x`, shallow clone)
- **License:** `MPL-2.0`
- **Side:** Client-only (`client=required`, `server=unsupported`)
- **Built Jar:** `cutthrough-v26.4.0-mc26.4.x+neoforge.jar` (25,909 bytes)
- **Dependency:** `puzzleslib` `26.4.1` (from Fuzs Maven `https://raw.githubusercontent.com/Fuzss/modresources/main/maven/`)
- **GL/GLFW Bytecode Scan:** `0` hits

## Changes (`changes.patch.txt`)
- `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.7.1` -> `9.9.3` (required by `fabric-loom:1.19.7` via Fuzs convention plugins `1.2-SNAPSHOT`).
- `gradle.properties`: bumped `project.libs=26.3-SNAPSHOT` -> `26.4-SNAPSHOT`, `project.plugins=1.1-SNAPSHOT` -> `1.2-SNAPSHOT`, `mod.version=26.3.0` -> `26.4.0`.
- `metadata.json`: bumped `minecraft` `26.3` -> `26.4`, `version` `26.3.0` -> `26.4.0`.
- Zero Java source changes required.

## Build Command
```powershell
$env:JAVA_HOME = "C:\Users\SHC\Desktop\bebbe\_build\jdk25"
.\gradlew.bat :NeoForge:build --no-daemon --console=plain
```
Result: `BUILD SUCCESSFUL` (JDK 25).
