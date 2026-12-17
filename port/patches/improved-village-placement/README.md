# improved-village-placement

- **Upstream**: https://github.com/Apollounknowndev/improved-village-placement
- **Branch/Base**: `main` @ `5d95825` (v1.1.0)
- **License**: `MIT`
- **Status**: `PASS` (pure data-pack mod, 0 Java classes, 0 GL/GLFW calls)

## Artifact
- Built jar: `_build/port-26-jars/improved-village-placement-1.1.0+26.4-neoforge.jar` (33,034 bytes, 14 files, 0 classes, 0 GL/GLFW hits)
- Diff patch: [changes.patch.txt](changes.patch.txt) (UTF-8 no BOM, `NUL=False`, relative paths)

## Notes
- Upstream repo is a pure data-pack mod built with Cloche targeting MC 1.20.1 Fabric (`pack_format: 15`, `supported_formats: [15, 99]`).
- Added `src/main/resources/META-INF/neoforge.mods.toml` using `modLoader="lowcodefml"`, `loaderVersion="[13,)"`, `minecraft [26.4,26.5)`, `neoforge [26.4.0,)`, and required dependency `lithostitched`.
- **Runtime caveat**: Requires `lithostitched` to be installed and compatible with MC 26.4 (`lithostitched:add_structure_set_entries` worldgen modifiers). Not yet runtime-tested in a booted server.
