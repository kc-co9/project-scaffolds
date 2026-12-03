#!/usr/bin/env python3
"""Check package relocation, parameter substitution and generated module references."""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

root = Path(sys.argv[1])
package = sys.argv[2]
ns = {"m": "http://maven.apache.org/POM/4.0.0"}
parent = ET.parse(root / "pom.xml")
assert parent.findtext("m:properties/m:java.version", namespaces=ns) == "21"
assert parent.findtext("m:properties/m:maven.compiler.release", namespaces=ns) == "21"
assert (
    parent.findtext("m:parent/m:artifactId", namespaces=ns)
    == "spring-boot-starter-parent"
)
assert parent.findtext("m:parent/m:version", namespaces=ns) == "3.5.14"
artifact = parent.findtext("m:artifactId", namespaces=ns)
manager = root / f"{artifact}-manager"
if (root / f"{artifact}-persistence").is_dir():
    assert (manager / "pom.xml").is_file()
    for role in ["public", "admin"]:
        server = root / f"{artifact}-servers" / f"{artifact}-{role}-server"
        assert f"{artifact}-manager" in (server / "pom.xml").read_text()
        app = next((server / "src/main/java").rglob("*Application.java"))
        assert f"{package}.manager" in app.read_text()
else:
    assert not manager.exists()
for resources in root.rglob("src/main/resources"):
    configs = {p.name for p in resources.glob("application-*.yml")}
    assert configs == {
        f"application-{env}.yml" for env in ["local", "box", "test", "prod"]
    }, (resources, configs)
    if (resources / "application.yml").exists():
        logback = (resources / "logback-spring.xml").read_text()
        assert "SizeAndTimeBasedRollingPolicy" in logback
        assert "%X{requestId:-none}" in logback
        assert '<springProfile name="test">' in logback
        assert "#[[" not in logback
        assert "${LOG_PATH:logs}" in (resources / "application.yml").read_text()
        assert "default: local" in (resources / "application.yml").read_text()
        assert (
            "${RATE_LIMIT_ENABLED:true}" in (resources / "application.yml").read_text()
        )
        assert (
            "${RATE_LIMIT_PERMITS_PER_SECOND:100.0}"
            in (resources / "application.yml").read_text()
        )
applications = list(root.rglob("src/main/java/**/*Application.java"))
result_advices = list(root.rglob("src/main/java/**/ResultAdvice.java"))
error_advices = list(root.rglob("src/main/java/**/ErrorAdvice.java"))
rate_filters = list(root.rglob("src/main/java/**/RateLimitFilter.java"))
assert len(rate_filters) == len(applications)
assert all(path.parent.name == "filter" for path in rate_filters), rate_filters
logging_filters = list(root.rglob("src/main/java/**/RequestLoggingFilter.java"))
assert len(logging_filters) == len(applications)
assert all(path.parent.name == "filter" for path in logging_filters), logging_filters
for path in root.rglob("*.java"):
    if "target" in path.parts:
        continue
    if path.stem.endswith("Filter") or path.stem.endswith("FilterTest"):
        assert path.parent.name == "filter", path
    if path.stem in {"ErrorAdvice", "ResultAdvice", "WebAdviceTest"}:
        assert path.parent.name == "advice", path
    if path.stem == "MybatisConfiguration":
        assert path.parent.name == "config", path
assert len(result_advices) == len(applications)
assert len(error_advices) == len(applications)
assert not list(root.rglob("src/main/java/**/ApiExceptionHandler.java"))
rules_files = list(root.rglob("src/main/resources/sharding-rules.yaml"))
if (root / f"{artifact}-plugin").is_dir():
    assert len(rules_files) == 1
else:
    assert not rules_files
    for resources in root.rglob("src/main/resources"):
        for env in ["local", "box", "test", "prod"]:
            assert "rules-yaml: |" in (resources / f"application-{env}.yml").read_text()
base_services = list(root.rglob("src/main/java/**/BaseService.java"))
assert len(base_services) == 1, base_services
assert "extends ServiceImpl<M, T>" in base_services[0].read_text()
assert "saveBatchIgnoreEmpty" in base_services[0].read_text()
transformers = list(root.rglob("src/main/java/**/DemoTransformer.java"))
assert len(transformers) == 1 and transformers[0].parent.name == "transformer"
assert transformers[0].read_text().startswith(f"package {package}.transformer;")
assert "ReportingPolicy.ERROR" in transformers[0].read_text()
assert not list(root.rglob("src/main/java/**/DemoConverter.java"))
assert len(list(root.rglob("src/main/java/**/DemoRecordDto.java"))) == 1
demo_services = list(root.rglob("src/main/java/**/DemoService.java"))
assert len(demo_services) == 1 and demo_services[0].parent.name == "service"
assert "extends BaseService<DemoMapper, DemoEntity>" in demo_services[0].read_text()
demo_mappers = list(root.rglob("src/main/java/**/DemoMapper.java"))
assert len(demo_mappers) == 1 and demo_mappers[0].parent.name == "mapper"
mapper_xml = list(root.rglob("src/main/resources/mapper/demo/DemoMapper.xml"))
assert len(mapper_xml) == 1
mapper = ET.parse(mapper_xml[0]).getroot()
assert mapper.get("namespace").endswith(".mapper.DemoMapper")
assert mapper.find("select").get("id") == "findActiveByBusinessCode"
assert "#{businessCode}" in mapper_xml[0].read_text()
assert len(list(root.rglob("src/main/resources/sql/demo-ddl.sql"))) == 1
if (root / f"{artifact}-plugin").is_dir():
    expected = {
        f"{artifact}-{suffix}"
        for suffix in ("common", "plugin", "gateway", "service", "management", "test")
    }
    actual = {node.text for node in parent.findall("m:modules/m:module", ns)}
    assert actual == expected, (actual, expected)
    assert (
        root / f"{artifact}-service" / f"{artifact}-service-facade" / "pom.xml"
    ).is_file()
if (root / f"{artifact}-persistence").is_dir():
    for role in ["admin", "public"]:
        resources = (
            root
            / f"{artifact}-servers"
            / f"{artifact}-{role}-server"
            / "src/main/resources"
        )
        config = (resources / "application.yml").read_text()
        assert "${LOG_PATH:logs}" in config
        assert "${LOGGING_LEVEL_ROOT:INFO}" in config
        logback = (resources / "logback-spring.xml").read_text()
        assert 'defaultValue="' + artifact + '"' in logback
        assert "${APP_NAME}" in logback and "${LOG_DIR}" in logback
        assert "#[[" not in config and "#[[" not in logback
for path in root.rglob("*"):
    if not path.is_file() or "target" in path.parts:
        continue
    text = path.read_text(encoding="utf-8")
    assert not re.search(
        r"\$\{(?:groupId|artifactId|version|package)\}|__artifactId__", text
    ), path
    assert not re.search(
        r"com\.co\.kc\.(imchat|shortening)|com\.share\.co\.kcl", text
    ), path
    if path.suffix == ".java":
        assert "javax.validation" not in text, path
        assert f"package {package}." in text or f"package {package};" in text, path
        assert package.replace(".", "/") in str(path), path
    if path.name == "pom.xml":
        pom = ET.fromstring(text)
        for module in pom.findall("m:modules/m:module", ns):
            assert (path.parent / module.text / "pom.xml").is_file(), (
                path,
                module.text,
            )
print(f"Generated structure and substitution checks passed: {root.name}")
