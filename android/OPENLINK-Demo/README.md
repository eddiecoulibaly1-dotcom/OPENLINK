# OPENLINK RF Mobile — Diagnostic MVP 0.2.0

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
- Whether the active network is a VPN transport
- Contextual, conservative recommendations for offline state, captive portals/unvalidated Internet, metered or unknown networks, roaming uncertainty and VPN impact
- A user-mediated Android Internet settings panel to select networks; no automatic switching

The app registers a default-network callback while its Activity is started and unregisters it when stopped.

## Permissions and privacy

Only `ACCESS_NETWORK_STATE` is requested. This diagnostic-only build does not request Wi-Fi scan/location permissions and does not make network requests, so it does not request `INTERNET`.

## Limitations

This is a diagnostic MVP, not a modem, signal amplifier, Wi-Fi credential manager, VPN, or free-Internet service. It cannot create Internet access or turn ambient radio signals into Internet. It only observes the network Android has already selected and made available to the device. It does not bypass captive portals, operator restrictions, proxy policy, or network access controls.

## Validation status

JUnit tests cover the network snapshot model and the recommendation policy. Version 0.1.0 had a verified Debug build (Run 23); version 0.2.0 adds advice/tests and must pass a fresh CI build before its APK is considered delivered. A physical-device install/state test is still required.
