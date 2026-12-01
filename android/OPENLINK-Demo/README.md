# OPENLINK RF Mobile — Diagnostic MVP 0.4.0

A minimal Android app that reports the state of the phone's **currently active default network** using public Android connectivity APIs.

## Requirements

- Android 10 (API 29) or newer
- Android SDK 35 to build
- JDK 17
- Gradle 8.9

## Build

From this directory:

```bash
gradle --no-daemon clean testDebugUnitTest assembleDebug
```

The debug APK is created at:

`app/build/outputs/apk/debug/app-debug.apk`

## What it reports

- Active transport: Wi-Fi, cellular, Ethernet or other
- Android's Internet capability and validated-network capability
- Metered / not-metered status, conservatively treating missing information as unknown/metered
- Cellular roaming status, conservatively showing unknown when Android does not confirm `NET_CAPABILITY_NOT_ROAMING`
- Android's estimated first-hop downstream/upstream bandwidth, displayed only as an estimate (not a real Internet speed test)
- Whether the active network is a VPN transport
- Contextual, conservative recommendations for offline state, captive portals/unvalidated Internet, metered or unknown networks, roaming uncertainty and VPN impact
- A consent dialog and optional HTTPS reachability check to `connectivitycheck.gstatic.com/generate_204` (8-second timeout; no payload upload; the endpoint can receive the device's public IP and ordinary request metadata; no speed test). Redirects are reported rather than followed, and TLS validation is not bypassed
- A user-mediated Android Internet settings panel to select networks; no automatic switching

The app registers a default-network callback while its Activity is started and unregisters it when stopped.

## Permissions and privacy

`ACCESS_NETWORK_STATE` is used for diagnostics. `INTERNET` is now declared solely for the optional user-confirmed HTTPS reachability test. No Wi-Fi scan/location permissions are requested. The HTTPS test is not run automatically; it sends one small GET to the documented test endpoint only after the user confirms. The remote endpoint may receive the public IP address and standard request metadata; OPENLINK sends no user content.

## Limitations

This is a diagnostic MVP, not a modem, signal amplifier, Wi-Fi credential manager, VPN, or free-Internet service. It cannot create Internet access or turn ambient radio signals into Internet. It only observes the network Android has already selected and made available to the device. It does not bypass captive portals, operator restrictions, proxy policy, or network access controls.

## Validation status

JUnit tests cover the network snapshot model, advice policy and HTTPS response classification. Version 0.1.0 and 0.2.0 builds were verified in GitHub Actions. Version 0.3.0 introduced the consented HTTPS probe. Version 0.4.0 adds Android's estimated first-hop bandwidth fields; these are not end-to-end measurements and are not used to infer speed or automatically switch networks. Fresh CI and device validation are required for this version. Physical-device install/state testing remains required.
