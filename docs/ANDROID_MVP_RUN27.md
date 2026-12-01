# Android MVP Run 27 — first-hop bandwidth estimate (0.4.0)

Date: 2026-12-01 (UTC)

## Scope

Added a cautious display of Android's estimated first-hop downstream/upstream bandwidth. This is not a speed test and is not used to choose a network, score it as faster, or schedule transfers.

## Changes

- `NetworkSnapshot` stores positive Android first-hop bandwidth estimates; zero/negative values become unavailable, and offline snapshots carry no estimate.
- `MainActivity` reads `NetworkCapabilities.getLinkDownstreamBandwidthKbps()` and `getLinkUpstreamBandwidthKbps()` from callback-provided capabilities.
- New `BandwidthEstimateFormatter` shows kbit/s or Mbit/s and explicitly states these are first-hop estimates, not Internet throughput measurements.
- Added five JUnit test cases for conversion, unknown values and labeling; one more snapshot test normalizes non-positive values.
- Bumped app version to 0.4.0 (versionCode 4).
- Updated README and physical-device test plan.

## Validation — completed

- 8/8 isolated assertions for bandwidth formatting and snapshot normalization passed using local Kotlin compiler. This is not Android/JUnit execution.
- Full extracted ProxySafe archive `verify_source.sh`: PASS; static checks, model runners, Worker stub compilation and MainActivity syntax parser all completed successfully.
- Model test counts reported in local verifier: 240 total cases (3 NetworkScore + 4 call advisor + 8 network diagnostic + 7 optimizer + 8 history + 19 hotspot catalog + 15 hotspot validation + 18 local cache + 28 download policy + 37 download engine + 25 public DNS + 7 system proxy + 7 cache quota + 30 daily budget + 12 resume protocol + 12 transfer scheduler).
- Additional repeat of individual test scripts later hit the execution time limit; no separate repeated aggregate pass is claimed.
- GitHub Actions Run 47 / ID 46718681055 completed SUCCESS for commit `9afe40f50cb94dd9adca5bd79cc05cd040bed5ff`. JDK17, SDK35/build-tools35, Gradle8.9, JUnit, `assembleDebug`, checksum and artifact upload all passed. Full-engine job was skipped because full P2.2-H project is still absent.
- Artifact ID: `15525552180`, name `OPENLINK-RF-Mobile-diagnostic-debug-apk`, expiry 2026-12-31T18:48:29Z.
- Artifact ZIP SHA-256: `a604f98c16bd0780133af04d4229eff5f4cb5df042fa171cbc8b4684d14836dd`.
- Extracted APK: 2,393,269 bytes. APK SHA-256: `7cef7ebcd1b1bd938bbd5a54a8a08c07d3c103b9244f9d60e9a37a5914d540d4`. Internal checksum matched the extracted APK. ZIP integrity of the APK passed.
- The APK and SHA file were copied to verified local paths `/mnt/data/OPENLINK_RF_Mobile_0.4.0.apk` and `/mnt/data/OPENLINK_RF_Mobile_0.4.0.apk.sha256`.

## Limitations

Android describes these as first-hop estimates. They may be absent, stale, or not representative of end-to-end Internet speed. OPENLINK does not infer dBm, signal bars, latency, throughput, or speed from them and does not automatically switch networks. No physical phone is available in this runtime.

## Acceptance / next

- [x] CI test/build/checksum/artifact success.
- [x] Artifact downloaded and checksum verified.
- [ ] Install and validate on real Android phone.
- [ ] Check display when estimate is available and when unavailable after real network changes.
- [ ] Keep HTTPS test opt-in; no background network traffic on app launch.
