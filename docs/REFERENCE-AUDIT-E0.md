# E0 — Reference Audit and Requirements Baseline

**Project:** Studio 3D Pro — Native Android  
**Audit date:** 2026-12-26  
**Target repository:** `designammar76-star/studio-3d-pro-android`  
**Work branch:** `work/e0-reference-audit`  
**Authority:** `PROJECT-CHARTER.md`, `ARCHITECTURE.md`, `ARCHITECTURE-DECISIONS.md` and `ENGINEERING-POLICIES.md` remain authoritative.

## 1. Gate status

**E0 status: PARTIALLY COMPLETE — exit gate remains open.**

The read-only source audit, branch reconciliation, visual capability inventory and native acceptance expansion are complete. The gate is not marked passed because the new repository still has no committed, reproducible reference-fixture corpus or native visual-regression baseline. E1 implementation is therefore not started by this audit.

## 2. Repositories and exact source snapshots

| Source | Reference |
|---|---|
| Native repository starting point | `docs/engineering-knowledge-transfer` at `3d36891b205fc9d27f56e904dd60c642feaf34fb` |
| V5 main baseline | `2df5de8dbb0e6d2b0110686dd1897791cd318f9a` |
| V5 engineering reference branch | `feat/studio3d-engine-foundation` at `d9ee6e394a7a5cc496f3e12e626deb2a167dc12c` |

GitHub compare reports that the V5 engineering reference branch is **26 commits ahead and 0 behind** V5 main, with 23 files changed in the comparison. It is not merged into V5 main. Its contents are read-only evidence for native feature requirements, not a change to the approved native architecture.

The V5 branch contains later source for a renderer-owned color pass, Bradford white balance, sparse PBR overrides, advanced physical material controls, frame metrics and binary project-asset storage. V5 main's `DEVELOPMENT-BASELINE-V5.8.md` describes an earlier CSS viewport-filter state. These claims refer to different commits and must not be conflated.

## 3. Source-level findings

### 3.1 Rendering and color
- The V5 renderer is Three.js/WebGL2; its baseline documents sRGB output, ACES Filmic tone mapping and PMREM-based environment processing.
- The later reference branch contains `RenderPass → ColorGradePass → OutputPass`.
- Color-grade settings include exposure, brightness, contrast, saturation, hue rotation, sepia, temperature and tint. The four stable preset IDs are `natural`, `cinema`, `vivid` and `mono`.
- Temperature/tint produce a Bradford chromatic-adaptation matrix. Tests assert identity for neutral settings, warm/cool direction and finite outputs at extremes.
- The documented render target prefers HalfFloat when `EXT_color_buffer_float` is available and falls back to UnsignedByte. No physical-device evidence proves the fallback/HDR behavior on the intended Android GPU.
- Four lighting presets are present: studio, sunset, showroom and dramatic. The later V5 branch also exposes key, hemisphere and rim light controls plus environment intensity/rotation.

### 3.2 Materials
- Sparse PBR overrides preserve imported base color and maps while allowing roughness, metalness, opacity, normal scale, AO, emissive and environment-reflection adjustments.
- Physical-only settings include clearcoat, transmission, IOR, sheen and iridescence. They are conditionally exposed for physical materials.
- Tests cover validation/clamping, imported map/color preservation, override reset, project snapshot behavior and material-type gating.
- This is not proof of image-level fidelity or device-level rendering quality.

### 3.3 Reference inventory discrepancy
The V4.5 legacy inventory documents 13 procedural materials. The inspected V5 branch catalogue exposes nine named presets: eight overlapping legacy names and `glass`; five legacy presets (`tire`, `tileDark`, `waterPool`, `marbleBlack`, `woodWalnut`) are absent from that catalogue. This remains a preservation risk. No removal is approved or performed.

