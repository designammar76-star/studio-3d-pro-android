# Architecture Decision Records (ADR)

This file records decisions for the **new native Android repository**. Historical V5 decisions are not automatically binding.

## ADR-001 — Native Android is the product target

**Status:** Accepted  
**Decision:** Build a native Android application using Kotlin and Jetpack Compose/Material 3. Do not use WebView, React, HTML/CSS UI, or Capacitor.  
**Reason:** The product requirement is a native Android application, not a web application packaged as an APK.  
**Consequences:** V5 code and its runtime stack are reference-only. UI, platform integration and rendering must be implemented for Android.

## ADR-002 — V5 is read-only functional evidence

**Status:** Accepted  
**Decision:** Use `studio-3d-pro-v5` to discover features, behavior, defects, tests and lessons. Do not copy or merge its code, dependencies, build files, workflows, secrets, environment or artifacts.  
**Reason:** The previous architecture is not the target architecture.  
**Consequences:** Re-specify native contracts and reimplement behavior. Resolve discrepancies against source and tests.

## ADR-003 — Separate domain state from renderer objects

**Status:** Accepted  
**Decision:** Persist renderer-independent scene/entity/material/transform data and stable IDs. Keep live engine objects behind an adapter.  
**Reason:** Prevent engine coupling, simplify persistence, testing and possible engine evolution.  
**Consequences:** Explicit mapping and lifecycle/resource ownership are required.

## ADR-004 — Compose is the native presentation layer

**Status:** Accepted  
**Decision:** Use Jetpack Compose and Material 3 for application UI; ViewModel/StateFlow for observable state.  
**Reason:** Native UI, accessibility, localization and lifecycle integration.  
**Consequences:** Define viewport interop with the selected renderer without embedding product logic in rendering callbacks.

## ADR-005 — Rendering engine remains undecided pending prototype

**Status:** Accepted — evaluation required  
**Decision:** Compare Filament, OpenGL ES and Vulkan using documented criteria and runnable Android proof of concept.  
**Reason:** Rendering quality alone is insufficient; editor interaction, formats, lifecycle, memory, binary size, maintenance and device coverage matter.  
**Consequences:** No engine-specific production architecture should be committed before E1 exit gate.

## ADR-006 — Native project storage must be asset-safe and versioned

**Status:** Accepted in principle; schema design pending  
**Decision:** Use structured local metadata plus separately stored binary assets and a versioned portable project bundle. Room/DataStore are candidates for appropriate data classes; large assets should not be Base64-embedded by default.  
**Reason:** V5 experience exposed persistence, memory and asset-integrity risks.  
**Consequences:** Define atomic save, validation, migration, recovery, integrity and round-trip tests during E4.

## ADR-007 — Preserve functionality through explicit parity gates

**Status:** Accepted  
**Decision:** Every known feature is tracked in the inventory and parity matrix. No silent deletion or downgrade.  
**Reason:** Prior versions contain accumulated functionality and undocumented differences.  
**Consequences:** Feature changes require review, and completion requires acceptance evidence.

## ADR-008 — Isolated branches and review before integration

**Status:** Accepted  
**Decision:** Work on focused branches; do not push directly to `main`; no merge without explicit authorization.  
**Reason:** Keep changes auditable and protect the authoritative branch.  
**Consequences:** Each phase should produce reviewable commits and a clear validation report.

## ADR-009 — Quality evidence must distinguish CI from device validation

**Status:** Accepted  
**Decision:** Report unit/integration/UI/CI results separately from emulator and physical-device results.  
**Reason:** Successful compilation does not establish graphics correctness, stability, performance or hardware compatibility.  
**Consequences:** Release gates require recorded device evidence on the agreed device matrix.
