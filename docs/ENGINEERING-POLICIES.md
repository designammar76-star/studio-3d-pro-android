# Engineering Policies

## 1. Repository authority and change control

- This repository is the authoritative implementation repository for the native application.
- The V5 repository is reference-only and must not be modified as part of this work.
- Never transfer code, build configuration, workflows, secrets, environment files, signing keys, APKs, or generated outputs from V5.
- Inspect the current tree and branch head before each write operation.
- Work on a focused branch from the current approved base. Never commit directly to `main`.
- Keep changes small, reviewable, and scoped. Do not reformat or rewrite unrelated files.
- No merge, release, or change to protected/default branch without explicit authorization.

## 2. Feature preservation

- Maintain `FEATURE-INVENTORY.md` and `FEATURE-PARITY-MATRIX.md`.
- Every existing or newly discovered feature must have an owner, behavioral description, implementation status, and acceptance test.
- A feature is not complete because a button or screen exists; its end-to-end behavior must work.
- Any proposed removal, downgrade, replacement, or behavior change requires a documented rationale, impact analysis, migration plan, and approval.
- Keep known gaps visible; do not mark unverified capabilities as supported.

## 3. Architecture and design

- Domain rules must not depend on Compose, Android framework UI classes, persistence SDKs, or renderer-specific object types.
- Renderer objects and GPU resources must have explicit ownership and deterministic release paths.
- Avoid global mutable state and hidden cross-layer dependencies.
- Prefer stable interfaces and tested open-source components over unnecessary custom implementations.
- Do not add abstractions, modules, or dependencies without a concrete use case and maintenance justification.
- Record material architecture changes as ADRs with context, options, decision, consequences, and validation evidence.

## 4. Code quality

- Use Kotlin strictness and static analysis appropriate to the selected toolchain.
- Handle errors explicitly; avoid swallowing exceptions or reporting success before completion.
- Validate external inputs at boundaries: imported files, project archives, asset metadata, and user-provided values.
- Avoid blocking the main thread with parsing, decompression, database, or file operations.
- Bound memory use for large models, textures, and project bundles. Prefer streaming/chunked approaches where practical.
- Make asynchronous operations cancellable and lifecycle-aware.
- Keep logging useful but free of credentials, private file contents, and unnecessary personal data.

## 5. Security and supply chain

- Do not commit secrets, signing keys, local.properties, credentials, or private environment values.
- Review dependency licenses, provenance, maintenance, transitive dependencies, and known vulnerabilities before adoption.
- Treat imported archives and model files as untrusted input. Defend against path traversal, decompression bombs, oversized assets, malformed metadata, and unsupported encodings.
- Use least-privilege Android permissions and scoped storage/document-provider APIs.
- Never disable security checks merely to make a build pass.

## 6. Collaboration and reporting

Every implementation report must distinguish:
- implemented code,
- tests executed and their exact results,
- build/CI evidence,
- physical-device tests actually performed,
- known limitations and unverified assumptions.

Do not claim device validation based only on CI. Do not claim a release artifact exists unless its artifact and provenance were verified.

## 7. Completion criteria

A change is ready for review only when its scope is clear, relevant tests pass, static checks/build pass where applicable, no unrelated files changed, and documentation/parity records are updated. A reviewable branch or PR is not permission to merge.
