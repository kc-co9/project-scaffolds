#!/usr/bin/env python3
"""Synchronize logging for executable applications, without polluting library modules."""

from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
CHECK = "--check" in sys.argv


def emit(path, text):
    if CHECK:
        if not path.exists() or path.read_text() != text:
            raise SystemExit("Logging drift: " + str(path))
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)


for root in ROOT.glob("*-archetype/src/main/resources/archetype-resources"):
    readme = root / "README.md"
    section = (ROOT / "scripts/logging/README-section.md").read_text()
    text = readme.read_text()
    if "## 日志配置" not in text:
        emit(readme, text + "\n" + section)
    else:
        suffix = ""
        if "## 格式与打包验证" in text:
            suffix = "\n## 格式与打包验证" + text.split("## 格式与打包验证", 1)[1]
        emit(readme, text.split("## 日志配置")[0] + section + suffix)
    for app in root.rglob("*Application.java"):
        if "src/main/java" not in str(app):
            continue
        java_root = next(p for p in app.parents if p.name == "java")
        owner = java_root.parents[2]
        package = app.relative_to(java_root).parent.as_posix().replace("/", ".")
        package = (package + ".filter").lstrip(".")
        package_path = package.replace(".", "/")
        for source, destination in [
            (
                "RequestLoggingFilter.java",
                java_root / package_path / "RequestLoggingFilter.java",
            ),
            (
                "RequestLoggingFilterTest.java",
                owner
                / "src/test/java"
                / package_path
                / "RequestLoggingFilterTest.java",
            ),
        ]:
            emit(
                destination,
                (ROOT / "scripts/logging" / source)
                .read_text()
                .replace("LOGGING_PACKAGE", package),
            )
        resources = owner / "src/main/resources"
        xml = (ROOT / "scripts/logging/logback-spring.xml").read_text()
        if "single-module" in str(root):
            xml = xml.replace("${rootArtifactId}", "${artifactId}")
        emit(resources / "logback-spring.xml", xml)
        base = resources / "application.yml"
        text = base.read_text()
        if "\nlogging:\n" not in text:
            emit(
                base,
                text
                + "logging:\n  file:\n    path: #[[${LOG_PATH:logs}]]#\n  level:\n    root: #[[${LOGGING_LEVEL_ROOT:INFO}]]#\n",
            )
print("Executable application logging synchronized")
