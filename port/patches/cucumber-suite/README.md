# Cucumber-Suite (W31 Source-Level Early-Config Guard Port)

- **Artifact**: `Cucumber-Suite-26.4.jar` (merged suite containing `cucumber:9.0.8`, `extendedcrafting:8.0.3`, `ironjetpacks:9.0.4`)
- **License**: `MIT` (see `META-INF/neoforge.mods.toml`)
- **Build workspace**: `_build/port-src-lan/w31_sources/cucumber-suite/` (built via MDG `2.0.150` / NeoForge `26.4.0.32-beta`, `compileOnly` compat dependencies)

## Root Cause (`b10_tier1_7`, `b10_tier1_8`, `b10_tier1_10`)

`IronJetpacks` registers `ModConfigs.COMMON` with `ModConfig.Type.SYNCED` (world/server config, loaded after datapack reload / `RecipeManager.<init>` / `ReloadableServerResources`), whereas `Cucumber` uses `Type.LOCAL` and `ExtendedCrafting` uses `Type.STARTUP`.

During tag/reload setup (`ReloadableServerResources.updateComponentsAndStaticRegistryTags` triggered by `Supplementaries` / `Amendments` `ItemStack` instantiation, `RecipeManager.<init>` dynamic recipe generation, and `SimpleJsonResourceReloadListener` for `ironjetpacks:curios/entities/entities.json`), calling `ModConfigSpec.ConfigValue#get()` on unloaded `SYNCED` or `CLIENT` specs threw:

`java.lang.IllegalStateException: Cannot get config value before config is loaded.`

## Fix Applied

Added a spec-loaded guard helper `ModConfigs.getOrDefault(ModConfigSpec spec, ModConfigSpec.ConfigValue<T> value)` returning `spec.isLoaded() ? value.get() : value.getDefault()` so early item initialization, dynamic recipe generation, and feature-flag condition evaluation succeed using config defaults before configs load, while reading live synced/client config values once loaded:

- `com/blakebr0/ironjetpacks/config/ModConfigs.java`: added `getOrDefault(...)` and updated `isCuriosEnabled()`.
- `com/blakebr0/ironjetpacks/config/ModFeatureFlags.java`: guarded all 9 feature flag suppliers via `ModConfigs.getOrDefault(...)`.
- `com/blakebr0/ironjetpacks/item/JetpackItem.java`: guarded `ENABLE_ADVANCED_INFO_TOOLTIPS` and `ENCHANTABLE_JETPACKS` in tooltip/component initialization (`initialize`).
- `com/blakebr0/ironjetpacks/crafting/DynamicRecipeManager.java`: guarded all 5 `ENABLE_*_RECIPES` checks during recipe generation.
- `com/blakebr0/ironjetpacks/compat/curios/curio/JetpackCurio.java`: guarded `CURIOS_RENDER_JETPACK` check.
- `com/blakebr0/cucumber/config/ModConfigs.java` & `ModFeatureFlags.java`: added `getOrDefault(...)` and guarded `DATA_COMPONENT_TOOLTIPS` and `TAG_TOOLTIPS`.

## Verification

- Exact entry parity vs W30 `Cucumber-Suite-26.4.jar`: `928/928` entries (`missing=0`, `extra=0`, zero compat stub classes packaged).
- `javap` bytecode verification confirms `ModConfigs.getOrDefault` calls compiled into `JetpackItem`, `DynamicRecipeManager`, and `ModFeatureFlags` with zero unguarded `ConfigValue.get()` calls.
- `scan_gl.py`: `Cucumber-Suite-26.4.jar: GL_SCAN=0/0/0/0/0 GL11=0`.
