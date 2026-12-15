# refined-storage — MC 26.4 Port Assessment

- **Modrinth slug:** `refined-storage`
- **License:** `MIT`
- **Upstream repo:** `https://github.com/refinedmods/refinedstorage2`
- **Branch:** `develop` (CreeperHost maven latest: `refinedstorage-neoforge:3.2.1`, NeoForge `[26.1.2.22,)`)
- **Outcome:** `BLOCKED_TOO_LARGE_REQUIRES_REFINEDARCHITECT`
- **Size:** 1,639 Java files across 13 subprojects
- **No jar emitted.**

## Blockers
- Multi-loader build driven by external `com.refinedmods.refinedarchitect:1.7.1` plugin/version catalog targeting MC `26.1.2` (not `26.4`).
- No `26.4` jar on Modrinth or CreeperHost maven (`3.2.1` is still `[26.1.2.22,)`).

## Recommendation
Defer until `refinedarchitect` and `refinedstorage2` publish a `26.4` release.
