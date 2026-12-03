#!/usr/bin/env python3
"""Packaging checker fixtures; no Maven or live service required."""

import importlib.util
from pathlib import Path
import tempfile
import unittest
from zipfile import ZipFile

spec = importlib.util.spec_from_file_location(
    "packaging", Path(__file__).with_name("check-packaging.py")
)
checker = importlib.util.module_from_spec(spec)
spec.loader.exec_module(checker)


class PackagingTest(unittest.TestCase):
    def test_valid_and_broken_artifacts(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            executable, plain = root / "exec.jar", root / "plain.jar"
            entry = "org/example/Application.class"
            with ZipFile(executable, "w") as jar:
                jar.writestr(
                    "META-INF/MANIFEST.MF",
                    "Main-Class: org.springframework.boot.loader.launch.JarLauncher\r\nStart-Class: org.example.Application\r\n",
                )
                jar.writestr("BOOT-INF/classes/" + entry, b"fixture")
                jar.writestr("BOOT-INF/lib/runtime.jar", b"fixture")
            with ZipFile(plain, "w") as jar:
                jar.writestr("META-INF/MANIFEST.MF", "Manifest-Version: 1.0\n")
                jar.writestr(entry, b"fixture")
            checker.check_jar(executable, plain, {entry})
            with self.assertRaisesRegex(ValueError, "Start-Class"):
                checker.check_jar(executable, plain, {"other/Application.class"})
            with ZipFile(plain, "w") as jar:
                jar.writestr("META-INF/MANIFEST.MF", "Main-Class: bad\n")
                jar.writestr(entry, b"fixture")
            with self.assertRaisesRegex(ValueError, "not be executable"):
                checker.check_jar(executable, plain, {entry})


if __name__ == "__main__":
    unittest.main()
