# Studio 3D Pro — Project Charter

**Status:** Approved project direction; implementation not yet established in this repository.  
**Target:** Native Android application.  
**Repository:** `designammar76-star/studio-3d-pro-android`.

## 1. Product objective

Build Studio 3D Pro as a capable, touch-first 3D scene editor and creation environment for Android. The application must be native in its application architecture and user interface. It must not be a WebView wrapper around a React/HTML application.

The previous `studio-3d-pro-v5` repository is a read-only functional and engineering reference. This repository is the sole source of truth for the new application's implementation, architecture, dependencies, build configuration, and future decisions.

## 2. Non-negotiable constraints

- Native Android application; Kotlin is the primary implementation language.
- Native Android UI using Jetpack Compose and Material 3.
- No WebView, React, HTML/CSS application UI, or Capacitor runtime.
- Do not copy or merge source code, build files, workflows, dependencies, environment files, signing material, or generated artifacts from V5.
- Preserve all existing new-repository files. Changes must be additive and reviewed.
- Do not remove, silently downgrade, or omit an inventoried user-facing capability. Any scope change requires an explicit decision and an updated parity record.
- Work on isolated branches. Do not push directly to `main`; do not merge or publish a PR as ready without review and authorization.
- A successful CI build is not evidence of physical-device stability or acceptable graphics performance.

## 3. Reference hierarchy

1. This repository's current source, tests, decisions, and approved documentation govern implementation.
2. Approved documents in this repository govern project policy and planned architecture until superseded by a recorded decision.
3. V5 provides evidence about prior features, behavior, limitations, defects, and lessons. It does not dictate the new technology stack.
4. Where V5 documentation conflicts with inspected source, record the discrepancy and validate behavior before treating it as a requirement.

## 4. Product capability areas

The intended capability inventory includes scene creation and editing, selection and transforms, camera/navigation, geometry and urban templates, model and environment import, materials/PBR, lighting/HDR, undo/redo and clipboard commands, project persistence, asset management, export, and advanced systems such as city/vehicle/exploration features where validated in the reference.

The inventory is a preservation target, not a claim that these capabilities already exist in this repository or are all fully implemented in V5.

## 5. Delivery principles

- Establish evidence before implementation.
- Prove the rendering-engine choice with a small native prototype.
- Build vertical slices with measurable acceptance criteria.
- Keep domain data independent of renderer-specific objects.
- Test file parsing, persistence, lifecycle, resource ownership, and failure paths.
- Measure frame time, memory, startup, import latency, and thermal behavior on representative Android hardware.
- Maintain traceability from every inventoried feature to implementation and tests.

## 6. Definition of project success

The project is successful when the native application provides the agreed feature set with reliable project round-tripping, stable renderer lifecycle, acceptable performance on target devices, accessible touch-first RTL/LTR UI, reproducible builds, and documented test evidence. No single APK build or screenshot alone satisfies this definition.
