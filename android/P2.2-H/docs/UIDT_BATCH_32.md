# UIDT Batch 32 — WorkManager stub API parity

Date: 2026-12-02 UTC  
Parent: \`213dda9af95aede3caeab5aef9970e9c93d3c9ed\`

## CI finding

The Batch31 model run passed the combined model suite, persistent stores, pinned HTTP adapter and cache tests. The Worker stub compilation then failed because the minimal \`ExistingWorkPolicy\` stub declared only \`REPLACE\`, while the production app correctly uses \`APPEND_OR_REPLACE\` from the pinned WorkManager 2.12.0 dependency.

The preceding real Android Gradle build on Batch30 had already compiled and unit-tested the production app successfully. This failure was test-stub API drift, not an AndroidX API error.

## Fix

- Added \`APPEND_OR_REPLACE\` to \`scripts/android-stubs/androidx/work/Work.kt\`.
- Extended \`verify_source.sh\` to require the stub and assert the enum value is present.
- No production source or manifest changes.

## Validation

Fresh model and Android CI runs are triggered by this commit. The previous model run remains recorded as failed; it is not retroactively marked successful.
