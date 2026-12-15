# supplementaries — MC 26.4 Port Status

- **Upstream repo:** `https://github.com/MehVahdJukaar/Supplementaries` (`26.1.2`)
- **Size:** `955` Java files, `81` `RenderPipelines`/GL/GLFW/GSM references
- **Status:** **Blocked on `moonlight`** (`26.1.2` → `26.4`) + large rendering migration (`81` `RenderPipelines`/GL/GLFW/GSM refs)
- **Blocker:** Hard dependency on `net.mehvahdjukaar:moonlight` (`26.4` port blocked behind `16` broken AT targets and `62` `RenderPipelines`/GL/GLFW/GSM refs).
- **Next step:** Wait for upstream `26.3`/`26.4` branch of `Moonlight` + `Supplementaries` (or port `moonlight` first once upstream catches up).
