# oritech — MC 26.4 Port Assessment

- **Modrinth slug:** `oritech`
- **License:** `CC0 1.0 Universal` (verified in `LICENSE.md`; `gradle.properties` retains NeoForge template string)
- **Upstream repo:** `https://github.com/Rearth/Oritech`
- **Branch:** `26.1` (`2.0.0-exp18`, MC `26.1.2`, NeoForge `26.1.2.109`)
- **Outcome:** `DEFERRED_LARGE_26_1_2_PORT`
- **Size:** 508 Java files
- **No jar emitted.**

## Notes
- Large `26.1.2`-based tech mod using `net.neoforged.moddev:2.0.141`, GeckoLib `5.5.1`, and `org.moddedmc.wiki.toolkit:0.4.1`.
- No `26.2`/`26.3`/`26.4` branch upstream; no `26.4` jar on Modrinth.
- Deferred after porting `enderio` (`endercore` + `enderio`) and `artifacts` cleanly in Wave 14.

## Recommendation
Dedicated port pass from `26.1` -> `26.4` once GeckoLib `26.4` maven coordinates and wiki toolkit compatibility are updated.
