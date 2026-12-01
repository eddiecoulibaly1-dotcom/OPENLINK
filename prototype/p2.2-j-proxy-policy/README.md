# P2.2-J — System proxy safety policy

This small, standalone Kotlin/JVM module isolates the downloader's system-proxy guard so it can be reviewed and tested before the full Android source archive is imported.

## Rule

OPENLINK may use its DNS-pinned direct transport only when the platform `ProxySelector` explicitly returns `Proxy.NO_PROXY` for the exact HTTPS request URI. HTTP/SOCKS proxy routes, mixed routes, empty route lists, a missing selector, and selector exceptions all fail closed.

A configured proxy can be legitimate and required by an operator, organization, school, VPN, or user. This module does not bypass it and does not attempt proxy transport; it defers the download with a clear reason. A future proxy-aware transport must preserve host verification, TLS/SNI, DNS safety, and policy enforcement before it is enabled.

## Verify

Requires JDK 17 and Gradle 8.9:

```bash
gradle -p prototype/p2.2-j-proxy-policy clean verifyProxyPolicy
```

The standalone suite checks missing selector, explicit DIRECT, HTTP proxy, SOCKS proxy, mixed routes, empty routes, selector exceptions, and exact URI forwarding.

## Scope

This is a pure JVM policy model, not Android integration. It does not switch networks, change system proxy settings, create Internet access, or prove device-level behavior. The complete Android app build and real-device tests remain gated on importing the full P2.2-H source and obtaining an Android SDK/device test environment.
