# GlitchCore (`glitchcore`) — MC 26.4 Client Mixin Fix

- **Upstream Repo:** `https://github.com/Glitchfiend/GlitchCore` (`26.4` @ `460c288`, version `26.3.0.0.6`)
- **License:** `All Rights Reserved` (ARR — `README.md` only; no `changes.patch.txt` or code committed)
- **Target Platform:** Minecraft `26.4`, NeoForge `26.4.0.32-beta`, ModDevGradle `2.0.150`, JDK `25`
- **Build Artifact:** `GlitchCore-neoforge-26.4-26.3.0.0.6.jar` (`100,435` B)
- **GL/GLES/GLFW/`GlStateManager`/`blaze3d/opengl` Bytecode Scan:** `0/0/0/0/0` (`GL11=0`)

## Summary of Changes
1. `common/src/main/java/glitchcore/mixin/client/MixinMinecraft.java`:
   - Canonicalized the `@Redirect` / `@Inject` `@At("INVOKE")` target descriptors in `startUseItem()` by removing the non-standard space before `(` and using standard JVM `L...;method(...)` syntax:
     - `Lnet/minecraft/client/player/LocalPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;`
     - `Lnet/minecraft/client/player/LocalPlayer;itemUsed(Lnet/minecraft/world/InteractionHand;)V`
     - `Lnet/minecraft/world/item/ItemStack;isEmpty()Z`
   - Verified via `javap` against MC `26.4` (`minecraft-client-patched-26.4.0.32-beta.jar`) that all three invocations and sibling client mixins (`MixinHud`, `MixinGuiGraphicsExtractor`, `MixinKeyboardHandler`, `MixinRenderHelper`) match MC `26.4`.
2. `gradle.properties`, `common/build.gradle`, `neoforge/build.gradle`, `settings.gradle`:
   - Bumped ModDevGradle `2.0.147` -> `2.0.150`, `neoforge_version` `26.4.0.25-beta` -> `26.4.0.32-beta`, set `org.gradle.daemon=false` and `org.gradle.jvmargs=-Xmx1536m`, and scoped `settings.gradle` to `include("common", "neoforge")` to build `:NeoForge:jar`.
