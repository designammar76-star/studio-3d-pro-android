# Risk Register — Native Android Migration

Risk ratings are provisional until E0/E1 measurements. Review this register at each phase gate.

| ID | Risk | Impact | Mitigation / evidence required |
|---|---|---|---|
| R-01 | Native engine lacks a required editor interaction or import/export capability | High | Prototype picking, transforms, custom materials, lifecycle and formats before engine selection |
| R-02 | Engine/SDK compatibility or maintenance changes | High | Review release activity, Android support, license, ABI and upgrade policy before adoption |
| R-03 | GPU/native memory exhaustion on mid/low-tier devices | High | Asset budgets, texture limits, telemetry, stress tests and deterministic resource release |
| R-04 | Renderer lifecycle/surface recreation failures | High | Explicit lifecycle adapter and repeated background/foreground/recreation tests |
| R-05 | Large model parsing blocks UI or causes memory spikes | High | Background parsing, cancellation, streaming/chunked IO where supported, size limits |
| R-06 | Imported format fidelity differs from V5 | High | Fixture corpus, format-specific capability matrix, independent viewer validation |
| R-07 | FBX support is incomplete or exporter subset is mistaken for full support | High | Declare supported subset; test ASCII and binary separately; use independent consumers |
| R-08 | Project format loses external assets or material/camera state | High | Versioned manifest, asset hashes, round-trip and migration tests |
| R-09 | Archive/file input is malicious or malformed | High | Path normalization, size/count/ratio limits, type validation, safe extraction and fuzz tests |
| R-10 | Renderer-specific objects leak into domain/persistence | Medium | Enforce adapter boundary and architecture tests/review |
| R-11 | Gesture conflicts make viewport editing unreliable | Medium | Gesture arbitration model and automated/manual touch scenarios |
| R-12 | RTL/LTR or adaptive UI defects | Medium | Localization/layout tests on multiple screen sizes and font scales |
| R-13 | Scope expansion causes feature omissions or schedule instability | High | Feature inventory, parity gates, phase exit criteria and explicit deferral decisions |
| R-14 | Dependency supply-chain or license issue | High | Dependency review, lock/pinning, license inventory and vulnerability monitoring |
| R-15 | CI success is mistaken for device validation | High | Separate CI, emulator and physical-device evidence in reports |
| R-16 | APK/native library size becomes excessive | Medium | Track size by ABI and dependency; evaluate packaging options without sacrificing required features |
| R-17 | Battery and thermal throttling degrade sustained editing | Medium | Sustained-session profiling and adaptive quality/render scheduling |
| R-18 | V5 documentation overstates or conflicts with actual behavior | Medium | Treat V5 as evidence, reconcile source/tests, mark uncertain claims in parity matrix |

## V5 lessons to retain

The previous implementation documented WebGL context loss, explicit GPU resource disposal, Base64 memory overhead, main-thread parsing, CSS-filter color grading limitations, imported-material preservation, and archive validation risks. These are useful problem statements, not instructions to reuse the V5 implementation. Translate each into native-specific design and tests.
