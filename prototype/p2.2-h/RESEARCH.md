# P2.2-H — Scheduler policy for user-initiated transfers

Date: 2026-12-01

## Research and design notes
- Android UIDT is intended for long, explicitly user-started transfers on Android 14/API 34+, scheduled while the app is visible and with a notification and payload estimate.
- WorkManager remains the default for shorter interruptible transfers.
- ConnectivityManager/NetworkCallback are supported for observing the default network; validated Internet, meteredness and bandwidth are distinct signals.
- Wi-Fi scanning is throttled and depends on permissions/device state.
- Third-party apps cannot silently manage Wi-Fi; user-mediated Wi-Fi suggestions/specifiers are the supported route.

## Implementation
Pure Kotlin scheduler decision model. Safety gates: positive estimated size, validated Internet, roaming blocked, Wi-Fi-only/metered policy, Data Saver. UIDT selected only for API 34+, long-running, user initiated, app visible. Otherwise WorkManager or defer. 12 standalone tests.

## Validation status
Source-level checks passed. Android build/APK and device testing remain unverified. Full aggregate model runner exceeded available runtime; individual checks previously reported pass in the prior prototype run, but this cycle's aggregate execution was terminated/time-limited.

## Limitation
Decision model only; it does not call UIDT/JobScheduler APIs or modify the WorkManager implementation. Integrate after Android SDK build and notification/cancel/resume lifecycle tests are available.
