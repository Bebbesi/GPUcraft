## CI covers every tracked file

- `scripts/ci_coverage.py`: every file in git must match a check (parse, links, decode, pinned hash, or a named CI
  step); a new kind of file fails CI until it has one. JSON5/JSONC, SNBT, HTML, Markdown links, PNG, XML, batch line
  endings and undefined Python names are now checked; JavaScript with `node --check`, shell with `bash -n`, PowerShell
  with its parser.
- Content validators run in CI on a registry snapshot (`ci/registry`, from `/oalgocraft dump`, 2 MB). The item Age
  table is recomputed from `ages.json`, and `ci_registry.py check` fails when the server-side mods change without a new
  dump. `check_dimensions.py` uses vanilla reports made from Mojang's server jar (`scripts/vanilla_reports.py`) and no
  longer checks the bridge recipes as dimension files.
- A new CI job downloads every locked jar (cached) for `check_deps.py` and `check_bridge_recipes.py`.
- Generated files must match their generators. Regenerated now: `ages.json` (192 compat variants), Almost Unified
  targets (13 tags move to lower-Age mods), `AGES.md` and the tooltip frames.
