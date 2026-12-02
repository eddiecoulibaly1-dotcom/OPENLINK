# OPENLINK RF Mobile — UIDT Batch 29: duplicate-schedule protection

Date: 2026-12-02 (UTC)

## Finding

Android's official JobScheduler.schedule(JobInfo) contract states that scheduling a job with an ID that is already running stops the running job and replaces it. The previous OPENLINK UIDT ID included both URL and maximum byte cap. A second confirmation for the same URL with a changed cap could therefore produce a different job ID, while identical requests could replace the same running job. The same URL is also the download/cache identity, so overlapping jobs are unsafe.

Official reference: https://developer.android.com/reference/android/app/job/JobScheduler

## Change

- Added a pure UidtScheduleConflictPolicy and seven JUnit/model cases.
- New job IDs are stable per URL, independent of size or metered consent.
- Before scheduling, OPENLINK enumerates JobScheduler.allPendingJobs, which includes currently started jobs, and looks for an existing OPENLINK UIDT job for the same URL.
- An identical request reuses the existing job ID and reports that no duplicate was created.
- A request with changed cap or metered consent preserves the active job's original settings and does not enqueue a second transfer.
- An unrelated job ID collision fails closed; it is never replaced.
- If the scheduler's existing-job query fails, the UI does not fall back to WorkManager, avoiding a concurrent transfer to the same URL-keyed file.
- The UI distinguishes an already-active transfer from a newly scheduled one.
- The status refresh uses allPendingJobs so executing jobs are included.

## Validation

- Local Kotlin/JVM runner: 7/7 PASS.
- The combined model suite now includes the new policy runner.
- The source verifier checks that conflict inspection occurs before jobScheduler.schedule(info).
- Android JUnit and full Gradle build are triggered by the branch update; results are recorded only after the CI runs complete.

## Safety

No permissions, routing, proxy, DNS, TLS, network selection, transfer size cap, roaming policy, or data budget were weakened. No duplicate or conflicting request is allowed to replace a running UIDT transfer.
