# Feature Inventory — V5 Reference, Native Target

**Purpose:** Preserve functional knowledge while reimplementing in native Android.  
**Primary reference evidence:** V5 branch `feat/studio3d-engine-foundation`, commit `d9ee6e394a7a5cc496f3e12e626deb2a167dc12c`.  
**V5 main baseline:** `2df5de8dbb0e6d2b0110686dd1897791cd318f9a`. The reference branch is 26 commits ahead of main and 0 behind; its newer work is branch-only evidence and must not be described as merged into V5 main.  
**Native target rule:** The approved project charter and ADRs in this repository remain authoritative. V5 is read-only behavioral evidence. No V5 source, dependency, workflow, build configuration or generated artifact is to be copied into the native application.

This inventory separates **observed reference behavior** from **native requirements**. It is not a claim that the native repository already implements these capabilities. Unverified or conflicting behavior is recorded below rather than silently removed.

## 1. Scene and editor

| Capability | Reference evidence / notes | Native requirement |
|---|---|---|
| Scene entities and transforms | Domain scene types include position, rotation, scale, visibility, template and material identifiers | Stable domain IDs, validated transforms, renderer-independent model |
| Primitive templates | Cube, sphere, cylinder, cone | Native geometry factory or engine-supported primitives |
| Urban templates | Straight road, X/T/Y intersections, 45-degree curve, lamp, traffic light, sidewalk, traffic barrier/cone, tree, building | Modular asset library with alignment and scale tests |
| Selection and picking | V5 uses Three.js picking/Raycaster and GPU/part selection concepts | Accurate touch picking, part selection, multi-select behavior to verify |
| Transform tools | Move, rotate, scale; gizmo and slider controls | Touch handles, numeric entry, snapping, undoable operations |
| Visibility | Hide/show entity | Persisted visibility and selection behavior |
| Grid and quick actions | Grid snap 0.5, rotate 45/90 degrees, ground projection | Configurable units/grid and deterministic commands |
| Clipboard | Copy, paste, duplicate; keyboard shortcuts documented | Native clipboard/command semantics; touch alternatives |
| Undo/redo | Command history stack with bounded history | Reversible commands, grouping, memory policy and tests |
| Camera/navigation | Camera controls and exploration mode are referenced | Orbit, pan, zoom, frame selection, reset, input arbitration |
| Measurement | Listed in V5 baseline | Verify exact measurement tools, units and precision in source |

## 2. Import and export

| Capability | V5 reference notes | Native requirement / validation |
|---|---|---|
| GLB/glTF import | GLTFLoader adapter | Materials, textures, animation/skins/extensions and large-file limits |
| OBJ import | OBJLoader adapter | Geometry, normals, material/MTL behavior and missing sidecars |
| STL import | STLLoader adapter; normals computed | Binary/ASCII, normals, scale and material limitations |
| FBX import | FBXLoader adapter | Test ASCII and binary samples separately; document unsupported features |
| HDR/RGBE import | RGBELoader and equirectangular mapping | Decode, precision, orientation, IBL integration and memory |
| Custom texture import | Texture loading and UV tile/fit controls referenced | Formats, color space, mipmaps, UV mapping, limits |
| GLB export | Listed in V5 parity matrix | Round-trip geometry, materials, textures, transforms |
| OBJ export | Listed in V5 parity matrix | Geometry/material sidecar behavior |
| STL export | Listed in V5 parity matrix | Units, normals, binary/ASCII choice |
| FBX 7.4 ASCII export | Custom V5 adapter; static-mesh limitations documented | Do not assume full FBX fidelity; test in Blender and target consumers |
| PNG capture/export | Listed in V5 parity matrix | Native capture, resolution, alpha, color pipeline and storage permissions |

## 3. Materials, lighting and visual systems

### Lighting and environment
- Four named lighting presets are present in the V5 reference code: **studio, sunset, showroom and dramatic**.
- The scene-light rig exposes key, hemisphere and rim-light properties; the engine also exposes environment intensity and rotation.
- HDR/RGBE environment input is converted for image-based lighting using PMREM in the V5 Three.js renderer. Environment intensity/rotation are distinct from the scene background.
- The V5 renderer baseline documents WebGL2, sRGB output and ACES Filmic tone mapping. These are reference behaviors, not decisions to transplant Three.js into the native target.

