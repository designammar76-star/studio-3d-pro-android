# E0 — Reference Audit and Requirements Baseline

**Project:** Studio 3D Pro — Native Android  
**Audit date:** 2026-12-26  
**Target repository:** `designammar76-star/studio-3d-pro-android`  
**Work branch:** `work/e0-reference-audit`  
**Audited branch head:** `fddb9ea34607744f2f4fc29178c5c3da454e155e`  
**Authority:** `PROJECT-CHARTER.md`, `ARCHITECTURE.md`, `ARCHITECTURE-DECISIONS.md` and `ENGINEERING-POLICIES.md` remain authoritative.

## 1. Gate status

**E0 status: COMPLETE — exit criteria passed.**

The V5 read-only source audit, branch reconciliation, feature inventory, native acceptance expansion, legal synthetic fixture corpus, reproducible generation workflow and visual-reference specification are complete.

E0 does **not** claim that a native rendering engine has been selected, that a Native Android app has been implemented or built, or that rendered output has been visually approved on physical hardware. Those are E1 and later gates. The fixed visual specification and input fixtures are now available so that each E1 candidate can be evaluated using the same evidence.

## 2. Repositories and exact source snapshots

| Source | Reference |
|---|---|
| Native repository starting point | `docs/engineering-knowledge-transfer` at `3d36891b205fc9d27f56e904dd60c642feaf34fb` |
| V5 main baseline | `2df5de8dbb0e6d2b0110686dd1897791cd318f9a` |
| V5 engineering reference branch | `feat/studio3d-engine-foundation` at `d9ee6e394a7a5cc496f3e12e626deb2a167dc12c` |
| Native E0 working branch | `work/e0-reference-audit` at `fddb9ea34607744f2f4fc29178c5c3da454e155e` |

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

