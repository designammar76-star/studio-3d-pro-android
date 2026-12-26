# Visual Reference Scene — Lighting, Color and PBR

**Purpose:** Provide a fixed, repeatable comparison scene for E1 renderer prototypes and later Native Android visual regression.  
**Status:** Scene specification and synthetic assets are defined; no renderer screenshot or physical-device baseline has been captured yet.  
**Authority:** This specification does not change the approved native architecture or select a rendering engine. V5 lighting and grading values are historical reference inputs only.

## 1. Reference assets

Generate the fixtures using the commands in `tools/fixtures/README.md`. The primary model is `reference_sphere.glb`, a five-material PBR calibration strip with shared geometry and independent material assignments:

| Position (left → right) | Material | Metallic | Roughness | Purpose |
|---|---|---:|---:|---|
| 1 | Dielectric White | 0.00 | 0.78 | Diffuse response and non-metal energy behavior |
| 2 | Polished Gold | 1.00 | 0.09 | Sharp specular/reflection response |
| 3 | Textured Blue Alloy | 0.72 | 0.28 | Base-color texture plus metallic PBR response |
| 4 | Brushed Steel | 1.00 | 0.42 | Mid-roughness metal reflections |
| 5 | Dark Rough Metal | 0.82 | 0.72 | Broad, low-intensity rough reflections |

The spheres share one UV-mapped geometry/accessor set so material changes can be compared without changing topology. The third sphere uses the generated checker texture; all five materials remain standard glTF 2.0 metallic-roughness materials.

Supporting assets:
- `studio_environment.hdr`: deterministic 256×128 Radiance RGBE studio HDRI with neutral cyclorama energy and distinct neutral, cool and warm softbox panels. It is synthetic and reproducible, not a photographic capture.
- `studio_checker.png`: deterministic sRGB texture for UV and base-color sampling checks.
- `reference_project.s3d`: ZIP container with manifest, scene description, GLB, texture and HDR bytes plus per-asset SHA-256 values.
- FBX and OBJ/STL fixtures are format-test inputs, not part of the PBR comparison strip.

## 2. Fixed camera and baseline state

The generated scene description uses:
- Camera position: `[7.2, 3.8, 13.0]`
- Look-at target: `[0, 0, 0]`
- Vertical field of view: `42°`
- Environment intensity: `1.0`
- Environment rotation: `0°`
- Color grade: `natural`, exposure/brightness/contrast/saturation all `1.0`, hue/sepia/temperature/tint all `0.0`
- Reference light preset: `studio`

This is a comparison setup, not a final user-facing scene or a commitment to retain the V5 camera/rendering implementation.

## 3. V5 lighting reference values

The inspected V5 engineering branch at `d9ee6e394a7a5cc496f3e12e626deb2a167dc12c` defines four light setups. These values are preserved as test targets to be evaluated and translated into the native renderer:

| Preset | Key color / intensity / position | Hemisphere sky / ground / intensity | Rim color / intensity | Exposure | Background |
|---|---|---|---|---:|---|
| Studio | `#ffffff` / 1.35 / `[8,12,6]` | `#f8fafc` / `#1e293b` / 0.80 | `#93c5fd` / 0.50 | 1.00 | `#0b0f17` |
| Sunset | `#ffb482` / 1.65 / `[14,5,8]` | `#fda4af` / `#1e1b2e` / 0.65 | `#a78bfa` / 0.55 | 1.08 | `#17111e` |
| Showroom | `#f8fafc` / 1.55 / `[4,15,4]` | `#ffffff` / `#334155` / 0.95 | `#e2e8f0` / 0.60 | 1.12 | `#141923` |
| Dramatic | `#fff7ed` / 1.90 / `[-10,9,4]` | `#64748b` / `#090d14` / 0.35 | `#f43f5e` / 0.85 | 0.92 | `#06080d` |

The color values above originate from V5's reference preset source. They are not yet verified as perceptually equivalent in any Native renderer. The native implementation must translate colors, light units, attenuation, environment contribution and tone mapping using the chosen engine's actual semantics.

## 4. V5 color-grade reference

The historical V5 reference branch defines these grade presets:

| Preset | Exposure | Contrast | Saturation | Brightness | Hue | Sepia | Temperature | Tint |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Natural | 1.00 | 1.00 | 1.00 | 1.00 | 0° | 0.00 | 0.00 | 0.00 |
| Cinema | 1.05 | 1.18 | 0.90 | 0.96 | -6° | 0.14 | 0.18 | 0.04 |
| Vivid | 1.10 | 1.14 | 1.42 | 1.04 | 0° | 0.00 | 0.02 | 0.00 |
| Mono | 1.02 | 1.25 | 0.00 | 1.00 | 0° | 0.04 | 0.00 | 0.00 |

V5 uses Bradford chromatic adaptation for temperature/tint, with the neutral setting returning an identity matrix. This is a behavioral reference to test, not an instruction to copy the shader or retain the Three.js implementation.

## 5. Required Native visual checks

The E1 proof of concept must capture the same asset/camera under all four light presets and the natural color-grade baseline, then vary one control at a time:

1. **PBR response:** metals must reflect the environment rather than behave like diffuse plastics; roughness must broaden reflections continuously; the dielectric sphere must not acquire metallic reflectance.
2. **HDR/IBL:** changing environment intensity must affect material illumination/reflections independently of the scene background color; environment rotation must rotate reflections consistently.
3. **Lighting:** key, hemisphere and rim contributions must be independently controllable and visually distinguishable; changing a light must not silently alter material parameters.
4. **Color management:** document scene-linear values, grading, tone mapping and final display-color conversion. Avoid double sRGB conversion or double tone mapping.
5. **White balance:** neutral values must leave the image unchanged; warm/cool and green/magenta changes must move color in the intended direction without introducing NaN/Inf or uncontrolled clipping.
6. **Imported materials:** applying a sparse override must preserve unspecified base-color/normal/metallic-roughness/occlusion/emissive maps, and reset must restore the source values.
7. **Visual regression:** capture PNGs with fixed model, camera, output resolution, render scale, exposure, device, OS, GPU/driver and app build. Review perceptual differences; choose quantitative tolerances only after collecting a stable baseline on the target device.
8. **Performance:** report frame-time distribution (including p95), startup/first frame, memory, GPU/native resource counts, asset-load time and sustained thermal behavior. Average FPS alone is insufficient.

## 6. Baseline evidence policy

- A fixture-generation CI pass verifies file generation, structure and hashes only.
- A unit test of a color matrix does not verify a rendered pixel.
- A successful build does not verify lighting, HDR, tone mapping, color fidelity or GPU compatibility.
- Mark visual acceptance as `Verified` only after image captures and test notes are attached for the exact Native build and physical Android device.
- Keep the E1 engine comparison open until each viable candidate has been tested against this same scene and the approved weighted criteria.
