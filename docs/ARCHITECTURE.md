# Target Architecture — Native Android

**Status:** Target architecture for evaluation and implementation. Components and library versions are not yet installed or verified in this repository.

## 1. Architectural constraints

Use Kotlin and Android-native application components. Keep UI, application orchestration, domain rules, rendering engine, and platform infrastructure separated. The 3D engine must not become the owner of product/business rules, and Compose must not manipulate renderer internals directly.

## 2. Proposed layers

| Layer | Responsibilities | Must not depend on |
|---|---|---|
| Presentation | Compose screens, UI state rendering, navigation, accessibility, ViewModels | Renderer implementation details; storage implementation |
| Application | Use cases, command orchestration, import/export workflows, project operations | Compose UI |
| Domain | Scene, entity, transform, material, lighting, project and asset models; validation and invariants | Android UI, database, renderer SDK |
| Engine | Rendering adapter, scene graph realization, camera, picking, GPU resources, render lifecycle | Compose and persistence details |
| Infrastructure | Room/DataStore, file access, asset repository, serialization, platform adapters | Presentation |
| Platform integration | Android lifecycle, document picker, permissions, background work, share/save | Domain policy |

The precise module/package boundaries should be chosen after E0/E1. Begin with a maintainable modular structure; do not create a multi-module architecture merely for appearance.

## 3. State and execution

- Use ViewModel with StateFlow for screen/application state.
- Keep state immutable where practical and represent selected objects by stable IDs.
- Do not store live renderer objects (scene nodes, GPU buffers, textures, materials, engine handles) in ViewModel state, Room, or serialized project data.
- Use Kotlin Coroutines for asynchronous work. Use WorkManager only for deferrable work that must survive process exit; do not use it as a substitute for interactive rendering or immediate import feedback.
- Define explicit cancellation, progress, error, and lifecycle behavior for long-running imports and exports.

## 4. Persistence

- Room is the candidate for structured local metadata and project indexing.
- DataStore is the candidate for small application preferences.
- Large binary assets should be stored as files or content-addressed assets, not as Base64 strings in JSON or oversized database rows by default.
- A project bundle should contain a versioned manifest, scene description, and referenced binary assets. Validate paths, sizes, counts, types, and references before extraction or loading.
- Define atomic save/replace behavior, integrity checks, schema migrations, backup/recovery, and round-trip tests before declaring the format stable.
- The V5 `.s3d` concept may inform requirements, but its implementation and schema must be independently reviewed and redesigned for native use.

## 5. Rendering engine decision

No engine is selected by this document. Evaluate at minimum:

- **Filament:** native real-time PBR renderer; assess Android integration, glTF support, lifecycle, custom rendering/editor interaction requirements, binary size, ABI coverage, license, and maintenance.
- **OpenGL ES:** lower-level control and broad Android support; assess engineering cost, shader/material implementation burden, and long-term maintenance.
- **Vulkan:** explicit modern GPU API; assess device/driver coverage, complexity, debugging burden, and whether its performance/control benefits justify the cost.

The evaluation must include a runnable proof of concept and representative assets. Do not choose solely from feature lists or assumptions. Consider a hybrid only if a documented prototype demonstrates a concrete advantage without introducing unacceptable integration complexity.

## 6. Engine adapter contract

Expose renderer-independent operations such as create/remove entity, update transform, set material parameters, set lighting/environment, select/pick, frame camera, load asset, capture/export where supported, and handle lifecycle. Define stable IDs and explicit ownership/disposal semantics. Domain objects must remain serializable and renderer-agnostic.

## 7. UI and interaction

- Jetpack Compose + Material 3 for native UI.
- Touch-first viewport interactions: orbit, pan, pinch zoom, selection, transform handles, and contextual tools.
- Arabic RTL and English LTR must both be supported; direction must not be hard-coded into geometry or engine logic.
- Define gesture arbitration between viewport navigation, object manipulation, panels, and system navigation.
- Accessibility semantics, touch target sizing, keyboard/physical input where applicable, and adaptive layouts are quality requirements.

## 8. Dependency and version policy

Choose stable, maintained libraries after checking compatibility with the selected Android Gradle Plugin, Kotlin, min/target SDK, ABI requirements, license, transitive dependencies, vulnerability history, and release activity. Pin versions deliberately and document upgrade rationale. Do not copy V5 JavaScript dependency versions or its toolchain.
