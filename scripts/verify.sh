#!/usr/bin/env bash
set -euo pipefail
ROOT=$(cd "$(dirname "$0")/.." && pwd)
MVN=${MVN:-mvn}
: "${JAVA21_HOME:?Set JAVA21_HOME to a JDK 21 installation}"
export JAVA_HOME="$JAVA21_HOME"
export PATH="$JAVA_HOME/bin:$PATH"
python3 "$ROOT/scripts/sync-harness.py" --check
python3 "$ROOT/scripts/sync-persistence.py" --check
python3 "$ROOT/scripts/sync-logging.py" --check
python3 "$ROOT/scripts/sync-web.py" --check
python3 "$ROOT/scripts/sync-build.py" --check
"$MVN" -B -ntp -f "$ROOT/pom.xml" clean install
"$MVN" -B -ntp -N -f "$ROOT/pom.xml" org.apache.maven.plugins:maven-archetype-plugin:3.4.1:crawl
mkdir -p "$ROOT/.verification"
RUN=$(mktemp -d "$ROOT/.verification/run.XXXXXX")
cd "$RUN"
for template in microservice ddd-multi-module ddd-single-module anemic-multi-module anemic-single-module; do
  artifact="sample-$template"
  base_package="org.example.generated.${template//-/.}"
  "$MVN" -B -ntp org.apache.maven.plugins:maven-archetype-plugin:3.4.1:generate \
    -DarchetypeCatalog=local \
    -DarchetypeGroupId=com.co.kc.scaffolds \
    -DarchetypeArtifactId="$template-archetype" \
    -DarchetypeVersion=1.0.0 \
    -DgroupId=org.example.projects \
    -DartifactId="$artifact" \
    -Dversion=0.1.0-SNAPSHOT \
    -Dpackage="$base_package" \
    -DinteractiveMode=false
  # A user-defined package changes line lengths; normalize once after generation.
  (cd "$RUN/$artifact" && "$MVN" -B -ntp spotless:apply)
  if [[ "$template" == *-single-module ]]; then
    (cd "$RUN/$artifact" && "$MVN" -B -ntp clean verify)
    python3 "$ROOT/scripts/check-generated.py" "$RUN/$artifact" "$base_package"
    python3 "$ROOT/scripts/check-packaging.py" "$RUN/$artifact"
    python3 - "$RUN/$artifact" <<'PY'
from pathlib import Path
import sys
import xml.etree.ElementTree as ET
root = Path(sys.argv[1])
assert {p.name for p in root.iterdir() if p.is_dir() and p.name not in {'target', 'logs'}} == {'src'}
reports = list(root.glob('target/surefire-reports/TEST-*.xml'))
assert reports
assert sum(int(ET.parse(p).getroot().get('tests', '0')) for p in reports) > 0
for p in reports:
    suite = ET.parse(p).getroot()
    assert not any(int(suite.get(key, '0')) for key in ['failures', 'errors', 'skipped'])
print('Simple single-module layout and HTTP tests passed')
PY
    continue
  fi
  (cd "$RUN/$artifact" && PATH="$JAVA_HOME/bin:$PATH" bash scripts/verify.sh full && bash scripts/verify.sh report && bash scripts/verify.sh handoff)
  python3 "$ROOT/scripts/check-generated.py" "$RUN/$artifact" "$base_package"
  python3 "$ROOT/scripts/test-harness.py" "$RUN/$artifact"
  if [[ "$template" == microservice ]]; then
    module_suffix=service-server
  else
    module_suffix=public-server
  fi
  (cd "$RUN/$artifact" && PATH="$JAVA_HOME/bin:$PATH" bash scripts/verify.sh module "$artifact-$module_suffix" && bash scripts/verify.sh module "$artifact-common" && bash scripts/verify.sh architecture && bash scripts/verify.sh handoff)
  python3 - "$RUN/$artifact" "$artifact-$module_suffix" <<'PY'
import json
from pathlib import Path
import sys
root = Path(sys.argv[1]) / '.harness'
server = json.loads((root / 'verifications' / ('module--' + sys.argv[2] + '.json')).read_text())
common = json.loads(next((root / 'verifications').glob('module--*-common.json')).read_text())
assert server['testCount'] > 0 and server['verificationKind'] == 'tests'
assert common['testCount'] == 0 and common['verificationKind'] == 'build-only'
assert server['runId'] != common['runId']
for item in [server, common]:
    assert (root.parent / item['logPath']).is_file()
    assert (root / 'runs' / item['runId'] / 'result.json').is_file()
print('Module isolation, test evidence, build-only and run logs passed')
PY
done
printf '\nAll generated projects verified: %s\n' "$RUN"
