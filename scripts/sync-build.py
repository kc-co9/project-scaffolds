#!/usr/bin/env python3
"""Keep generated project format gates identical without formatting Velocity as Java."""

from pathlib import Path
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
CHECK = "--check" in sys.argv
NS = {"m": "http://maven.apache.org/POM/4.0.0"}
PLUGIN = """      <plugin>
        <groupId>com.diffplug.spotless</groupId>
        <artifactId>spotless-maven-plugin</artifactId>
        <version>2.43.0</version>
        <configuration>
          <java>
            <includes>
              <include>src/main/java/**/*.java</include>
              <include>src/test/java/**/*.java</include>
            </includes>
            <googleJavaFormat>
              <version>1.24.0</version>
              <style>AOSP</style>
              <reorderImports>false</reorderImports>
            </googleJavaFormat>
            <removeUnusedImports/>
          </java>
        </configuration>
        <executions>
          <execution>
            <id>check-format</id>
            <phase>verify</phase>
            <goals><goal>check</goal></goals>
          </execution>
        </executions>
      </plugin>
"""
for root in ROOT.glob("*-archetype/src/main/resources/archetype-resources"):
    p = root / "pom.xml"
    text = p.read_text()
    if "<artifactId>spotless-maven-plugin</artifactId>" not in text:
        if CHECK:
            raise SystemExit("Missing format gate: " + str(p))
        text = text.replace("    <plugins>\n", "    <plugins>\n" + PLUGIN, 1)
        p.write_text(text)
    tree = ET.fromstring(text)
    plugin = tree.find(
        "m:build/m:plugins/m:plugin[m:artifactId='spotless-maven-plugin']", NS
    )
    if (
        plugin is None
        or plugin.findtext(
            "m:configuration/m:java/m:googleJavaFormat/m:version", namespaces=NS
        )
        != "1.24.0"
    ):
        raise SystemExit("Incorrect format gate: " + str(p))
    if "single-module" not in root.parents[3].name:
        dest = root / "scripts/check-packaging.py"
        expected = (ROOT / "scripts/check-packaging.py").read_bytes()
        if CHECK:
            if not dest.exists() or dest.read_bytes() != expected:
                raise SystemExit("Packaging checker drift: " + str(dest))
        else:
            dest.write_bytes(expected)
print("Generated build gates synchronized")
