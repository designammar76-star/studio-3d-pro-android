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

The environment map is a deterministic 256×128 Radiance RGBE studio HDRI with separate neutral/cool/warm reflection panels. Every scanline RLE packet and the complete payload length are validated. It is a synthetic reference environment, not a photographic HDR capture. The PBR strip is deterministic and synthetic.

## 3. Important scope boundary

The current selector compares **Filament on OpenGL ES vs Filament on Vulkan**. It does not yet constitute proof that standalone/direct OpenGL ES or a custom Vulkan renderer can match Filament's PBR feature set. These two low-level candidates remain open and must be evaluated with a small, equivalent scope before an engine decision.

The Vulkan feature reported by PackageManager is only a preflight check. Actual instance/device/queue/extension creation can still fail on a given GPU/driver. If Filament fails to initialize Vulkan, record the precise device/build/log and do not fall back silently while reporting Vulkan results.

The frame numbers in the UI are CPU-side Choreographer intervals. They are not GPU execution times, GPU memory, thermals, battery or sustained performance measurements.

## 4. Build and validation

The dedicated workflow:
1. Installs JDK 17 and Gradle 9.6.0, then downloads Android API 37.2-ext25 and verifies its official package digest before installation.
2. Generates the GLB and HDR assets from the versioned fixture generator.
3. Runs `testDebugUnitTest` and `assembleDebug`, then verifies JUnit XML, APK signature, package ID, arm64 native libraries and embedded GLB/HDR assets.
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


## 6. First verified CI package

The first successful build is recorded at [run 51997606357](https://github.com/designammar76-star/studio-3d-pro-android/actions/runs/51997606357), commit `39eb101a2e97af1c0ee1fad47d53bf74ac0bedaf`.

- JVM task: `:app:testDebugUnitTest` — passed.
- Android task: `:app:assembleDebug` — passed.
- APK size: 18,651,829 bytes.
- APK SHA-256: `a54b51f9ac973f31ac9fb890598917faaabd5fd5adb1648686225050e8ad11e7`.
- Artifact ID: `17931029952`.
- Artifact ZIP SHA-256: `8627e6be0a40d10c1c980d86286ddd5077a5964e27128840d62a5e0b64855cb5`.

The artifact was downloaded and independently inspected in the current session: ZIP integrity passed; the APK contains `libfilament-jni.so`, `libfilament-utils-jni.so` and `libgltfio-jni.so` under `arm64-v8a`, plus the reference GLB and HDR assets. The artifact contents are not a physical-device runtime test.

Filament 1.82.0 emitted a deprecation warning for the former `ColorGrading.Builder.toneMapping(ToneMapping.ACES)` API. This E1 update migrates to `ToneMapper.ACES` and uses the HIGH 32-bit LUT quality mode. The current commit must pass CI again before this refinement is accepted.


## 7. Native Android editor surface (E1 UI refinement)

The renderer evaluation screen was reshaped to follow the approved Studio 3D Pro mobile visual reference: charcoal surfaces, red interaction accent, Arabic RTL layout, a full-size 3D viewport, a compact contextual control deck and native bottom navigation. The long vertically-scrolling diagnostic-card layout was removed.

This screen is implemented with:
- `ComponentActivity` and Kotlin `setContent`.
- Jetpack Compose Material 3 `Scaffold`, `NavigationBar`, `NavigationBarItem`, `Surface`, `DropdownMenu` and `Slider`.
- An explicit Arabic `LayoutDirection.Rtl`.
- Android `AndroidView` hosting the renderer's `SurfaceView`, backed by Filament's Android/JNI libraries.

There is no `WebView`, HTML page, JavaScript runtime or Capacitor shell in this application. The interface is compiled into the Android APK as native Android UI; the 3D viewport is an Android surface rendered by Filament.

The visible E1 controls are limited to functions that exist in this evaluation prototype: scene inspection gestures, four lighting presets, HDR intensity/rotation, exposure/contrast/saturation/white-balance controls, and OpenGL ES/Vulkan backend selection with a Vulkan capability preflight. Product actions such as project creation, undo/redo, saving, importing/exporting and material editing are not fabricated as working buttons in this renderer lab; they remain separate product implementation requirements in the feature inventory/parity matrix.

## 8. Latest native UI build evidence

- Workflow: [Build Native Renderer Evaluation APK — run 52000465031](https://github.com/designammar76-star/studio-3d-pro-android/actions/runs/52000465031).
- Source commit: `d478145b0cce083d1867e63e59cbcb2f720194e0`.
- Result: successful.
- Unit tests: 5 passed, 0 failures, 0 errors, 0 skipped.
- APK packaging/signature/ABI/asset validation: passed.
- APK size: 18,682,365 bytes (17.82 MiB).
- APK SHA-256: `d1c4e03ae906b7894742a842857b88eb8dc00d2e09f94246df2b41b1638c0490`.
- GitHub artifact ID: `17932732087`; artifact ZIP SHA-256: `82d0622013df05c96e4b499aabe9e576465d48b4fe4e1ad716f97e4ed892a27b`.

The APK artifact was downloaded in the current session and independently checked: ZIP integrity passed, APK ZIP integrity passed, and the archive contains only arm64 native renderer libraries plus the reference GLB/HDR assets. The workflow also verified its Android package identity and APK signature.

**Remaining runtime gate:** no physical-device execution or screenshot capture has yet been performed. The CI build and JVM tests do not establish rendering quality, GPU stability, Vulkan viability, thermal behavior or sustained performance on the target phone. No production engine decision is made by this E1 evidence.
