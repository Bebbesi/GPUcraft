# mousetweaks-x-accessories-fix

- **Upstream**: https://github.com/Stalemated/mousetweaks-x-accessories-fix
- **Branch/Base**: `master` (MC `1.20.1`, Fabric, 3 Java files)
- **License**: `MIT` (verified locally)
- **Status**: `BLOCKED_ON_DEPS`

## Notes
The mod consists of 3 tiny mixin classes applying `@MouseTweaksDisableWheelTweak` to:
- `io.wispforest.accessories.client.gui.AccessoriesScreen`
- `io.wispforest.accessories.client.gui.AccessoriesExperimentalScreen`

It requires both **`accessories`** (not yet ported/available for MC 26.4) and **`mousetweaks`** API at compile time and runtime. Defer until `accessories` is ported to MC 26.4.