### 3.4 Performance and lifecycle evidence
- V5 has a 60-sample rolling frame-interval sampler and reports draw calls, triangles, geometry/texture/object counts and render-call CPU time.
- The sampler's interval value is an average; it does not by itself establish p95 frame time, GPU time, memory peaks, heat, battery or sustained performance.
- The inspected source includes context-loss/restoration handling and explicit resource tracking. Device behavior remains unverified.

### 3.5 Project data
The reference branch includes binary asset storage/replacement and project snapshot tests. Full native project portability still requires independent design and round-trip validation for models, textures, HDR environments, materials, camera and lighting state.

## 4. Reference CI evidence

For V5 reference commit `d9ee6e394a7a5cc496f3e12e626deb2a167dc12c`:

- [Quality Gates run 51953603674](https://github.com/designammar76-star/studio-3d-pro-v5/actions/runs/51953603674) completed successfully on 2026-12-26. Its completed steps include dependency installation/audit reporting, TypeScript typecheck, unit tests and production web build.
- [Android debug build run 51953603687](https://github.com/designammar76-star/studio-3d-pro-v5/actions/runs/51953603687) completed successfully on 2026-12-26. Its completed steps include typecheck, unit tests, web build, Capacitor sync, Android `assembleDebug` and artifact upload.

These are results for the V5 reference branch only. They do not establish that the native repository builds, nor that the APK renders correctly on a physical phone. No physical-device result was available in this audit.

## 5. Preliminary hardware and renderer constraints for E1

The stated target device class includes a Redmi Note 13 with Snapdragon 685 / Adreno 610. Xiaomi's specification identifies the Adreno 610 GPU; Qualcomm's Snapdragon 685 brief lists OpenGL ES 3.2 and Vulkan 1.1 API support. This is a promising compatibility baseline, not a substitute for runtime capability queries on the exact handset/OS build.

Official Filament documentation describes an Android Java/JNI API, OpenGL ES 3.0+ and Vulkan 1.0 backends, PBR/IBL/HDR rendering, physical lights, multiple tone mappers including ACES and AgX, and color-grading controls. The current docs show Maven artifact version 1.82.0. Filament is Apache-2.0 licensed. These facts justify including Filament in the approved E1 comparison; they do **not** select it. OpenGL ES and Vulkan remain candidates per ADR-005, and a runnable prototype plus handset measurements are still required.

## 6. E0 exit checklist

| Exit condition | Result | Evidence / remaining work |
|---|---|---|
| V5 source/branch audited read-only | Pass | Exact V5 main and reference commits recorded above |
| Existing user-facing feature areas inventoried | Pass, with explicit gaps | `FEATURE-INVENTORY.md` and `FEATURE-PARITY-MATRIX.md` expanded to 46 acceptance rows |
| Conflicting or unverified claims flagged | Pass | CSS-filter vs renderer-pass commit discrepancy; 13 vs 9 procedural materials; FBX and portability gaps |
| Native acceptance requirements defined | Pass | Rows F-035 through F-046 added for lighting, HDR, color, PBR, telemetry and visual regression |
| Representative fixture corpus committed | **Not complete** | No reproducible native/reference fixture set has been added to the new repository |
| Fixed visual baseline captured | **Not complete** | Requires renderer prototype and controlled image captures on target hardware |
| No legacy code/configuration copied | Pass | This branch changes documentation only; no source code, dependencies, build files, workflows, secrets or artifacts copied |

## 7. Required closure work

E0 may close only after a reproducible, legally clean fixture set is added for GLB/glTF, OBJ/MTL, ASCII and binary STL, FBX (ASCII and binary where a valid sample can be produced), HDR/RGBE, textures and a representative project bundle. Each fixture must record origin/license, expected capabilities, size and SHA-256. At least one fixed model/HDR/material reference scene must have expected lighting/color notes.

Do not mark visual output verified from a CI build or from numeric unit tests alone. Do not begin broad native renderer implementation until this evidence package is available. The approved native architecture and renderer decision ADR remain unchanged.
