# Feature Parity Matrix — Native Migration

**Status legend:** `Not audited`, `Specified`, `In implementation`, `Implemented`, `Verified`, `Blocked`, `Not supported`.  
Initial state for all native implementation rows is **Not audited**. No feature is claimed implemented in this repository.

| ID | Feature area | Required behavior / acceptance evidence | Native status |
|---|---|---|---|
| F-001 | Scene model | Create, rename, select, hide/show and delete scene entities; stable IDs survive save/load | Not audited |
| F-002 | Primitive geometry | Cube, sphere, cylinder and cone render and transform correctly | Not audited |
| F-003 | Urban templates | Roads/intersections/curve and urban props instantiate with correct dimensions and alignment | Not audited |
| F-004 | Picking | Touch selects intended object and, where supported, sub-part; no accidental selection through UI | Not audited |
| F-005 | Transform | Move/rotate/scale via handles and numeric controls; values persist and remain undoable | Not audited |
| F-006 | Snapping | Configurable grid snap, rotation increments and ground projection behave deterministically | Not audited |
| F-007 | Clipboard | Copy/paste/duplicate preserve supported entity data and produce unique IDs | Not audited |
| F-008 | Undo/redo | Every supported edit has correct inverse/redo; bounded history does not corrupt scene | Not audited |
| F-009 | Camera | Orbit, pan, pinch zoom, reset and frame-selection work without gesture conflicts | Not audited |
| F-010 | Measurement | Units, precision and measurement workflows match audited reference behavior | Not audited |
| F-011 | GLB/glTF import | Valid fixtures load geometry/materials/textures and defined supported extensions | Not audited |
| F-012 | OBJ import | Geometry/normals and documented material/sidecar behavior are correct | Not audited |
| F-013 | STL import | ASCII and binary fixtures load with expected normals, scale and units | Not audited |
| F-014 | FBX import | ASCII and binary fixtures are independently tested; limitations reported | Not audited |
| F-015 | HDR import | HDR fixture decodes and produces correct environment orientation/intensity | Not audited |
| F-016 | Texture import | Supported formats, UV tile/fit and color-space handling work | Not audited |
| F-017 | GLB export | Exported asset reopens in independent viewer with expected geometry/materials | Not audited |
| F-018 | OBJ export | Geometry and material sidecars are correctly packaged and reopen | Not audited |
| F-019 | STL export | Geometry, normals and documented units survive independent reopen | Not audited |
| F-020 | FBX export | Declared supported FBX subset opens in Blender; unsupported features are explicit | Not audited |
| F-021 | Image export | Captured image has correct dimensions, color, alpha and Android save/share behavior | Not audited |
| F-022 | PBR materials | Base color, metallic, roughness, opacity, normal, AO and emissive controls work | Not audited |
| F-023 | Advanced materials | Clearcoat/transmission/IOR/sheen/iridescence shown only when supported and verified | Not audited |
| F-024 | HDR/lighting | Environment, presets, physical lights and rotations/intensities persist | Not audited |
| F-025 | Color pipeline | Exposure/tone mapping/color-space order documented and reference scenes match | Not audited |
| F-026 | Water/fountain | Animation, parameters and performance meet defined visual tests | Not audited |
| F-027 | Vehicle/exploration | Scope, controls, collisions/physics (if applicable) and persistence verified | Not audited |
| F-028 | Weather/scene effects | Effects, controls and performance verified against explicit requirements | Not audited |
| F-029 | Project save/load | Scene and all referenced assets round-trip without loss | Not audited |
| F-030 | Project migration | Older schema upgrades safely; invalid/oversized archives are rejected safely | Not audited |
| F-031 | Asset lifecycle | Replace/delete/reload releases resources and preserves shared references | Not audited |
| F-032 | Lifecycle recovery | Background/foreground, surface recreation and renderer teardown/reinit are stable | Not audited |
| F-033 | RTL/LTR UI | Arabic and English layouts, navigation, text and viewport controls are correct | Not audited |
| F-034 | Accessibility | Semantics, touch targets, contrast and keyboard support meet project criteria | Not audited |

## Rules

1. Do not mark a row `Implemented` without code review and a reproducible test.
2. Mark `Verified` only after the acceptance evidence is recorded, including device and OS details for device-specific behavior.
3. Split a row when one format or sub-capability is only partially supported.
4. Link test names, fixtures and evidence from the relevant row when implementation begins.
5. Any intentionally deferred or unsupported capability needs an explicit product decision; it must not disappear silently.
