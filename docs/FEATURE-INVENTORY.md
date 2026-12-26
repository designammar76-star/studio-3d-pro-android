# Feature Inventory — V5 Reference, Native Target

**Purpose:** Preserve functional knowledge while reimplementing in native Android.  
**Reference evidence inspected:** V5 branch `feat/studio3d-engine-foundation`, commit `d9ee6e394a7a5cc496f3e12e626deb2a167dc12c`; V5 main baseline commit `2df5de8dbb0e6d2b0110686dd1897791cd318f9a`.  
**Important:** This is an evidence-based initial inventory, not proof that every feature is complete, production-ready, or equally available in all V5 versions. Verify source behavior and representative assets during E0.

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

- Procedural material presets are documented (the V5 parity inventory reports 13; the current scene type excerpt contains a smaller named subset, so reconcile exact preset inventory during E0).
- PBR scalar controls include roughness, metalness, opacity, normal strength, AO, emissive and environment reflection overrides.
- Advanced physical material controls include clearcoat, transmission, IOR, sheen and iridescence where the imported material supports them.
- Imported material maps and base values should be preserved when applying sparse overrides.
- HDR environment lighting, environment intensity/rotation and multiple lighting presets are documented.
- A renderer-owned color pipeline was introduced in V5 documentation; do not copy its shader implementation. Re-specify color-management requirements for the selected native engine.
- Water and fountain systems with animated shader behavior are listed in the parity matrix; verify current implementation, controls and visual acceptance criteria.
- Vehicle, weather and exploration systems are referenced in V5 baseline; exact scope and completeness require source audit.

## 4. Project and asset management

- Local project autosave and project listing were implemented in V5 using browser storage; this implementation must not be reused.
- The `.s3d` concept uses a manifest, scene JSON, and binary assets in a ZIP container.
- V5 scene schema records entities, lighting, exposure, color grade, camera and asset references across schema evolution.
- Binary asset validation includes file count/size limits, path checks, type validation and size consistency.
- Asset replacement/restoration and stable binary snapshots received fixes and regression tests in the latest inspected V5 branch.
- Native implementation must define atomic save, recovery, asset ownership, integrity, migration and round-trip behavior independently.

## 5. Quality and operational requirements

- Renderer lifecycle: pause/resume, context/device loss where applicable, surface recreation and resource rehydration.
- Deterministic disposal of geometry, textures, materials, render targets and engine resources.
- Performance telemetry: frame time, frame pacing, draw calls, triangles, memory, texture sizes, import latency and startup.
- Touch interaction and viewport resize/orientation behavior on Android.
- RTL/LTR layout and accessible controls.
- Regression fixtures for each supported format and representative complex scenes.

## 6. Verification flags

The following need explicit E0 confirmation before becoming hard guarantees: exact number of procedural presets; completeness of each exporter; FBX binary support; full material extension fidelity; vehicle/weather/physics scope; water/fountain behavior; project portability across app versions; and all legacy-only features. Record evidence and gaps in the parity matrix.
