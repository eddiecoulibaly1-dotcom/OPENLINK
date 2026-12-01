# Import Batch 02 — DownloadPolicy (partial source)

Date: 2026-12-01

## Source provenance
- Archive: `OPENLINK_RF_Mobile_P2_2_H_UIDT_Policy_ProxySafe.zip`
- SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`
- 113 files; ZIP integrity verified.

## Imported files
1. `android/P2.2-H/app/src/main/java/com/openlinkrf/mobile/DownloadPolicy.kt`
2. `scripts/DownloadPolicyTestRunner.kt`
3. `scripts/run_download_policy_tests.sh`

## Read-back / exact source checks
- `DownloadPolicy.kt` Git blob SHA-1 `a73b1aaa2012f4edd1d35c3cea4c0b1509b2e2d6` matches the original archive byte-for-byte.
- `DownloadPolicyTestRunner.kt` Git blob SHA-1 `bb3b9505393f3d27e6d017dd2446ad1e5f244870` matches the original archive byte-for-byte. A first transfer had a semantically equivalent but non-exact string interpolation; it was corrected to preserve exact source.
- Repo-root test script was reproduced in a temporary local staging tree and run against the original exact policy/runner sources: **28/28 assertions passed**.
- Files were read back from GitHub and SHA values verified.

## Policy coverage
- Validated network required; offline or unvalidated deferred.
- Wi-Fi-only / metered permission and Data Saver are enforced.
- Roaming blocked by default.
- Unknown/invalid sizes, item caps and daily budget overrun fail/defer safely.
- Battery/storage low defer.
- ETag and Last-Modified request validators; HTTP 304 cache reuse only when cache exists.

This is a pure policy layer; it does not perform downloads or alter Android's network selection.

## Import limitation
This is another partial text batch. It does not make `android/P2.2-H/` a complete Gradle project or import the full 113-file archive. Full transfer still requires a supported binary/archive upload or direct Git push from a network-enabled environment.
