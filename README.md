# OPENLINK RF Mobile

Application Android open-source d'analyse, d'optimisation et de gestion intelligente de la connectivité Internet mobile, sans équipement externe.

## Sécurité et faisabilité
OPENLINK ne crée pas Internet et ne convertit pas les ondes radio ambiantes en accès Internet. Il diagnostique et optimise les accès existants, légitimes et autorisés. Aucun contournement, accès non autorisé, interception ou décryptage.

## Prototype source (local archive; import GitHub pending)
- Diagnostics réseau Android et test HTTPS
- Découverte Wi-Fi soumise aux restrictions Android; suggestions système, pas de connexion forcée
- Optimisation de données, cache local et historique opt-in
- Téléchargements HTTPS limités, budget, DNS/IP strict, reprise HTTP
- WorkManager / UIDT scheduler policy model; UIDT integration not yet implemented
- Android 16 WorkManager fallback quota-risk awareness (P2.2-I)

## Validation (2026-12-01)
233 assertions of the combined model suite printed PASS, but the orchestration timed out before a final exit code. P2.2-I scheduler tests 15/15 PASS individually; Python invariants, worker stub compile and MainActivity parser PASS. No full Android build/APK/device test/real HTTPS transfer yet: runtime lacks Gradle, Android SDK and ADB.

The repository is initialized, but the complete 113-file source is **not yet imported**. See [import status](docs/IMPORT_STATUS.md).

## Import path for CI
Extract source to `android/P2.2-H/`. CI intentionally fails until `android/P2.2-H/settings.gradle.kts` exists; it then builds/tests from that root and uploads the debug APK artifact.

## Roadmap
- P0: import complete source tree and verify CI
- P0.1: reproducible APK + real Android device validation
- P0.2: authorized Wi-Fi, captive portal, cellular/metered/Data Saver/roaming tests
- P2.2-H/I: real JobScheduler UIDT integration, foreground notification and Android 16 quota-aware fallback
- P3: consent-based local-first content and transfers

See docs for research, backlog, feasibility and reports.


## Import progress (Run 28 — 2026-12-01)
The source archive is verified, but GitHub contains a **partial import only: 12 of 113 files** in `android/P2.2-H/` plus their runners/tests. Batch 03 imports the communication-path advisor and transparent network scoring heuristic. Exact Git blob hashes for all six Batch 03 source/test files match the original ZIP. See [Batch 03 report](docs/IMPORT_BATCH_03.md) and [current import status](docs/IMPORT_STATUS.md). The full engine remains non-buildable until the remaining source and root Gradle files are imported.


### Run 29 progress
Import has advanced to **16/113 files** (Batch 04 adds the pure HTTPS probe result classifier, standalone/JUnit tests and a staging-path runner). The classifier test harness passed 8/8 cases. The combined archive verifier printed all 240 model assertions but timed out before its final exit; Worker stub compilation and MainActivity parser were separately rerun and passed. Full engine remains incomplete and non-buildable.


### Run 30 progress
Import is now **19/113** files. Batch 05 adds a local diagnostic-history model and tests; 8/8 Kotlin model assertions pass. Export is schema-versioned and excludes SSID/IP/MAC/location/subscriber identifiers; retention 7 days, cap 50 records. Full Android engine remains incomplete/non-buildable.


### Run 31 progress — Batch 06

The partial import now contains **23/113 files**. Batch 06 adds the conservative `DataOptimizer` advice model, six JUnit cases, a standalone runner and script. Local source runner: **7/7 PASS**. Source and test blobs were read-back verified against the archive. This module recommends data-saving behavior only; it does not alter Android settings or initiate transfers. Full Gradle engine and physical-device validation remain pending.


### Run 31 — verified Run50 APK artifact

Downloaded and re-verified the Run50 artifact: ZIP digest `a33484af9430e844549b3d9c8e1764dc586c5444e268c348e2437d6fe446cd62`; extracted APK 2,393,269 bytes, internal checksum matches `1a9c0a5208ebb62c56b43c5722f676f81d7325f5416748a71a569c43011cc550`, APK archive integrity PASS. This remains diagnostic app version 0.4.0. No physical-device validation.


## Run 34 progress — P2.2-H import and test evidence

- Import ledger: 57/113 archive paths present (54 exact, 3 modified); see [Batch 16](android/P2.2-H/docs/IMPORT_BATCH_16.md), [Batch 17](android/P2.2-H/docs/IMPORT_BATCH_17.md), [Batch 18](android/P2.2-H/docs/IMPORT_BATCH_18.md), [Batch 19](android/P2.2-H/docs/IMPORT_BATCH_19.md).
- Local archive verifier PASS: 222 Kotlin/JVM model checks, Python invariants, WorkManager/transport stubs and MainActivity parser. Cache regression suite: 20/20 PASS.
- Branch CI workflow added, but push-run status cannot be verified through the connector. Full Gradle engine build and phone validation remain pending.


### Run 34 final verification note

- Branch import ledger: 57/113 source paths; 54 exact archive files, 3 modified files. Full tree census is unavailable through the connector.
- Local source verifier: PASS (222 Kotlin/JVM checks, Python invariants, worker/transport stub compile and MainActivity parser). Cache regression: 20/20 PASS.
- Branch model CI workflow added; YAML parses, but GitHub push-run status is not accessible here and remains unverified.
- Main and production/release settings remain untouched; no phone test.
