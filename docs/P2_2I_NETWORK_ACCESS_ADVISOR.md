# P2.2-I — Network Access Advisor

Date: 2026-12-01

## Scope

Added a pure Kotlin advisory policy that combines Android connectivity facts and user data preferences into a safe transfer decision. It does not request networks, auto-connect, switch the device default network, scan repeatedly, or bypass a captive portal.

## Decision precedence

1. No active network → user opens Android network settings.
2. Restricted network → defer.
3. Captive portal → ask user to sign in/accept; no automatic browser or credential action.
4. No Internet capability → treat as local-only.
5. Internet not validated → allow only a user-consented lightweight diagnostic.
6. Roaming → defer by default.
7. Metered network with Wi-Fi-only preference or no explicit metered permission → defer and suggest finding an authorized unmetered access.
8. Data Saver on metered network → defer.
9. Otherwise → download policy may allow transfer, still subject to authorization and the download engine's limits.

Wi-Fi is not automatically considered unmetered. Android's validated capability is an OS signal, not a guarantee that every host/site is reachable.

## Files

- src/main/kotlin/com/openlinkrf/mobile/NetworkAccessAdvisor.kt
- scripts/NetworkAccessAdvisorTestRunner.kt
- scripts/run_network_access_advisor_tests.sh
- .github/workflows/policy-model-ci.yml

## Verification

Local standalone Kotlin compiler used. The runner covers 13 cases, including portal, restricted/local-only networks, unvalidated connectivity, roaming, metered Wi-Fi, Data Saver and an invariant against auto-switch actions.

This model is not yet integrated into the full Android app because the repository currently holds documentation only. The prototype ZIP is not yet imported; a full Android Gradle build/APK and phone validation remain blocked.

## Official research

- Android connectivity state and NetworkCallback: https://developer.android.com/develop/connectivity/network-ops/reading-network-state
- Network capability / meteredness monitoring: https://developer.android.com/training/monitoring-device-state/connectivity-status-type
- Wi-Fi suggestion and user-mediated provisioning: https://developer.android.com/develop/connectivity/wifi/wifi-infrastructure
- Wi-Fi scan limits and permissions: https://developer.android.com/develop/connectivity/wifi/wifi-scan
- Data Saver guidance: https://developer.android.com/develop/connectivity/network-ops/data-saver
