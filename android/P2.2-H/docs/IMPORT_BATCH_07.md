# P2.2-H source import — Batch 07

Date: 2026-12-01 (UTC)

## Files imported

Six files from the verified ProxySafe archive were added to `android/P2.2-H/`:

- `app/src/main/java/com/openlinkrf/mobile/HotspotCatalog.kt`
- `app/src/main/java/com/openlinkrf/mobile/HotspotValidationStore.kt`
- `scripts/HotspotCatalogTestRunner.kt`
- `scripts/HotspotValidationTestRunner.kt`
- `scripts/run_hotspot_catalog_tests.sh`
- `scripts/run_hotspot_validation_tests.sh`

All paths were checked absent before creation. The catalog and validation store are pure Kotlin models/local persistence; no scanning, association, credentials, network selection or connection attempts were added.

## Exact-source verification

Archive SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

All six GitHub read-back Git blob hashes match the exact original archive files:

| File | Git blob SHA |
|---|---|
| HotspotCatalog.kt | `21386ae0aae901c5b0d3bfbdc20a229ca4229929` |
| HotspotValidationStore.kt | `b123decab4dcc1a208006d9b5d621cd957a75392` |
| HotspotCatalogTestRunner.kt | `b6f4fba5529a8f83ee609f9534430a00077c6e1f` |
| HotspotValidationTestRunner.kt | `f54eea161898d2cc87d1dea13fbf5392da764475` |
| run_hotspot_catalog_tests.sh | `5d0782529a60aa896dbbcb54a5485ff6cd34569e` |
| run_hotspot_validation_tests.sh | `5f54b4ccb317a63223fd3a17c7b8304dd8e8ce1d` |

One runner was corrected after read-back to preserve the archive's age-test timestamp; the final blob now matches exactly.

## Validation performed locally against exact archive source

- Hotspot catalog runner: **19/19 PASS**
- Hotspot validation store runner: **15/15 PASS**
- Total: **34/34 standalone JVM checks PASS**

These are local Kotlin/JVM checks, not JUnit/Gradle or Android-device tests. The full Gradle project is still incomplete.

## Privacy and behavior

- Catalog entries are leads with evidence labels, not a live map or guaranteed/free coverage claims.
- The catalog includes official, reported, historical, federation, community and venue leads; these statuses must be verified before showing actionable recommendations.
- Validation records require a known lead ID, user-confirmed access authorization before a manual Internet test, valid timestamps, supported transport and bounded notes.
- Local validation store keeps at most 20 records and prunes observations after 30 days; it does not store SSID, IP address, MAC address or location.
- Manual cost validation is not proof of price unless the user records the source/note.
- No network is joined or probed by this module.

## Current research / regulatory notes

- Android's official ConnectivityManager guidance recommends observing the default network via NetworkCallback and using NetworkCapabilities; use the system's user-mediated network controls rather than forcing selection.
- Android Wi-Fi Suggestions are system-mediated and approval is required; the system makes the final connection choice. OPENLINK should only suggest networks whose access is authorized and for which any credential/profile is legitimately provided.
- Konnect Côte d'Ivoire's official hotspot page currently describes voucher-based access and asks users to find a hotspot and purchase a voucher. The page's distributor lookup did not return a location for the current query; no nearest hotspot is confirmed by this cycle.
- AKWABA/CipherMatch deployment is reported in a September 2026 post (65 physical locations at that point), but this is not an independent live coverage verification.
- ARTCI's March 19, 2026 communiqué warns that redistributing/reselling a private or cybercafé subscription to the public is prohibited without the applicable licence/authorization. OPENLINK must not facilitate “Internet araignée” redistribution.

Official/research links:
- https://developer.android.com/develop/connectivity/network-ops/reading-network-state
- https://developer.android.com/develop/connectivity/wifi/wifi-suggest
- https://africa.konnect.com/fr-CI/hotspot-wifi
- https://artci.ci/communique-3/
- https://ciphermatch.app/places

## Import count and next batch

Batch 07 adds 6 files. Verified source import is now **29/113 files (25.7%)**; 84 files remain. The complete Android Gradle project and full-engine CI are still blocked by the binary upload/direct-push limitation.

Next: import the next cohesive transfer/cache model group; inspect privacy and resume semantics before integrating any worker/HTTP implementation. Keep the catalog stale-data warning visible and avoid implying a hotspot is active, free, or authorized until the user's own verification is recorded.
