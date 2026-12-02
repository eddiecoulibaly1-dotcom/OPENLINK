# Batch 22 — Nullable OkHttp response body compatibility

Date: 2026-12-02

## Failure found in the first Android Gradle build

The first real Android Gradle build reached Kotlin compilation and failed at OkHttpPinnedDownloadHttpClient.kt because OkHttp 4.12 exposes Response.body as nullable. The earlier minimal compile stub incorrectly modeled it as non-null, so the stub compile had hidden the mismatch.

## Correction

- The adapter now uses response.body?.byteStream() for HTTP 200/206 and leaves the body null when the library supplies no body.
- Both compile and test stubs now model Response.body as nullable, matching OkHttp's API.
- The pinned-client runner adds an explicit successful-status/absent-body scenario. DownloadEngine already rejects a missing body safely and does not treat it as a completed download.

## Validation

- Re-run the model/adapter workflow after this change.
- Re-run the Android Gradle testDebugUnitTest and assembleDebug workflow after this change.
- The previous Android build failure was a compile-time nullability mismatch; no APK was produced by that run.
