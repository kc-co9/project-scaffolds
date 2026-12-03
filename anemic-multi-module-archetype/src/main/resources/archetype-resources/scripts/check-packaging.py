#!/usr/bin/env python3
"""Check executable and plain JAR layouts from the current reactor after clean verify."""

from pathlib import Path
import sys
import xml.etree.ElementTree as ET
from zipfile import ZipFile

NS = {"m": "http://maven.apache.org/POM/4.0.0"}


def manifest(jar):
    text = jar.read("META-INF/MANIFEST.MF").decode().replace("\r\n", "\n")
    text = text.replace("\n ", "")
    return dict(line.split(": ", 1) for line in text.splitlines() if ": " in line)


def check_jar(executable, plain, applications):
    with ZipFile(executable) as jar:
        entries = set(jar.namelist())
        metadata = manifest(jar)
        if (
            metadata.get("Main-Class")
            != "org.springframework.boot.loader.launch.JarLauncher"
        ):
            raise ValueError("Missing Boot launcher: " + str(executable))
        start = metadata.get("Start-Class", "").replace(".", "/") + ".class"
        if start not in applications or "BOOT-INF/classes/" + start not in entries:
            raise ValueError("Wrong or missing Start-Class: " + str(executable))
        if not any(
            n.startswith("BOOT-INF/lib/") and n.endswith(".jar") for n in entries
        ):
            raise ValueError("Missing runtime libraries: " + str(executable))
    if plain:
        with ZipFile(plain) as jar:
            if start not in jar.namelist() or any(
                n.startswith("BOOT-INF/") for n in jar.namelist()
            ):
                raise ValueError("Invalid plain classes JAR: " + str(plain))
            if "Main-Class" in manifest(jar):
                raise ValueError("Plain JAR must not be executable: " + str(plain))


def check(root):
    checked = []

    def visit(directory, inherited_version=None):
        pom = ET.parse(directory / "pom.xml").getroot()
        version = pom.findtext("m:version", namespaces=NS) or inherited_version
        for child in pom.findall("m:modules/m:module", NS):
            visit(directory / child.text, version)
        plugin = pom.find(
            "m:build/m:plugins/m:plugin[m:artifactId='spring-boot-maven-plugin']", NS
        )
        if plugin is None:
            return
        artifact = pom.findtext("m:artifactId", namespaces=NS)
        name = (
            pom.findtext("m:build/m:finalName", namespaces=NS)
            or f"{artifact}-{version}"
        )
        classifier = plugin.findtext("m:configuration/m:classifier", namespaces=NS)
        target = directory / "target"
        executable = target / (name + ("-" + classifier if classifier else "") + ".jar")
        plain = target / (name + ".jar") if classifier else None
        classes = set()
        for source in (directory / "src/main/java").rglob("*Application.java"):
            classes.add(
                str(
                    source.relative_to(directory / "src/main/java").with_suffix(
                        ".class"
                    )
                )
            )
        check_jar(executable, plain, classes)
        # A clean build must not leave an obsolete classifier as an ambiguous deployment artifact.
        allowed = {executable.name, plain.name if plain else executable.name}
        unexpected = [
            p.name for p in target.glob(name + "*.jar") if p.name not in allowed
        ]
        if unexpected:
            raise ValueError("Unexpected deployment artifacts: " + str(unexpected))
        checked.append(str(executable.relative_to(root)))

    visit(root)
    if not checked:
        raise ValueError("No executable applications found")
    print("Executable/plain JAR layouts passed:", len(checked))
    return checked


if __name__ == "__main__":
    check(
        Path(sys.argv[1]).resolve()
        if len(sys.argv) > 1
        else Path(__file__).resolve().parents[1]
    )
