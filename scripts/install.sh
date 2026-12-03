#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
MVN=${MVN:-mvn}
"$MVN" -B -ntp -f "$ROOT/pom.xml" clean install
"$MVN" -B -ntp -N -f "$ROOT/pom.xml" org.apache.maven.plugins:maven-archetype-plugin:3.4.1:crawl
printf '\nInstalled five archetypes and refreshed the local Maven catalog.\n'
