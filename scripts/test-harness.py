#!/usr/bin/env python3
"""Exercise generated Harness positive/negative contracts without Maven or external services."""

import importlib.util
import json
from pathlib import Path
import shutil
import sys
import tempfile
import unittest

source = Path(sys.argv.pop(1)).resolve()
spec = importlib.util.spec_from_file_location(
    "generated_harness", source / "scripts/harness.py"
)
harness = importlib.util.module_from_spec(spec)
spec.loader.exec_module(harness)


class HarnessContracts(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.root = Path(self.tmp.name) / "project"
        shutil.copytree(
            source,
            self.root,
            ignore=shutil.ignore_patterns("target", ".harness", "__pycache__"),
        )
        harness.ROOT = self.root

    def tearDown(self):
        self.tmp.cleanup()

    def test_module_guides_and_links_are_valid(self):
        harness.drift()

    def test_missing_module_guide_is_rejected(self):
        guide = next(p for p in self.root.rglob("AGENTS.md") if p.parent != self.root)
        guide.unlink()
        with self.assertRaisesRegex(ValueError, "Missing module guide"):
            harness.drift()

    def test_broken_link_is_rejected(self):
        with (self.root / "README.md").open("a") as output:
            output.write("\n[missing](missing.md)\n")
        with self.assertRaisesRegex(ValueError, "Broken local link"):
            harness.drift()

    def test_content_change_marks_evidence_stale(self):
        harness.save(
            "full",
            {"status": "passed", "fingerprint": harness.fingerprint(), "stable": True},
        )
        self.assertTrue(harness.report()["verifications"][0]["fresh"])
        with (self.root / "README.md").open("a") as output:
            output.write("\nChanged\n")
        self.assertFalse(harness.report()["verifications"][0]["fresh"])

    def test_ignored_output_does_not_change_fingerprint(self):
        original = harness.fingerprint()
        output = self.root / "target/out.txt"
        output.parent.mkdir()
        output.write_text("build output")
        self.assertEqual(original, harness.fingerprint())

    def test_reports_require_executed_tests_and_reject_failures_and_skips(self):
        with self.assertRaisesRegex(ValueError, "No executed"):
            harness.reports()
        path = self.root / "target/surefire-reports/TEST-example.xml"
        path.parent.mkdir(parents=True)
        path.write_text('<testsuite tests="1" failures="0" errors="0" skipped="0"/>')
        self.assertEqual(1, harness.reports())
        for attribute in ["failures", "errors", "skipped"]:
            path.write_text('<testsuite tests="1" ' + attribute + '="1"/>')
            with self.assertRaisesRegex(ValueError, "Failed or skipped"):
                harness.reports()


if __name__ == "__main__":
    unittest.main()
