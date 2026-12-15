# moonlight — MC 26.4 Port Assessment

- **Modrinth slug:** `moonlight`
- **License:** `Supplementaries Team License v.1.6`
- **Upstream repo:** `https://github.com/MehVahdJukaar/Moonlight`
- **Branch:** `26.1` (`26.1.2-4.4.3`, MC `26.1.2`, NeoForge `26.1.2.94`)
- **Outcome:** `BLOCKED_UNPORTED_HARD_DEP`
- **Size:** 652 Java files
- **No jar emitted.**

## Blockers
- Requires standalone library `codecui:26.1.2-1.4.7` ("published to mavenLocal from ../codecui") — unported external hard dependency.
- No `26.2`/`26.3`/`26.4` branch upstream yet; no `26.4` jar on Modrinth.

## Recommendation
Defer until upstream releases `codecui` + `moonlight` for MC `26.4`.
