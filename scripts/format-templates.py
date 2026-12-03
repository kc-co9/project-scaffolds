#!/usr/bin/env python3
"""Format Velocity Java safely using the same pinned Maven Spotless configuration as projects."""

from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
files = list(ROOT.glob("scripts/**/*.java"))
files += list(ROOT.glob("*-archetype/src/main/resources/archetype-resources/**/*.java"))
# Parse-only sentinel for the Archetype package token. Spring placeholders remain in strings.
with tempfile.TemporaryDirectory(prefix="scaffold-format-") as temporary:
    work = Path(temporary)
    pairs = []
    for index, source in enumerate(files):
        target = work / "src/main/java" / str(index) / source.name
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(
            source.read_text().replace("${package}", "org.example.generated.template")
        )
        pairs.append((source, target))
    original = (
        ROOT
        / "anemic-single-module-archetype/src/main/resources/archetype-resources/pom.xml"
    )
    text = original.read_text()
    import xml.etree.ElementTree as ET

    ns = {"m": "http://maven.apache.org/POM/4.0.0"}
    ET.register_namespace("", ns["m"])
    plugin = ET.fromstring(text).find(
        "m:build/m:plugins/m:plugin[m:artifactId='spotless-maven-plugin']", ns
    )
    pom = ET.Element("{" + ns["m"] + "}project")
    for key, value in [
        ("modelVersion", "4.0.0"),
        ("groupId", "local"),
        ("artifactId", "format"),
        ("version", "1"),
    ]:
        ET.SubElement(pom, "{" + ns["m"] + "}" + key).text = value
    build = ET.SubElement(pom, "{" + ns["m"] + "}build")
    plugins = ET.SubElement(build, "{" + ns["m"] + "}plugins")
    plugins.append(plugin)
    ET.ElementTree(pom).write(work / "pom.xml", encoding="UTF-8", xml_declaration=True)
    subprocess.run(["mvn", "-B", "-ntp", "spotless:apply"], cwd=work, check=True)
    for source, target in pairs:
        source.write_text(
            target.read_text().replace("org.example.generated.template", "${package}")
        )
print("Formatted template and shared Java sources:", len(files))
