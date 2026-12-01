# Android technology research — Run 27

Date: 2026-12-01

## Official documentation rechecked

- `NetworkCapabilities.getLinkDownstreamBandwidthKbps()` and `getLinkUpstreamBandwidthKbps()` return **estimated first-hop transport bandwidth**, not end-to-end throughput: https://developer.android.com/reference/android/net/NetworkCapabilities
- `getSignalStrength()` is described as bearer-specific; the public API does not establish a universal dBm unit for all transports. OPENLINK therefore does not label its raw value as dBm or build signal bars from it.
- Android 14+ User-Initiated Data Transfer (UIDT) jobs are designed for long, user-started transfers; scheduling must occur while the app is visible (or in an allowed state), estimated payload size should be provided, and an ongoing notification is required. Short, interruptible transfers should continue to use WorkManager. Official guidance: https://developer.android.com/develop/background-work/background-tasks/uidt
- Android 16 adjusts JobScheduler quotas, including jobs started in top/visible state and jobs concurrent with foreground services; WorkManager/JobScheduler jobs can be affected. This strengthens the decision to prefer UIDT for eligible long user-started transfers and WorkManager for short, interruptible transfers, with persistent retry and explicit stop-reason logging: https://developer.android.com/about/versions/16/behavior-changes-all

## Run 27 implementation decision

- Added only the two bandwidth estimates to the diagnostic snapshot/UI.
- Values are labeled “first-hop estimate”; absent or non-positive values are shown unavailable.
- These estimates are not used for network ranking, automatic switching, download scheduling, speed claims, or radio dBm inference.
- No additional permission, Wi-Fi scan, location, or background traffic was introduced.

## UIDT implementation status

The imported `TransferSchedulerPolicy` is pure policy only; it is not Android JobScheduler integration. Future implementation must separately satisfy UIDT permission, JobService, notification, user-visible scheduling, estimated payload, cancellation/retry/stop reasons and Android version constraints. It must not start arbitrary background transfers or force network selection.

## Next technical priorities

1. Real-phone validation of diagnostic values and callback lifecycle.
2. Add explicit Data Saver / metered policy visibility only where public Android APIs expose it without requiring privileged permissions; preserve unknown states.
3. Add a consented, bounded HTTPS diagnostic with endpoint failure semantics already present; do not turn it into a speed test until privacy, size, rate-limit and consent design is reviewed.
4. Full P2.2-H import and Android build remains the prerequisite to integration of download engine, cache and UIDT/WorkManager scheduler.
