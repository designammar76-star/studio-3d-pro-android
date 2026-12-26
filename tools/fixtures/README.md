# Native renderer reference fixtures

This directory contains deterministic generators for small synthetic test assets used by the native rendering-engine evaluation.

## Generate and verify the full fixture corpus

Requires Python 3.12+ and Blender 4.5.17 with its built-in FBX exporter:

~~~bash
OUT=testdata/renderer-reference
python tools/fixtures/generate_reference_fixtures.py --output "$OUT"
blender --background --python tools/fixtures/generate_binary_fbx_with_blender.py -- --output "$OUT/reference_binary.fbx"
python tools/fixtures/generate_reference_fixtures.py --output "$OUT" --verify --require-binary-fbx
~~~

The corpus includes a checker PNG, textured PBR GLB sphere, OBJ/MTL quad, ASCII and binary STL triangles, ASCII FBX 7.4, Blender-generated binary FBX 7.4, Radiance RGBE environment map, sample scene/manifest, ZIP-based `.s3d` bundle and SHA-256 checksums.

The binary FBX fixture is generated from original procedural geometry and material values with Blender's bundled exporter. No upstream FBX sample asset is redistributed. The verifier checks the binary signature, FBX version, file length and SHA-256 manifest; the native import implementation must still parse the fixture in its own format-level tests.

## Provenance and limits

Generated mesh, texture and environment values are original procedural test data created for this project and are dedicated to the public domain under [CC0 1.0](https://creativecommons.org/publicdomain/zero/1.0/legalcode). Blender is used only as a fixture-generation tool in CI; it is not an application runtime dependency.

Blender 4.5.17 is pinned for reproducibility. The Ubuntu package supplied Blender 5.0.1, whose FBX exporter property registration failed in CI; the fixture workflow therefore installs the official 4.5.17 binary and verifies its SHA-256 against Blender's published checksum file.

These small files are parser/renderer fixtures, not production assets or a comprehensive format-conformance corpus. FBX importer acceptance still requires opening the fixtures in the eventual native implementation and checking geometry/material results.

No V5 application code, build configuration, dependencies, workflows, secrets or generated application artifacts are copied by this fixture generator.
