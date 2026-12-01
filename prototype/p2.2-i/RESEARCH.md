# P2.2-I — Android 16 long-running WorkManager quota awareness

Date: 2026-12-01

Official Android documentation notes that Android 16 can apply job runtime quotas to jobs executing concurrently with foreground services, including long-running WorkManager/JobScheduler work. User-initiated data transfer jobs (UIDT) are exempt from ordinary job quotas. UIDT has no Jetpack abstraction currently; it requires JobScheduler/JobService integration and careful state persistence.

## Policy
- Long WorkManager fallbacks indicate a foreground notification requirement.
- API 36+ long WorkManager fallbacks include a job-quota risk flag and explanatory reason.
- UIDT recommended only for API 34+, long, user-initiated transfers scheduled while app is visible and with positive byte estimate.
- Short WorkManager transfers do not require the long-transfer foreground notification flag in this pure policy model.

## Validation
3 added assertions for API 35/36. Existing tests cover validated Internet, metered policy, Data Saver, roaming, and transfer estimate. This is a model only; real UIDT JobService and Android/device validation are pending.

## Official references
- https://developer.android.com/develop/background-work/background-tasks/uidt
- https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/long-running
- https://developer.android.com/about/versions/16/behavior-changes-all
