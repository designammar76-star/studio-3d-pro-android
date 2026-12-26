# Implementation Roadmap — Native Android

This roadmap is the delivery sequence for the new repository. Exit gates are mandatory; dates are not committed until scope and resourcing are measured.

## E0 — Reference audit and requirements baseline

**Work**
- Audit V5 source, branches and documentation read-only.
- Reconcile documented features against actual implementation and tests.
- Record feature inventory, parity matrix, known gaps, data formats, workflows and quality risks.
- Capture representative test assets and baseline expected behavior where licensing permits.

**Exit gate**
- Every known user-facing feature is inventoried.
- Uncertain or conflicting claims are flagged.
- Native requirements and acceptance tests are defined.
- No legacy code or build configuration has been copied.

## E1 — Native rendering-engine evaluation

**Candidates:** Filament, OpenGL ES, Vulkan; a hybrid only if justified by evidence.

**Work**
- Review current official documentation, release health, Android compatibility, licenses, ABI coverage and integration model.
- Build a minimal native proof of concept for each viable candidate.
- Test GLB/glTF loading, PBR materials, HDR/IBL, shadows, camera control, picking, transforms, surface lifecycle, resource release and large assets.
- Measure APK/native library size, startup, frame time, memory and device compatibility.

**Exit gate**
- Decision record compares candidates against weighted requirements.
- Prototype runs on representative Android hardware.
- Engine choice and known limitations are approved before broad editor implementation.

## E2 — Native application foundation

**Work**
- Establish Kotlin/Gradle/Android project and reproducible build.
- Add Jetpack Compose and Material 3.
- Establish agreed package/module boundaries, ViewModel/StateFlow, dependency injection only where justified, logging and error handling.
- Establish Room/DataStore/file abstraction only for defined requirements.
- Configure unit/instrumentation test foundations and static analysis.

**Exit gate**
- Clean checkout builds reproducibly.
- Native navigation and a minimal RTL/LTR shell work.
- Layer dependency rules and tests are in place.

## E3 — Renderer vertical slice

**Work**
- Integrate selected engine behind an adapter.
- Display a GLB model, orbit/pan/pinch camera, select/pick, and basic transforms.
- Add a basic PBR material and HDR environment/light.
- Handle Android lifecycle, surface recreation, background/foreground and deterministic resource cleanup.
- Add renderer telemetry and benchmark scenes.

**Exit gate**
- Functional prototype passes lifecycle and interaction tests.
- Frame-time/memory/asset-load measurements are recorded on target devices.
- No unresolved critical crash, leak, or context-loss issue.

## E4 — Project and asset foundation

**Work**
- Define versioned native project format and manifest.
- Implement asset repository, file-provider integration, validation and safe extraction.
- Implement atomic save/load, recovery, schema migrations and integrity checks.
- Add round-trip tests with representative models, textures, environments and scene state.

**Exit gate**
- Project reopens with no missing or altered referenced assets.
- Corrupt, malicious and oversized inputs fail safely.
- Migration and recovery behavior are tested.

## E5 — Core editor

**Work**
- Scene hierarchy and entity lifecycle.
- Selection, transform handles, numeric controls, snapping and visibility.
- Camera/navigation and gesture arbitration.
- Undo/redo, copy/paste/duplicate.
- Materials, lighting and editor panels.
- Maintain parity matrix and regression suite.

**Exit gate**
- Core editing workflows work end-to-end and survive save/reopen.
- All implemented commands have regression coverage.

## E6 — Advanced capabilities

**Work**
- Complete supported import/export formats.
- Urban/city template system.
- Vehicle, exploration, weather, water/fountain and other advanced systems after E0 scope confirmation.
- Advanced PBR/material authoring and visual effects.
- Accessibility, localization, large-scene and memory optimization.

**Exit gate**
- Each feature has acceptance evidence and no undocumented downgrade.
- Performance budgets are met or deviations approved.

## E7 — Hardening and release

**Work**
- Full unit, integration, instrumentation, UI, format, migration and regression testing.
- Security review of imported files and storage.
- Performance profiling on representative low/mid/high-tier Android devices.
- Reproducible release build, signing process and artifact provenance.
- Release notes and known-limitations report.

**Exit gate**
- All release-blocking defects resolved.
- Feature parity report is accurate.
- APK and build provenance verified.
- Physical-device results are recorded; CI alone is not accepted as device validation.

## Change control

Reorder or split phases only through a documented decision that explains dependencies and risk. Do not bypass a failed exit gate to make progress appear faster.
