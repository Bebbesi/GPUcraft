# hybrid-api — MC 26.4 Port

- **Modrinth slug:** `hybrid-api` (`hapi`)
- **Upstream repo:** `https://github.com/hybridlabs/hybrid-api`
- **Branch / Commit:** `26.3` @ `54c7af4`
- **License:** `Hybrid Labs - All Rights Reserved` in repo `LICENSE` (Modrinth lists `MIT`; PR-ready patch for upstream repository only — do not redistribute modified jar/assets)
- **Outcome:** `PASS`
- **Built jar:** `C:\Users\SHC\Desktop\bebbe\_build\port-26-jars\hapi-neoforge-26.4-1.2.1.jar` (742,370 bytes)
- **Build environment:** Temurin JDK 25, Gradle `9.8.0` (wrapper), NeoForge `26.4.0.32-beta`, `hybrid-gradle` `1.0.4+loom1.19.4+mdg2.0.148`, NeoForm `26.4-1`, GeckoLib `26.4:5.6-alpha-1`
- **Result:** `BUILD SUCCESSFUL in 59s` (0 errors)
- **Bytecode GL/GLFW scan:** 164 classes scanned, **0 hits** (`org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, `blaze3d/opengl`).
- **Patch:** `changes.patch.txt` (20,314 bytes, UTF-8 without BOM, `NUL=False`, relative paths only — `git apply` ready for upstream fork)
- **Summary of changes:**
  1. `settings.gradle`: commented out `include 'fabric'` to avoid Fabric Loom's `NumberFormatException: "3-mojang"` LWJGL version parser crash on MC 26.4.
  2. `gradle.properties`: `minecraft_version=26.4`, `minecraft_version_range=[26.4,)`, `neo_form_version=26.4-1`, `geckolib_version=26.4:5.6-alpha-1`, `neoforge_version=26.4.0.32-beta`.
  3. 8 Kotlin renderer/control/vehicle files: `Mth.clamp(...)` -> `Math.clamp(...)`.
  4. `BaseJellyfishEntity.kt`: `!jellyfish.wasTouchingWater` -> `!jellyfish.isInWater`.
  5. `BaseMammalEntity.kt`, `BaseAquaticBirdEntity.kt`, `BaseFlyingAnimal.kt`: `LookControl(this)` -> `StandardLookControl(this)` (`LookControl` is now an interface in MC 26.4).
  6. `BaseFlyingAnimal.kt`, `BaseParrotEntity.kt`, `BaseBoatEntity.kt`, `BaseFlockingBirdEntity.kt`: updated `checkFallDamage` override signature (dropped removed `heightDifference`/`y` `Double` parameter).
  7. `ForgeRegistrationFactory.java`: `obj.getKey()` -> `obj.key()`.
- **Note:** Upstream PR should re-enable `include 'fabric'` in `settings.gradle` once Fabric Loom supports MC 26.4's `3-mojang` LWJGL version string.
