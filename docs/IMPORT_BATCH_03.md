# P2.2-H source import — Batch 03

Date: 2026-12-01 (UTC)

## Contents

Six source/test files added to the staging branch:

- `CallConnectivityAdvisor.kt` — explicit distinction between app-to-app VoIP (requires validated Internet), ordinary phone-number calls (carrier voice service), and no path; no claims of free GSM calls.
- `CallConnectivityAdvisorTestRunner.kt` — four standalone JVM assertions.
- `NetworkScore.kt` — transparent heuristic using Android-reported validation, metering, Wi-Fi, and first-hop bandwidth estimates; explicitly not an end-to-end speed test.
- `NetworkScoreTestRunner.kt` — three standalone JVM assertions.
- Two JUnit source test files for the same policies.

## Validation

- Standalone runners compiled and executed against the original extracted archive sources using Kotlin/JVM.
- Source blob hashes were checked against the original archive after importing.
- Standalone assertions: 4 communication-advisor + 3 network-score cases, expected 7/7 PASS.
- These tests are not Android instrumentation and do not validate real phone behavior.

## Source archive

ProxySafe archive SHA-256:
`87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`

## Safety/factual limits

The advisor does not place calls. It never claims that app-to-app VoIP works without validated Internet, nor that ordinary carrier calls are free. Network scoring is a conservative heuristic, not a speed guarantee or automatic network selection.
