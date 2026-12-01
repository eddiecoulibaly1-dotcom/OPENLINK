#!/usr/bin/env python3
"""Fetch IANA IPv4/IPv6 special-purpose CSVs and regenerate the Kotlin snapshot.

Developer-only maintenance script; builds do not need network access. Review the diff,
run security regression tests, and check registry update dates before accepting.
"""
from __future__ import annotations
import csv
from datetime import date
from io import StringIO
from pathlib import Path
from urllib.request import Request, urlopen

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "app/src/main/java/com/openlinkrf/mobile/IanaSpecialRanges.kt"
REGISTRIES = {
    "IPv4": "https://www.iana.org/assignments/iana-ipv4-special-registry/iana-ipv4-special-registry-1.csv",
    "IPv6": "https://www.iana.org/assignments/iana-ipv6-special-registry/iana-ipv6-special-registry-1.csv",
}


def fetch(url: str) -> str:
    request = Request(url, headers={"User-Agent": "OPENLINK-RF-Mobile-IANA-Range-Updater/1.0"})
    with urlopen(request, timeout=25) as response:
        return response.read().decode("utf-8-sig")


def prefixes(csv_text: str) -> list[str]:
    reader = csv.DictReader(StringIO(csv_text))
    if not reader.fieldnames:
        raise ValueError("CSV has no header")
    block_col = next((name for name in reader.fieldnames if name.strip().lower() == "address block"), None)
    if block_col is None:
        raise ValueError(f"Address Block column missing: {reader.fieldnames}")
    found: set[str] = set()
    for row in reader:
        value = (row.get(block_col) or "").strip()
        for prefix in value.split(","):
            prefix = prefix.strip()
            if prefix:
                found.add(prefix)
    return sorted(found, key=lambda value: (0 if "." in value else 1, value))


def main() -> None:
    by_family = {family: prefixes(fetch(url)) for family, url in REGISTRIES.items()}
    all_ranges = by_family["IPv4"] + by_family["IPv6"] + ["3ffe::/16"]
    entries = "\n".join(f'        "{item}",' for item in all_ranges)
    source = '''package com.openlinkrf.mobile

import java.net.InetAddress

/**
 * Generated conservative deny-list from IANA IPv4/IPv6 Special-Purpose Address registries
 * (registry CSVs fetched by updater on @@DATE@@; IANA HTML page currently reports 2025-10-09).
 * All listed special-purpose prefixes are blocked, including globally-reachable exceptions,
 * because the download feature accepts arbitrary user URLs. Legacy 3ffe::/16 is also blocked.
 * Review the diff and run the security regression suite after regeneration.
 */
object IanaSpecialRanges {
    private val ranges = listOf(
@@@ENTRIES@@@
    ).map(CidrRange::parse)


    fun isSpecial(address: InetAddress): Boolean = ranges.any { it.contains(address) }
    fun snapshotRanges(): List<String> = ranges.map { it.display }
}
'''
    source = source.replace("@@DATE@@", date.today().isoformat()).replace("@@@ENTRIES@@@", entries)
    OUT.write_text(source, encoding="utf-8")
    print(f"Updated {OUT.relative_to(ROOT)}: {len(by_family['IPv4'])} IPv4 and {len(by_family['IPv6'])} IPv6 prefixes plus legacy 3ffe::/16")


if __name__ == "__main__":
    main()
