# Quality and Test Strategy

## 1. Quality objectives

Protect functional parity, rendering correctness, data integrity, security, lifecycle stability, responsiveness, accessibility, and reproducibility. Tests must cover failure paths as well as the successful path.

## 2. Test levels

### Unit tests
- Domain invariants, transform math, IDs, validation and serialization.
- Command execute/undo/redo and command grouping.
- Project schema validation and migrations.
- Asset metadata/path/size validation.
- Import/export metadata and deterministic helpers.

### Integration tests
- Repository and database behavior.
- Project save/load and asset reference resolution.
- Atomic replacement, rollback and recovery.
- Renderer adapter interactions and resource ownership.
- Import pipeline, cancellation, progress and error propagation.

### Instrumentation and UI tests
- Compose navigation, state restoration, dialogs and error states.
- RTL/LTR layout, accessibility semantics and touch targets.
- File picker/document-provider import and save/share flows.
- Background/foreground, rotation, activity recreation and process recreation where applicable.
- Viewport gestures and conflicts between camera navigation and object manipulation.

### Asset-format regression tests
Maintain versioned, legally usable fixtures for GLB/glTF, OBJ, STL (ASCII and binary), FBX (ASCII and binary), HDR/RGBE, textures and representative project archives. For each fixture record origin/license, expected feature subset, size and expected output. Test malformed and adversarial inputs too.

### Visual regression tests
Use fixed reference scenes and controlled camera/lighting/material settings. Compare screenshots or rendered outputs with documented tolerances; account for GPU/driver variability. Record engine version, device, OS, color space and capture settings.

## 3. Renderer and performance validation

Measure on representative Android devices:
- frame time distribution (median, p95 and worst observed), frame pacing and sustained behavior;
- startup and first-frame time;
- import/parse duration by format and asset size;
- CPU and memory usage, native heap and GPU memory where measurable;
- draw calls, triangles, texture dimensions/count and resource lifetime;
- battery/thermal behavior during sustained sessions;
- APK/AAB size and per-ABI native library contribution.

Set budgets after collecting a baseline on target devices; do not invent universal thresholds before the engine and device matrix are selected. Profile release-like builds, not only debug builds.

## 4. Lifecycle and resource safety

Test initialization, pause/resume, surface recreation, navigation away/back, renderer destruction/recreation, device memory pressure, failed asset load and repeated open/close cycles. Verify every GPU/native resource has a clear owner and release path. Test shared-resource reference behavior and ensure no double-dispose or use-after-release.

## 5. Persistence and security

- Round-trip: save → close/restart → reopen; compare scene and asset hashes/metadata.
- Migration: each supported prior schema → current schema, including rollback/failure behavior.
- Archive defense: path traversal, duplicate paths/IDs, unsupported compression, malformed central directory, excessive entry count, decompression bombs, oversized files and mismatched declared sizes.
- Atomicity: simulate interrupted writes and replacement failures.
- Privacy: ensure logs and crash reports do not leak file contents or secrets.

## 6. CI and reproducibility

The new repository must define its own Android-native CI after the project/toolchain exists. Do not copy V5 workflows. CI should run formatting/static checks, unit tests, relevant integration tests and a clean Gradle build. Add emulator/instrumentation tests where practical. Keep secrets out of workflow files and use protected repository secrets only when necessary.

Record exact command, toolchain, commit, exit status and artifact identity for each validation run.

## 7. Quality gates

A change is blocked if:
- a critical feature regression exists;
- tests fail or are skipped without documented justification;
- imported data can crash or corrupt the app through an unhandled input path;
- resources leak across repeated lifecycle cycles;
- a migration loses project data;
- a performance regression exceeds an agreed budget without approval;
- a build or test result is represented inaccurately.

A successful build proves compilation/packaging only. It does not prove visual quality, hardware compatibility, stability, or performance.
