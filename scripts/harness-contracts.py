#!/usr/bin/env python3
"""Exercise generated Harness positive/negative contracts without Maven or external services."""

import importlib.util
import json
from pathlib import Path
import shutil
import sys
import tempfile
import unittest
from unittest.mock import patch

source = Path(__file__).resolve().parents[1]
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
            ignore=shutil.ignore_patterns(*harness.EXCLUDED),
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

    def test_generated_and_dependency_documents_are_excluded(self):
        original = harness.fingerprint()
        for directory in [
            "admin-web/node_modules/dependency",
            "admin-web/dist",
            "logs",
        ]:
            path = self.root / directory / "README.md"
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text("[missing](missing.md)\n")
        harness.drift()
        self.assertEqual(original, harness.fingerprint())
        own = self.root / "admin-web/docs/README.md"
        own.parent.mkdir(parents=True)
        own.write_text("[missing](missing.md)\n")
        with self.assertRaisesRegex(ValueError, "Broken local link"):
            harness.drift()

    def test_only_root_pi_loop_state_is_excluded(self):
        original = harness.fingerprint()
        state = self.root / ".pi/loops/state.json"
        state.parent.mkdir(parents=True, exist_ok=True)
        state.write_text('{"fires":1}')
        self.assertEqual(original, harness.fingerprint())
        config = self.root / ".pi/settings.json"
        config.write_text('{"setting":1}')
        self.assertNotEqual(original, harness.fingerprint())
        original = harness.fingerprint()
        nested = self.root / "module/.pi/loops/state.json"
        nested.parent.mkdir(parents=True)
        nested.write_text('{"fires":1}')
        self.assertNotEqual(original, harness.fingerprint())

    def test_module_results_do_not_overwrite_and_history_is_preserved(self):
        for module in ["first", "second"]:
            for attempt in ["one", "two"]:
                harness.save(
                    "module",
                    {
                        "mode": "module",
                        "module": module,
                        "runId": module + attempt,
                        "status": "passed",
                        "fingerprint": harness.fingerprint(),
                        "stable": True,
                    },
                )
        self.assertEqual(2, len(harness.report()["verifications"]))
        self.assertEqual(
            4, len(list((self.root / ".harness/runs").glob("*/result.json")))
        )

    def test_old_reports_do_not_count_as_current_tests(self):
        path = self.root / "target/surefire-reports/TEST-old.xml"
        path.parent.mkdir(parents=True)
        path.write_text('<testsuite tests="1"/>')
        before = harness.report_snapshot()
        with self.assertRaisesRegex(ValueError, "No executed"):
            harness.reports(before)
        self.assertEqual(0, harness.reports(before, require_tests=False))
        path.write_text('<testsuite tests="2"/>')
        self.assertEqual(2, harness.reports(before))

    def test_freshness_does_not_turn_failure_into_success(self):
        harness.save(
            "full",
            {
                "mode": "full",
                "status": "failed",
                "fingerprint": harness.fingerprint(),
                "stable": True,
            },
        )
        item = harness.report()["verifications"][0]
        self.assertTrue(item["fresh"])
        self.assertEqual("failed", item["status"])

    def test_run_records_command_exit_code_and_log(self):
        harness.CURRENT = {
            "mode": "self-test",
            "runId": "test-run",
            "commands": [],
            "logPath": ".harness/runs/test-run/output.log",
        }
        harness.checkpoint()
        try:
            harness.run(
                [sys.executable, "-c", 'print("recorded output"); raise SystemExit(7)']
            )
        except harness.subprocess.CalledProcessError:
            pass
        else:
            self.fail("Expected command failure")
        finally:
            result = harness.CURRENT
            harness.CURRENT = None
        self.assertEqual(7, result["commands"][0]["exitCode"])
        self.assertIn("recorded output", (self.root / result["logPath"]).read_text())

    def test_interruption_saves_incomplete_result_and_releases_lock(self):
        previous_term = harness.signal.getsignal(harness.signal.SIGTERM)
        previous_int = harness.signal.getsignal(harness.signal.SIGINT)
        try:
            with (
                patch.object(sys, "argv", ["harness.py", "quick"]),
                patch.object(
                    harness, "run", side_effect=KeyboardInterrupt("test interruption")
                ),
            ):
                with self.assertRaises(SystemExit) as stopped:
                    harness.main()
            self.assertEqual(130, stopped.exception.code)
        finally:
            harness.signal.signal(harness.signal.SIGTERM, previous_term)
            harness.signal.signal(harness.signal.SIGINT, previous_int)
        self.assertFalse((self.root / ".harness/build.lock").exists())
        item = harness.report()["verifications"][0]
        self.assertEqual("incomplete", item["status"])
        self.assertEqual(130, item["exitCode"])
        self.assertTrue(
            (self.root / ".harness/runs" / item["runId"] / "result.json").exists()
        )

    def test_existing_build_lock_prevents_another_run(self):
        lock = self.root / ".harness/build.lock"
        lock.parent.mkdir()
        lock.write_text('{"pid":123}')
        with patch.object(sys, "argv", ["harness.py", "quick"]):
            with self.assertRaises(SystemExit) as stopped:
                harness.main()
        self.assertEqual(1, stopped.exception.code)
        self.assertTrue(lock.exists())

    def test_format_fix_accepts_only_expected_mutation(self):
        previous_term = harness.signal.getsignal(harness.signal.SIGTERM)
        previous_int = harness.signal.getsignal(harness.signal.SIGINT)

        def change_source(argv):
            with (self.root / "README.md").open("a") as output:
                output.write("\nformatted fixture\n")

        try:
            with (
                patch.object(sys, "argv", ["harness.py", "format-fix"]),
                patch.object(harness, "run", side_effect=change_source),
            ):
                with self.assertRaises(SystemExit) as stopped:
                    harness.main()
            self.assertEqual(0, stopped.exception.code)
            result = json.loads(
                (self.root / ".harness/verifications/format-fix.json").read_text()
            )
            self.assertEqual("passed", result["status"])
            self.assertNotEqual(result["startedFingerprint"], result["fingerprint"])
            with (
                patch.object(sys, "argv", ["harness.py", "format"]),
                patch.object(harness, "run", side_effect=change_source),
            ):
                with self.assertRaises(SystemExit) as stopped:
                    harness.main()
            self.assertEqual(1, stopped.exception.code)
            with (
                patch.object(sys, "argv", ["harness.py", "format-fix"]),
                patch.object(
                    harness, "run", side_effect=ValueError("formatter failed")
                ),
            ):
                with self.assertRaises(SystemExit) as stopped:
                    harness.main()
            self.assertEqual(1, stopped.exception.code)
        finally:
            harness.signal.signal(harness.signal.SIGTERM, previous_term)
            harness.signal.signal(harness.signal.SIGINT, previous_int)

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
