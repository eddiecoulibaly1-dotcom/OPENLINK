# Android MVP Run 27 — first-hop bandwidth estimate (0.4.0)

Date: 2026-12-01 (UTC)

## Scope

Added a cautious display of Android's estimated first-hop downstream/upstream bandwidth. This is not a speed test and is not used to choose a network, score it as faster, or schedule transfers.

## Changes

- `NetworkSnapshot` stores positive Android first-hop bandwidth estimates; zero/negative values become unavailable, and offline snapshots carry no estimate.
- `MainActivity` reads `NetworkCapabilities.getLinkDownstreamBandwidthKbps()` and `getLinkUpstreamBandwidthKbps()` from the callback-provided capabilities object.
- New `BandwidthEstimateFormatter` shows kbit/s or Mbit/s and explicitly states that these are first-hop estimates, not Internet throughput measurements.
- Added five JUnit test cases for conversion, unknown values and labeling; one more snapshot test normalizes non-positive values.
- Bumped app version to 0.4.0 (versionCode 4).
- Updated README and physical-device test plan.

## Local validation

- 8/8 isolated assertions for bandwidth formatting and snapshot normalization passed using local Kotlin compiler. This is not Android/JUnit execution.
- Full extracted ProxySafe archive `verify_source.sh`: PASS; static checks, model runners, Worker stub compilation and MainActivity syntax parser all completed successfully.
- Model runner cases reported passing: 240 (see exact counts in console for this cycle).
- Re-running additional individual scripts after the source verifier was interrupted by the container execution time limit. This does not invalidate the completed verifier run but no separate repeated aggregate pass is claimed.
- Android CI for commit `9afe40f50cb94dd9adca5bd79cc05cd040bed5ff` is queued/in progress (run 47, ID 46718681055) at report creation. Do not claim a fresh APK until this run completes successfully.

## Limitations

Android documents these values as estimates of first-hop transport bandwidth. They may be stale, absent, or not representative of end-to-end Internet speed. OPENLINK does not infer radio dBm, signal bars, throughput, latency, or Internet speed from them. No physical phone is available in this runtime.

## Acceptance

- CI must pass tests + assembleDebug + checksum + artifact upload.
- On-device screen must display estimates when supplied by Android, and unavailable otherwise.
- User test must confirm the label does not mislead and values are updated after network changes.
