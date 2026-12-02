# UIDT Batch 30 — shared WorkManager/UIDT destination serialization

Date: 2026-12-02 UTC  
Branch: \`import/full-p2-2-h\`

## Finding

WorkManager and the Android 14+ UIDT JobService both write the same URL-keyed destination under \`filesDir/openlink_downloads\`. Atomic final rename protects the completed file replacement, but without a common lease the two schedulers could race while reading/writing the same partial file, resume metadata, budget reservation and cache metadata.

The WorkManager scheduler also used \`ExistingWorkPolicy.REPLACE\`. AndroidX documents that REPLACE cancels and deletes existing unfinished work. A repeated same-URL request could therefore interrupt a running Worker.

## Changes

- Added \`DownloadDestinationLock\`, keyed by \`canonicalFile.path\`, with a process-wide reference-counted \`ReentrantLock\`.
- The Worker acquires the destination lease before reading validators, reserving daily budget, inspecting cache quota, downloading, updating metadata or evicting files.
- The UIDT runner acquires the same lease before its budget/cache/download lifecycle.
- \`DownloadEngine.download()\` also acquires the lock as a guard for direct callers. The lock is reentrant so the engine's inner lease is safe while Worker/UIDT hold the wider outer lease.
- A busy destination returns a retryable outcome; no second writer starts.
- A path canonicalization failure fails closed.
- The current manifest declares neither component with \`android:process\`; WorkManager and JobService therefore use the app's default process. This lock is process-local, not a cross-process file lock.
- Changed WorkManager unique work to \`APPEND_OR_REPLACE\`, which queues repeated same-URL requests rather than cancelling the active request.
- Added six JUnit tests and a seven-scenario standalone Kotlin runner.
- Added source-verifier invariants requiring the lock to precede metadata handling in both schedulers and prohibiting WorkManager REPLACE.
- Bumped app version to \`0.5.0-alpha.10\`, versionCode 14.

## Local validation

- Kotlin/JVM 1.9.0 compiled \`DownloadDestinationLock.kt\` and its standalone runner.
- \`DownloadDestinationLockTestRunner\`: **7/7 PASS**.
- GitHub Android JUnit, full model suite, source verifier and assembleDebug are pending the branch CI run.

## Boundaries

The lock coordinates current in-process Worker and UIDT execution. If the application later introduces a separate Android process for WorkManager or JobService, replace/extend this with an inter-process lock before enabling that process topology. Process death releases the in-memory lock; durable partial/resume metadata remains governed by the existing resume store.

No network is forced, no private host is accessed, and no portal/proxy protection is bypassed.

## Official references

- AndroidX ExistingWorkPolicy: https://developer.android.com/reference/androidx/work/ExistingWorkPolicy
- WorkManager unique work: https://developer.android.com/develop/background-work/background-tasks/persistent/how-to/manage-work
- UIDT lifecycle and interruption: https://developer.android.com/develop/background-work/background-tasks/uidt
