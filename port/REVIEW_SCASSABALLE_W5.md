# REVIEW_SCASSABALLE_W5 — Wave 5 QA, Upstream-PR Readiness, Vulkan & Java 25 Audit

**Scope:** All **26** `port/patches/*/changes.patch.txt` files, all **28** jars in `_build/port-26-jars/` (incl. nested `META-INF/jars/*.jar`), and `port/INTEGRATION_TEST_W5.md`.
**Tools:** Python UTF-8/BOM/NUL/EOL/absolute-header & unified-diff structure audit; Python `zipfile` JVM bytecode scan for `org/lwjgl/opengl/`, `org/lwjgl/opengles/`, `org/lwjgl/glfw/`, `GlStateManager`, and `blaze3d/opengl`.

---

## 1. Executive Summary

- **Upstream-PR Patch Hygiene (`26` patches):** **23 PASS / 3 CRITICAL FAIL** (plus 2 minor mixed-EOL warnings).
  - **CRITICAL FAIL — Flattened 1-line diffs (`w5-skills-au`, unusable by `git apply`):**
    1. `port/patches/skills/changes.patch.txt` (`46,763 B`, **`lines=1`**, `LF=1`)
    2. `port/patches/hybrid-api/changes.patch.txt` (`20,314 B`, **`lines=1`**, `LF=1`)
    3. `port/patches/almostunified/changes.patch.txt` (`10,860 B`, **`lines=1`**, `LF=1`)
    *(Classic PowerShell string-join bug; must be regenerated cleanly via `git diff > changes.patch.txt` or `git diff --output=...` with real newlines before opening upstream PRs.)*
  - **Wave 4 pre-existing hygiene violations — VERIFIED FIXED:**
    - `port/patches/noisiumforked/changes.patch.txt`: `BOM=False`, `abs=0`, `lines=223` (**PASS**).
    - `port/patches/farmers-delight/changes.patch.txt`: `BOM=False`, `abs=0`, `lines=421` (**PASS**).
  - **Wave 5 valid PR-ready patches (`BOM=False`, `NUL=False`, `abs=0`, valid `@@` hunks):**
    - `ftb-library` (`38` files, `68` hunks, `861` lines) — **PASS**
    - `ftb-teams` (`14` files, `25` hunks, `494` lines) — **PASS**
    - `rhino` (`5` files, `10` hunks, `126` lines) — **PASS**
    - `kubejs` (`10` files, `21` hunks, `317` lines) — **PASS** *(WIP, 385 javac errors remain)*
    - `atlas-lib` (`21` files, `42` hunks, `1,134` lines) — **PASS**
    - `bookshelf-lib` (`18` files, `38` hunks, `639` lines) — **PASS**
    - `rpl` (`16` files, `39` hunks, `724` lines) — **PASS** *(unified diff without `diff --git` prefix)*
    - `torchmaster` (`17` files, `36` hunks, `493` lines) — **WARN** *(mixed EOL: `445 CR / 493 LF`; normalize to LF before PR)*
    - `cerbons-api` (`20` files, `44` hunks, `573` lines) — **WARN** *(mixed EOL: `522 CR / 573 LF`; normalize to LF before PR)*
- **Vulkan / OpenGL / GLFW Bytecode Scan (`28/28` jars in `_build/port-26-jars/`):** **28/28 CLEAN (0 direct GL/OpenGLES/GLFW/`GlStateManager`/`blaze3d/opengl` hits)**.
  - Only **3** Blaze3D `RenderSystem`-only abstraction refs (not direct GL):
    - `appliedenergistics2-26.4.0-homebaked.jar`: `1` (`RenderSystem`)
    - `Mekanism-26.4-10.8.0.homebaked.jar`: `1` (`RenderSystem`)
    - `puffish_skills-0.19.2-26.4-neoforge.jar`: `1` (`RenderSystem`)
  - All other **25/28** jars: **0 hits**.
- **Runtime Verification (`port/INTEGRATION_TEST_W5.md`):** **PASS (88/90 jars booted, `Done (21.780s)!`, `rc=0`)**.
  - Java 25 LTS flags verified live in JVM report (Temurin `25.0.5.1+2-LTS`):
    `-Xms1G -Xmx6G -XX:+UseCompactObjectHeaders -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+UseStringDeduplication -XX:+DisableExplicitGC`
  - All **3** previously quarantined Wave 3 jars (`Atlas-Lib`, `rpl`, `Bookshelf`) passed modloading, mixin transform, and command registration.
  - `torchmaster torchdump` dimension ID fix verified live (`minecraft:overworld`, `minecraft:the_end`, `minecraft:the_nether`, `ae2:spatial_storage`).
  - Zero silenced command/mixin crashes; clean quarantines documented below.

---

## 2. Actionable Defects & Remaining Caveats

### FAIL — Must Fix Before Upstream PR Submission
1. **Regenerate 3 flattened patches (`@w5-skills-au`):** `port/patches/{skills,hybrid-api,almostunified}/changes.patch.txt` are 1-line flattened diffs (`lines=1`). Re-export directly with `git diff --output=...` from `_build/port-src/<slug>` and confirm `lines > 1`, `BOM=False`, `abs=0`, `git apply --check` clean.

### FAIL — Quarantined Wave 4 Runtime Crashes (Discovered in `INTEGRATION_TEST_W5.md`)
1. **`puffish_attributes-0.8.3-26.4-neoforge.jar`**: `InjectionError` in `AnvilMenuMixin.modifyExpressionValueAtClamp(J)J (0/1 succeeded, No refMap loaded)`.
2. **`justenoughbreeding-neoforge-26.4-3.4.1.jar`**: `minecraft:recipe` parsing failure on bundled 1.21 JSONs (`ecologics`, `friendsandfoes`).

### WARN — Non-Blocking Runtime / Style Caveats
1. **`armoroftheages-neoforge-26.4-1.8.0.jar`**: 1 `ERROR` on `neoforge:loot_modifiers/global_loot_modifiers.json` (`No key type`).
2. **`torchmaster` & `cerbons-api` patches**: mixed CRLF/LF endings (`445/493` and `522/573`). Run LF normalization before submitting upstream PRs.
3. **Newly built Wave 5 jars not yet in the 90-jar server smoke baseline:** `ftb-library`, `ftb-teams`, `puffish_skills`, `almostunified`, `hapi`, `rhino`. Include in the Wave 6 integration test once `puffish_attributes` is fixed.

---

## 3. Cleanliness Verdict

- No `1.21.1` files modified, no jars or cloned repos committed, no `git push`.
- `port/REVIEW_SCASSABALLE_W5.md` written UTF-8 (no BOM, `NUL=False`).