### Color pipeline
- The later V5 reference branch contains a renderer-owned post-processing sequence: `RenderPass → ColorGradePass → OutputPass`.
- Typed color-grade state contains exposure, contrast, saturation, brightness, hue rotation, sepia, temperature and tint. Existing preset IDs are `natural`, `cinema`, `vivid` and `mono`.
- White balance is calculated with a Bradford chromatic-adaptation matrix using an approximate correlated color temperature and tint offset. Neutral settings return an identity matrix.
- The V5 engineering note describes a HalfFloat intermediate target when `EXT_color_buffer_float` is available, with an UnsignedByte fallback.
- Unit tests cover neutral identity, warm/cool direction, finite matrix values and clamping. They do **not** establish visual correctness or HDR precision on a physical Android GPU.
- The V5 main baseline commit documents the earlier viewport-wide CSS-filter implementation. The later reference branch is 26 commits ahead and contains the renderer-pass implementation. Do not merge these two snapshots into one claim about V5 main.

### PBR materials
- Typed sparse overrides cover roughness, metalness, opacity, normal scale, AO intensity, emissive intensity and environment reflection intensity.
- Physical-only parameters include clearcoat, clearcoat roughness, transmission, IOR, sheen, sheen roughness, iridescence and iridescence IOR. The V5 UI exposes them only when the selected model contains physical materials.
- The reference applicator preserves imported base color and texture maps, captures baseline scalar values, restores them when overrides are cleared, and creates export snapshots with original values.
- Unit tests cover clamping, preservation of maps/color, restore behavior, export snapshots and physical-material support. These are code-level tests, not visual regression or device tests.

### Procedural material discrepancy — preservation risk
- The earlier V4.5 legacy inventory lists **13** named procedural materials: tire, carbon, brushed, grass, tileLight, tileDark, asphalt, waterPool, waterFlow, marbleWhite, marbleBlack, woodOak and woodWalnut.
- The inspected V5 reference branch exposes **9** entries in its current preset catalogue: asphalt, tileLight, grass, carbon, brushed, marbleWhite, woodOak, waterFlow and glass (plus the no-material choice).
- Five legacy presets are absent from that V5 catalogue: tire, tileDark, waterPool, marbleBlack and woodWalnut. Glass is an additional V5 preset.
- Treat this as a parity gap to investigate, not as permission to remove five legacy materials. The native inventory retains the legacy requirements until explicit acceptance testing or an approved product decision resolves them.

### Other visual systems
- Water/fountain animation, vehicle, weather and exploration systems are referenced in V5 documentation and code. Their exact supported behavior, visual quality and performance remain separate acceptance items; presence of a class or control is not sufficient proof.

## 4. Project and asset management

- V5 uses a project manifest/scene description with binary assets in a ZIP-style `.s3d` bundle.
- V5 scene types include model and custom-texture asset identifiers, and the later reference branch contains a binary asset store with snapshot and replacement behavior.
- Native implementation must define atomic save, recovery, asset ownership, integrity, migration and round-trip behavior independently. Do not copy the browser storage implementation.
- Full portability of all imported models, textures, HDR environments, material overrides and camera state remains an acceptance requirement, not an assumed completed capability.

## 5. Quality and operational requirements

- Renderer lifecycle: pause/resume, context/device loss where applicable, surface recreation and resource rehydration.
- Deterministic disposal of geometry, textures, materials, render targets and engine resources.
- V5 frame telemetry includes a fixed-size rolling frame-interval sampler (60 samples by default) and render/scene statistics such as draw calls, triangles, geometries, textures and objects. The interval sampler reports an average; it is not a p95 frame-time, GPU-time, thermal or battery profiler.
- Touch interaction and viewport resize/orientation behavior on Android.
- RTL/LTR layout and accessible controls.
- Deterministic synthetic regression fixtures for GLB PBR calibration (five materials), OBJ/MTL, ASCII/binary STL, ASCII/binary FBX 7.4, Radiance HDR, PNG and a sample `.s3d` bundle. See `tools/fixtures/README.md`.
- A fixed lighting/color/PBR comparison setup with camera, light-preset values and acceptance procedure is specified in `docs/VISUAL-REFERENCE-SCENE.md`. It is a future Native renderer test, not an existing rendering result.

## 6. Verification flags

The following remain explicit native acceptance or evidence tasks:
1. Exact parity of the 13 legacy procedural materials against the 9-entry V5 reference catalogue.
2. Completeness of each importer/exporter, especially FBX ASCII versus binary and FBX export fidelity.
3. Full material-extension and texture fidelity for imported assets.
4. Visual accuracy of the color pipeline, white balance and HDR range on Android hardware.
5. Whether HDR environment orientation/intensity and physical light controls persist across project save/reopen.
6. Water/fountain, vehicle, weather and exploration scope and behavior.
7. Complete portable project round-trip, including model, texture and environment bytes.
8. Device-specific lifecycle, memory, performance and thermal limits.

No unresolved item above should be represented as implemented or verified in the native parity matrix without reproducible acceptance evidence.
