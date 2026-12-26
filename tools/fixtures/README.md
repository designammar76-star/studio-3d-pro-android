# Native renderer reference fixtures

This directory contains a deterministic, standard-library-only generator for small synthetic test assets used by the native rendering-engine evaluation.

## Generate and verify

```bash
python tools/fixtures/generate_reference_fixtures.py \
  --output testdata/renderer-reference \
  --verify
```

The generator writes a checker PNG, textured PBR GLB sphere, OBJ/MTL quad, ASCII and binary STL triangles, a minimal ASCII FBX 7.4 triangle, a small Radiance RGBE environment map, a sample scene/manifest, a ZIP-based `.s3d` bundle, and SHA-256 checksums.

The files are intentionally small synthetic fixtures, not production assets. The GLB is the primary PBR/HDR test object; the HDR file is a controlled low-resolution environment for renderer smoke tests. Visual quality still requires a fixed camera/light setup and captured reference images on actual Android devices.

## Provenance and limits

All generated mesh, texture and environment values are original procedural test data created for this project and are dedicated to the public domain under [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode).

The ASCII FBX is a minimal parser smoke fixture. It is not a broad FBX conformance corpus. A valid binary FBX fixture from a documented, legally redistributable source is still required before the FBX import parity gate can pass.

No V5 application code, build configuration, dependencies, workflows, secrets or generated application artifacts are copied by this fixture generator.
