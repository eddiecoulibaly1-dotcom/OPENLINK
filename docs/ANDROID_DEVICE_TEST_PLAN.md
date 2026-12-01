# OPENLINK RF Mobile — Physical-device test plan (P0.1 / P0.2)

Use a real Android 10+ phone only with networks the tester is authorized to use. Do not force roaming, attempt hidden/private networks, bypass captive portals, or change operator/network protections. Record screenshots only after removing personal identifiers.

## Preconditions
- Install the verified Debug APK from the release artifact. Allow Android's per-source install permission only if prompted, then revoke it if desired.
- Confirm app permissions: `ACCESS_NETWORK_STATE` and `INTERNET` (normal permission); no location/Wi-Fi scan permission.
- Keep automatic network selection and the user's normal security settings unchanged.
- HTTPS probe is optional and requires a confirmation dialog. The remote endpoint may receive the public IP and standard request metadata.

## P0.1 — installation and basic lifecycle
- [ ] APK installs without Play Store.
- [ ] App launches; diagnostic screen is readable and scrollable.
- [ ] Refresh button updates the network snapshot.
- [ ] Leave app / return: callback lifecycle is stable, no crash or duplicate callback.
- [ ] Android Internet panel opens; user can select a network and return to OPENLINK.
- [ ] App does not request location, Wi-Fi scan, or credentials.

## P0.2 — authorized network states
- [ ] When Android supplies bandwidth estimates, verify they are explicitly labeled as first-hop estimates, not a speed test; when absent/zero, OPENLINK shows unavailable instead of inventing values.
| Scenario | How to test safely | Expected |
|---|---|---|
| Offline | Disable Wi-Fi and mobile data through Android settings | NONE/offline advice; no probe auto-run |
| Authorized Wi-Fi, validated | Connect to home/authorized Wi-Fi | Wi-Fi, Android validated capability shown |
| Wi-Fi metered | Use Android's own metered-network setting if applicable | Metered/unknown warning; no automatic transfer |
| Cellular, non-roaming | Use normal SIM service | Cellular; roaming status is conservative; data policy warning if measured |
| Roaming | Only if roaming already occurs and user has verified plan/cost | Unknown/roaming caution; do not force roaming to test |
| Captive portal | Use a public hotspot whose terms permit use; login via Android system portal only | Unvalidated/redirect suspicion; no bypass |
| VPN | User's existing VPN, if available | VPN note; no automatic VPN disable |
| Network switch | Switch between authorized Wi-Fi and cellular in Android | Callback updates the displayed default network |

## Optional HTTPS reachability test
- [ ] Read and accept disclosure before each probe.
- [ ] On normal Internet, endpoint returns HTTP 204 and app reports only this test endpoint reachable.
- [ ] On a captive portal/redirect network, 3xx is reported as a redirect/portal suspicion, not followed.
- [ ] If endpoint blocked or timeout occurs, app reports endpoint failure without claiming the entire Internet is down.
- [ ] Verify no automatic repeated request and no data payload is sent.
- [ ] TLS certificate failures remain failures; no certificate/proxy bypass.

## Evidence and acceptance
Record: phone model (optional, no serial/IMEI), Android version, scenario, observed status/advice, probe result if consented, screenshot with personal details removed, tester/date.
Acceptance: all lifecycle checks pass, status matches Android settings, no crash, network selection remains user-controlled, HTTPS test classification matches expected, no unwanted traffic on launch. Any discrepancy is a defect; do not claim phone validation until evidence exists.
