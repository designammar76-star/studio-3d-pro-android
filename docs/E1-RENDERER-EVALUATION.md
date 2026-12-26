# E1 — Renderer Evaluation

**Branch:** `work/e1-renderer-evaluation`  
**Status:** In progress. No production renderer is selected.  
**Architecture authority:** The approved ADR-005 still requires a runnable prototype and evidence before selection. This branch is a disposable evaluation surface; it is not the product architecture or a decision to integrate Filament.

## 1. Current candidate evidence

| Candidate | Evidence | Current status |
|---|---|---|
| Filament | Android Java/JNI API; GLB/glTF loader; PBR, IBL/HDR, physical lights/shadows, post-processing and ACES/AgX tone mappers; OpenGL ES and Vulkan backends; Apache-2.0 | Strong candidate; initial prototype in this branch |
| Direct OpenGL ES | Android supports a low-level programmable graphics API; broad device presence, but the app would own the PBR material pipeline, IBL, shadows, importers, post-processing and resource lifecycle | Not prototyped yet; engineering-cost baseline required |
| Direct Vulkan | Explicit low-level graphics API; fine control over pipelines/resources; more setup, driver/extension/device coverage and native maintenance burden | Not prototyped yet; API availability is not proof of rendering viability |

Filament 1.82.0 is pinned rather than using a dynamic version. Its Android runtime is distributed through Maven Central under Apache-2.0. The official documentation describes OpenGL ES 3.0+ and Vulkan 1.0 backends on Android, PBR/IBL/HDR, physical lights/shadows, post-processing, color grading and several tone mappers. The exact backend/device acceptance still needs runtime testing on the target handset.

## 2. Prototype delivered in this branch

The E1 Renderer Lab is a native Kotlin + Jetpack Compose application shell. It uses Filament 1.82.0 and a SurfaceView/ModelViewer integration. The UI can select Filament's OpenGL ES backend or Vulkan backend when Android advertises Vulkan 1.1 or newer. It loads the deterministic five-material GLB and generated Radiance HDR fixture, builds a cubemap and specular IBL on the GPU, and exposes:
- Four light setups based on the V5 reference values (key light plus independent fill/rim directional lights; the skybox remains the same HDR fixture in this first pass).
- HDR environment intensity and rotation.
- ACES tone mapping, exposure, contrast, saturation and white balance temperature/tint.
- Orbit, pan and pinch zoom through Filament's ModelViewer.
- Approximate CPU-side frame interval, p95 frame interval and first-rendered-frame time.

The environment map is deliberately small (16×8) so it can be generated and loaded reproducibly in CI. It is a smoke/reference environment, not a final studio HDR asset. The PBR strip is deterministic and synthetic.

## 3. Important scope boundary

The current selector compares **Filament on OpenGL ES vs Filament on Vulkan**. It does not yet constitute proof that standalone/direct OpenGL ES or a custom Vulkan renderer can match Filament's PBR feature set. These two low-level candidates remain open and must be evaluated with a small, equivalent scope before an engine decision.

The Vulkan feature reported by PackageManager is only a preflight check. Actual instance/device/queue/extension creation can still fail on a given GPU/driver. If Filament fails to initialize Vulkan, record the precise device/build/log and do not fall back silently while reporting Vulkan results.

The frame numbers in the UI are CPU-side Choreographer intervals. They are not GPU execution times, GPU memory, thermals, battery or sustained performance measurements.

## 4. Build and validation

The dedicated workflow:
1. Installs JDK 17, Gradle 9.6.0 and Android SDK 36.
2. Generates the GLB and HDR assets from the versioned fixture generator.
3. Runs `testDebugUnitTest` and `assembleDebug`.
4. Prints APK size and SHA-256, then uploads an arm64 debug APK.

CI success establishes compilation, JVM tests and packaging only. It does not prove that Filament starts on a physical device or that Vulkan works on the target GPU. The user-device run must capture the device/model, Android build, GPU driver, selected backend, startup/first-frame time, frame-time percentiles, memory and screenshots of the fixed scene.

## 5. E1 decision gates still open

- Build both Filament backend variants and verify on the exact target hardware.
- Capture identical images for the five-material strip under the four presets and natural color grading.
- Verify HDR intensity/rotation changes reflections as well as scene illumination.
- Compare tone mapping/white balance output and ensure no double sRGB transform.
- Measure APK/native-library size, startup, memory, p50/p95 frame time, sustained performance and thermal behavior.
- Prototype direct OpenGL ES and direct Vulkan only if they remain viable after the Filament measurements.
- Record a weighted decision ADR only after all required candidate evidence is reviewed.

No final engine selection, main-branch change or PR merge is authorized by this work.
