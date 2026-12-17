# Leaves Be Gone (`leaves-be-gone`) — MC 26.4 / NeoForge `26.4.0.32-beta` Port

- **Source:** `https://github.com/Fuzss/leavesbegone` (branch `26.3.x`, shallow clone)
- **License:** `MPL-2.0`
- **Side:** Server-only (`client=unsupported`, `server=required`)
- **Built Jar:** `leavesbegone-v26.4.0-mc26.4.x+neoforge.jar` (42,483 bytes)
- **Dependency:** `puzzleslib` `26.4.1` (from Fuzs Maven)
- **GL/GLFW Bytecode Scan:** `0` hits

## Changes (`changes.patch.txt`)
- `gradle/wrapper/gradle-wrapper.properties`: bumped Gradle `9.7.1` -> `9.9.3`.
- `gradle.properties`: bumped `project.libs=26.3-SNAPSHOT` -> `26.4-SNAPSHOT`, `project.plugins=1.1-SNAPSHOT` -> `1.2-SNAPSHOT`, `mod.version=26.3.0` -> `26.4.0`.
- `metadata.json`: bumped `minecraft` `26.3` -> `26.4`, `version` `26.3.0` -> `26.4.0`.
- `Common/src/main/java/fuzs/leavesbegone/common/mixin/ServerLevelMixin.java`: updated `super(...)` constructor signature to match MC 26.4 `Level(WritableLevelData, ResourceKey<Level>, RegistryAccess, Holder<DimensionType>, boolean, int)`.

## Build Command
```powershell
$env:JAVA_HOME = "C:\Users\SHC\Desktop\bebbe\_build\jdk25"
.\gradlew.bat :NeoForge:jar --no-daemon --console=plain
```
Result: `BUILD SUCCESSFUL` (JDK 25).
