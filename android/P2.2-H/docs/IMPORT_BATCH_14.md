# P2.2-H source import — Batch 14 (public DNS and system proxy safety)

Date: 2026-12-01 UTC

## Files imported

Nine exact archive files:
- `app/src/main/java/com/openlinkrf/mobile/CidrRange.kt`
- `app/src/main/java/com/openlinkrf/mobile/IanaSpecialRanges.kt`
- `app/src/main/java/com/openlinkrf/mobile/PublicDnsPolicy.kt`
- `app/src/main/java/com/openlinkrf/mobile/SystemProxyPolicy.kt`
- `scripts/PublicDnsPolicyTestRunner.kt`
- `scripts/SystemProxyPolicyTestRunner.kt`
- `scripts/run_public_dns_policy_tests.sh`
- `scripts/run_system_proxy_policy_tests.sh`
- `scripts/update_iana_special_ranges.py`

## Exact-source verification

Reference archive SHA-256: `87eafc420846308fadc11e1aa26c6a80f3ca60f13b1552948ecebcfc49de2f6a`.

All nine files were read back from GitHub and match exact archive Git blob hashes:

| File | Git blob SHA |
|---|---|
| CidrRange.kt | `69e4312aebff7255263529c2d7916b0be4cd96e4` |
| IanaSpecialRanges.kt | `7c728075999ed03e4605f721b6403c4881814d31` |
| PublicDnsPolicy.kt | `c9e9e3b798c4c099d41006161758617a540d3ce3` |
| SystemProxyPolicy.kt | `e267704a80752086c84a2b410a7df907730bf04c` |
| PublicDnsPolicyTestRunner.kt | `8b8a67bf195ca5161086eb600e2385e80027ab1b` |
| SystemProxyPolicyTestRunner.kt | `403c6146afa1856e199496f6f38b95c980e3e48e` |
| run_public_dns_policy_tests.sh (original) | `0a68cb52facc1a9ef8a9a52c866e5ac082759cf9` |
| run_system_proxy_policy_tests.sh | `0ed5daf9a0cab3125927bc146a7ca5b2e8434d8e` |
| update_iana_special_ranges.py | `8ccb0577321beff5f7e80f9521c6a9d5e10ed18b` |

The DNS test helper was patched to include the already-imported resume protocol/store dependencies, and the final helper read-back hash is `2d97535c87a200d7be4306950079ffa77f3c64f2`. It still cannot run on the partial import branch until `DownloadEngine.kt` is imported.

## Validation (local extracted archive)

- Public DNS/address policy runner: **25/25 PASS**.
- System proxy policy runner: **7/7 PASS**.
- IANA updater Python syntax: `py_compile` PASS; updater was not run/fetched and the registry snapshot was not regenerated.
- These are Kotlin/JVM/Python source checks, not Android Gradle or device tests.

## Safety behavior reviewed

- Strict hostname normalization; rejects localhost/local suffixes, malformed and scoped IPs.
- Only globally-routable address candidates allowed; special/reserved IPv4/IPv6 ranges blocked, including conservative IANA exceptions.
- Empty or mixed public/private DNS answer sets fail closed; resolver is injectable for deterministic tests.
- Direct pinned transport only when Android's proxy selector explicitly says DIRECT. HTTP/SOCKS/mixed/empty/exception/missing proxy routes fail closed; no proxy bypass.
- IANA snapshot remains a conservative deny-list. The updater is a developer maintenance script; it is not run in builds.

## Fresh official registry check

The official IANA IPv4 and IPv6 Special-Purpose Address Registries both still report **Last Updated 2025-10-09**, checked on 2026-12-01:
- IPv4: https://www.iana.org/assignments/iana-ipv4-special-registry
- IPv6: https://www.iana.org/assignments/iana-ipv6-special-registry

The current snapshot covers these registries conservatively; before release, run the updater with reviewed diff and security tests. It is not claimed to be automatically refreshed.

## Import count

Batch14 adds **9/113 archive files**, advancing the source ledger from 42 to **51/113 (45.1%)**, 62 remaining. The full Android Gradle project is still incomplete.
