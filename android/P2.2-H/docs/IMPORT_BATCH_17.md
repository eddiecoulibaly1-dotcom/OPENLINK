# P2.2-H source import — Batch 17 (model test launcher)

Date: 2026-12-01 UTC

## Files imported

Exact archive file:
- `scripts/run_all_model_tests.sh`

Original ZIP SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

Git blob SHA verified against the original archive: `a12a85e2814702d12b8306d59d370d434d44b5e2`.

## Validation

The launcher compiles the imported pure Kotlin policy/model sources and 16 deterministic runners into one JVM jar, then executes each runner. It was run locally against the extracted archive with the Batch 10 cache regression patch applied: **222 Kotlin/JVM checks PASS**. The combined count includes 19 local-cache cases, not the archive's unpatched 18.

The launcher is now available on the import branch. Batch 18 adds a pinned Kotlin/JDK CI workflow to run it plus separate persistent-store, adapter and worker-stub tests.

## Import ledger

Batch 16 path presence: 56/113. Batch 17 adds one exact archive file: **57/113 (50.4%) path presence**; **54/113 byte-exact archive files**; three sources (LocalContentCache.kt, its test runner and the guarded OkHttp adapter) are documented as modified. 56 archive files remain exact-import candidates, and 56 files are not yet present by path.
