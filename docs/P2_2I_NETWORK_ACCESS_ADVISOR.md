# P2.2-I — Network Access Advisor

Date: 2026-12-01

## Scope

Pure Kotlin advisory policy combines Android connectivity facts and user data preferences into a safe transfer decision. It does not request networks, auto-connect, switch the device default network, scan repeatedly, or bypass captive portals.

## Decision precedence

1. No active network → user opens Android network settings.
2. Restricted network → defer.
3. Captive portal → user signs in/accepts; no automatic browser or credential action.
4. No Internet capability → treat as local-only.
5. Internet not validated → allow only a user-consented lightweight diagnostic.
6. Wi-Fi-only preference and transport is not Wi-Fi → defer.
7. Roaming → defer by default.
8. Metered network without explicit permission → defer.
9. Data Saver on a metered network → defer.
10. Otherwise → download policy may allow transfer, still subject to authorization and downloader limits.

Wi-Fi is not automatically unmetered. Android's validated capability is an OS signal, not a guarantee that every host/site is reachable.

## Files

- src/main/kotlin/com/openlinkrf/mobile/NetworkAccessAdvisor.kt
- scripts/NetworkAccessAdvisorTestRunner.kt
- scripts/run_network_access_advisor_tests.sh
- .github/workflows/policy-model-ci.yml

## Verification

Standalone Kotlin runner covers 13 cases, including portal, restricted/local-only networks, unvalidated connectivity, roaming, metered Wi-Fi, Wi-Fi-only transport semantics, Data Saver and an invariant against auto-switch actions.

This model is not yet integrated into the full Android app UI because the repository currently holds documentation plus this standalone module. The prototype ZIP is not yet imported; a full Android Gradle build/APK and phone validation remain blocked.

## Official research

- Android connectivity state and NetworkCallback: https://developer.android.com/develop/connectivity/network-ops/reading-network-state
- Network capability/meteredness monitoring: https://developer.android.com/training/monitoring-device-state/connectivity-status-type
- Wi-Fi Suggestion and user-mediated provisioning: https://developer.android.com/develop/connectivity/wifi/wifi-infrastructure
- Wi-Fi scan limits/permissions: https://developer.android.com/develop/connectivity/wifi/wifi-scan
- Data Saver: https://developer.android.com/develop/connectivity/network-ops/data-saver
