# Import Batch 01 — TransferSchedulerPolicy (partial source)

Date: 2026-12-01

## Source provenance

The file was extracted from the verified local ProxySafe archive:

- Archive: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`
- SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`
- ZIP integrity: `unzip -t` passed
- Regular files in archive: 113

## Imported files in this branch

1. `android/P2.2-H/app/src/main/java/com/openlinkrf/mobile/TransferSchedulerPolicy.kt`
2. `scripts/TransferSchedulerPolicyTestRunner.kt`
3. `scripts/run_transfer_scheduler_policy_tests.sh`

The scheduler policy is pure Kotlin and chooses UIDT only when all required eligibility conditions are met (API 34+, long-running, user-initiated, app visible at scheduling, validated Internet, estimated size, no roaming, and data policy permits). WorkManager is used for short or fallback transfers. It does not schedule jobs or request network access itself.

## Validation

- The source policy and runner were copied from the archive into a disposable local extraction and run with Kotlin compiler 1.9.0: 12/12 assertions passed.
- Git blob SHA-1s of the imported policy and test runner match the archive source byte-for-byte (policy `1cd384e77130c051c8e49641a44fabd8e8209a6e`; runner `d31c4f253d5f3848e1c0ad5f068e2fe1f2510314`).
- The imported repo-root script was reproduced in a temporary local staging tree and executed against those exact archive sources: 12/12 assertions passed.
- The same three text files have now been committed into the staging branch using GitHub's text-file API.
- GitHub read-back verification passed for all three imported files. Verified blob SHAs: policy `1cd384e77130c051c8e49641a44fabd8e8209a6e`, runner `d31c4f253d5f3848e1c0ad5f068e2fe1f2510314`, script `d6a316c4a738fbd13da5b1324ff5a07460de47c2`.
- Batch commit: `cfbce40af1bfa58f13a2174f30f4c91476402a89`; status documentation follow-up commits are also on the staging branch. This is **only one partial source batch**, not the full 113-file import and not an Android project build.

## Blocker

The connector can commit UTF-8 text files but cannot upload the local ZIP/binary archive. The container cannot push to GitHub because outbound GitHub DNS/network access is blocked. Importing all remaining files through manually copied text content is not a viable reliable bulk transfer. Full import requires an archive upload route (GitHub Release asset, repository upload, or other authorized accessible file hosting) or direct Git push from a network-enabled workspace.

## Next

Continue small, dependency-aware source batches where possible; preserve the original archive checksum and avoid claiming the Android project is complete until all files, Gradle configuration and tree count are verified.
