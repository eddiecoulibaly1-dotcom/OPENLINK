# Batch 21 — CIDR immutability and Kotlin 2.1 readiness

Date: 2026-12-02

## Finding

The Kotlin 2.0.21 model CI emitted a warning that CidrRange was a data class with a private primary constructor. The generated public copy() method could expose that constructor and allow callers to construct an invalid CIDR object. Kotlin reports that this becomes an error in Kotlin 2.1.

## Change

- Converted CidrRange to a regular class with a private constructor.
- Copies network bytes on construction and keeps them private.
- Implements value equality/hashCode using normalized network bytes and prefix length.
- Preserves the existing IPv4, IPv6 and IPv4-mapped IPv6 byte parser.
- Added five JUnit regression tests: IPv4 containment, IPv6 containment, IPv4-mapped IPv6 family preservation, normalized value equality and invalid-prefix rejection.
- Extended verify_source.sh to require the new test and the private-constructor class declaration.

## Validation

The Android Gradle CI on the prior scaffold commit was still in progress when this batch was prepared. The next Android build must verify the JUnit tests and ensure the Kotlin 2.1 deprecation warning is gone. No local Android SDK/Gradle build is claimed.