- [V5 Quality Gates run 51953603674](https://github.com/designammar76-star/studio-3d-pro-v5/actions/runs/51953603674) completed successfully on 2026-12-26. Its steps include dependency installation/audit reporting, TypeScript typecheck, unit tests and production web build.
- [V5 Android debug build run 51953603687](https://github.com/designammar76-star/studio-3d-pro-v5/actions/runs/51953603687) completed successfully on 2026-12-26. Its steps include typecheck, unit tests, web build, Capacitor sync, Android `assembleDebug` and artifact upload.

These are results for the V5 reference branch only. They do not establish that the Native repository builds, nor that the APK renders correctly on a physical phone.

## 5. Native renderer reference-fixture evidence

### 5.1 Reproducible corpus

The Native repository now contains:
- `tools/fixtures/generate_reference_fixtures.py`: standard-library-only deterministic generator.
- `tools/fixtures/generate_binary_fbx_with_blender.py`: independent Blender binary FBX 7.4 export and re-import check.
- `tools/fixtures/README.md`: generation and provenance instructions.
- `.github/workflows/verify-reference-fixtures.yml`: independent fixture CI workflow using Python 3.12 and Blender 4.5.17.

The fixture workflow produces:
- GLB with a five-material PBR calibration strip: dielectric white, polished gold, textured blue alloy, brushed steel and dark rough metal.
- OBJ/MTL quad.
- ASCII and binary STL.
- ASCII and binary FBX 7.4.
- Radiance RGBE HDR and checker PNG.
- Scene/manifest and ZIP-based `.s3d` bundle.
- SHA-256 manifest and embedded asset integrity checks.

All generated test geometry, texture and environment values are original synthetic assets dedicated to CC0-1.0. No upstream model/texture sample is redistributed. Blender is a test-fixture generator only and is not an application runtime dependency.

### 5.2 Latest successful run

[Native fixture verification run 51994950606](https://github.com/designammar76-star/studio-3d-pro-android/actions/runs/51994950606) completed successfully on 2026-12-26 for commit `fddb9ea34607744f2f4fc29178c5c3da454e155e`.

All workflow steps passed:
1. Install pinned Blender 4.5.17 and verify its official SHA-256.
2. Generate deterministic non-FBX fixtures.
3. Generate original binary FBX 7.4.
4. Verify all fixture structures and checksums.
5. Upload the fixture artifact.

The binary FBX exporter check also re-imports the written file into a clean Blender scene and verifies one mesh, sufficient vertex/polygon counts and a material slot. The GLB verifier confirms five materials, five meshes/nodes, all calibration values, and default-scene references. The project-bundle verifier checks ZIP integrity, embedded asset sizes and SHA-256 values.

- Artifact: `studio3d-native-renderer-reference-fixtures`
- Artifact ID: `17930420901`
- Artifact SHA-256: `25160708610580e6960bb7e7a8fa50297f832b33767bd750b24b6f7d1cc49768`
- Artifact size: 41,797 bytes
- Retention: until 2027-01-25 19:10:31 UTC

[Download/view the Actions artifact](https://github.com/designammar76-star/studio-3d-pro-android/actions/runs/51994950606)

### 5.3 Failed attempt and correction record

The first binary-FBX run using Ubuntu's packaged Blender 5.0.1 failed because the FBX exporter operator rejected properties expected by the generation script. The actual job log was inspected; the failure was not ignored. The workflow was changed to download official Blender 4.5.17, verify its published SHA-256 before extraction, and then generate/re-import the binary FBX. Subsequent run `51994718223` passed, and the expanded run `51994950606` passed with the five-material strip and re-import checks.

## 6. Fixed visual reference specification

`docs/VISUAL-REFERENCE-SCENE.md` records:
- Five known PBR material definitions and metallic/roughness factors.
- Fixed camera position, target and field of view.
- Baseline HDR environment and neutral color-grade state.
- The four V5 lighting-preset values and four V5 color-grade preset values as reference targets.
- Required checks for PBR response, HDR/IBL, independent lighting controls, linear/color-space ordering, white balance, imported-material preservation, visual regression and performance.

This is a test specification and expected-behavior baseline, **not a captured rendered image**. Physical-device image captures and GPU/performance measurements belong to E1 renderer prototypes, because no native renderer has yet been selected or implemented. No visual quality result is claimed from fixture-generation CI.

## 7. E0 exit checklist

| Exit condition | Result | Evidence |
|---|---|---|
| V5 source/branch audited read-only | Pass | Exact V5 main and reference commits recorded above |
| Existing user-facing feature areas inventoried | Pass, with explicit gaps | `FEATURE-INVENTORY.md` and `FEATURE-PARITY-MATRIX.md` contain 46 acceptance rows |
| Conflicting or unverified claims flagged | Pass | CSS-filter vs renderer-pass snapshot; 13 vs 9 procedural materials; FBX and project portability gaps |
| Native acceptance requirements defined | Pass | Rows F-035 through F-046 added for lighting, HDR, color, PBR, telemetry and visual regression |
| Representative reproducible fixture corpus generated and verified | Pass | Run `51994950606`, artifact ID `17930420901`, SHA-256 recorded above |
| Fixed visual comparison setup and expected behavior documented | Pass | `VISUAL-REFERENCE-SCENE.md`; rendered PNG baseline explicitly deferred to E1 |
| No legacy implementation/configuration transferred | Pass | All additions in this branch are original audit documentation and independent fixture tooling; no V5 application source, dependencies, build setup, secrets, signing material or application artifacts copied |

## 8. E0 completion decision and E1 entry

E0 exit criteria are **passed**. Proceed to E1, while keeping the following device-dependent items open:
- Capture the fixed reference scene using each viable Native engine on representative Android hardware.
- Measure startup, first frame, frame-time distribution (including p95), memory/native heap, GPU resource use, thermal behavior and APK/native library size.
- Test renderer lifecycle, surface recreation, background/foreground and resource disposal on-device.
- Independently validate HDR range, tone mapping, color management, material response and visual differences.

The first Native app/build does not yet exist in this repository; E0 has established its evidence corpus and acceptance gates, not an application implementation. Keep E1 limited to runnable proof-of-concept branches and do not select or integrate a production engine before the approved decision gate. Do not merge this work branch into `main` without separate authorization.
