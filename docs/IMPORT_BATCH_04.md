# P2.2-H source import — Batch 04

Date: 2026-12-01 UTC

## Files

- `NetworkDiagnostic.kt`: pure result classifier for an opt-in HTTPS connectivity check; it distinguishes validated expected 204 responses, portal suspicion, partial/unexpected response, no internet and no network.
- `NetworkDiagnosticTestRunner.kt`: eight standalone assertions (copied from archive).
- `NetworkDiagnosticTest.kt`: JUnit unit tests from archive.
- `run_network_diagnostic_tests.sh`: staging-branch runner adapted to the `android/P2.2-H/` layout.

## Validation

- Kotlin/JVM runner compiled and executed against original extracted source: 8/8 PASS.
- Original source, runner and JUnit test Git blob hashes will be verified after GitHub read-back.
- The standalone runner is a pure classifier test; it does not perform live HTTP or measure network throughput.

## Safety / accuracy

A 204 response means only that the configured HTTPS check endpoint responded as expected. This classifier does not infer packet loss, throughput, or general Internet availability from a single endpoint. The actual probe remains opt-in and uses the diagnostic MVP's fixed endpoint policy.
