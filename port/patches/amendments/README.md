# amendments — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/MehVahdJukaar/Amendments` (`26.1.2`)
- **Size:** `270` Java files, `10` `RenderPipelines`/GL/GLFW/GSM references
- **Status:** **Blocked on `moonlight`** (`26.1.2` → `26.4`)
- **Blocker:** Hard runtime/compile dependency on `net.mehvahdjukaar:moonlight` (`26.4` port blocked behind `16` broken AT targets in `moonlight/neoforge/build/accesstransformer.cfg` and `62` `RenderPipelines`/GL/GLFW/GSM references across `571` Java files).
- **Next step:** Port `moonlight` to MC `26.4` (after `codecui:26.4-1.4.12`, which is already built and published to `mavenLocal()`), then re-attempt `amendments` (`26.1.2`).
