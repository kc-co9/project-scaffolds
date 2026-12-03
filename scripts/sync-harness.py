#!/usr/bin/env python3
"""Sync shared Harness sources into self-contained archetypes, or check for drift."""

import argparse
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--check", action="store_true")
args = parser.parse_args()
failed = []
for root in sorted(ROOT.glob("*-archetype/src/main/resources/archetype-resources")):
    if root.parents[3].name.endswith("-single-module-archetype"):
        continue
    for source, target in [
        ("harness-runtime.py", "harness.py"),
        ("harness-contracts.py", "test-harness.py"),
        ("harness-guide.md", "../docs/references/HARNESS_GUIDE.md"),
    ]:
        expected = (ROOT / "scripts" / source).read_bytes()
        destination = root / "scripts" / target
        if args.check:
            if not destination.exists() or destination.read_bytes() != expected:
                failed.append(str(destination.relative_to(ROOT)))
        else:
            destination.write_bytes(expected)
if failed:
    parser.exit(
        1,
        "Harness drift; run python3 scripts/sync-harness.py:\n"
        + "\n".join(failed)
        + "\n",
    )
print("Shared Harness sources are synchronized")
