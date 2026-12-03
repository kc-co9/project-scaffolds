#!/usr/bin/env python3
"""Render shared persistence support into each archetype's owning layer."""

from pathlib import Path
import sys

CHECK = "--check" in sys.argv


def emit(path, text):
    if CHECK:
        if not path.exists() or path.read_text() != text:
            raise SystemExit("Persistence drift: " + str(path))
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)


ROOT = Path(__file__).resolve().parents[1]
OWNERS = [
    ("microservice", "__rootArtifactId__-plugin", "plugin.datasource"),
    ("ddd-multi-module", "__rootArtifactId__-infrastructure", "infrastructure.mybatis"),
    ("anemic-multi-module", "__rootArtifactId__-persistence", "repository"),
    ("ddd-single-module", "", "infrastructure.mybatis"),
    ("anemic-single-module", "", "persistence"),
]
for template, module, package in OWNERS:
    root = ROOT / (template + "-archetype/src/main/resources/archetype-resources")
    owner = root / module
    for source, relative in [
        (
            "DatasourceProperties.java",
            "src/main/java/"
            + package.replace(".", "/")
            + "/config/DatasourceProperties.java",
        ),
        (
            "DemoRecordDto.java",
            "src/main/java/model/dto/DemoRecordDto.java",
        ),
        (
            "DemoTransformer.java",
            "src/main/java/transformer/DemoTransformer.java",
        ),
        (
            "DemoService.java",
            "src/main/java/" + package.replace(".", "/") + "/service/DemoService.java",
        ),
        (
            "DemoEntity.java",
            "src/main/java/" + package.replace(".", "/") + "/entity/DemoEntity.java",
        ),
        (
            "DemoMapper.java",
            "src/main/java/" + package.replace(".", "/") + "/mapper/DemoMapper.java",
        ),
        ("DemoMapper.xml", "src/main/resources/mapper/demo/DemoMapper.xml"),
        ("demo-ddl.sql", "src/main/resources/sql/demo-ddl.sql"),
        (
            "BaseService.java",
            "src/main/java/" + package.replace(".", "/") + "/service/BaseService.java",
        ),
        (
            "BaseEntity.java",
            "src/main/java/" + package.replace(".", "/") + "/entity/BaseEntity.java",
        ),
        (
            "MybatisConfiguration.java",
            "src/main/java/"
            + package.replace(".", "/")
            + "/config/MybatisConfiguration.java",
        ),
        (
            "PersistenceTest.java",
            "src/test/java/" + package.replace(".", "/") + "/PersistenceTest.java",
        ),
    ]:
        text = (
            (ROOT / "scripts/persistence" / source)
            .read_text()
            .replace("PERSISTENCE_PACKAGE", package)
        )
        if source.endswith(".java"):
            # Sort after layer placeholders resolve; their final names change lexical order.
            lines = text.splitlines()
            indices = [i for i, line in enumerate(lines) if line.startswith("import ")]
            if indices:
                first, last = min(indices), max(indices)
                static = sorted(lines[i] for i in indices if lines[i].startswith("import static "))
                normal = sorted((lines[i] for i in indices if not lines[i].startswith("import static ")), key=lambda line: line.replace("${package}", "org.example.generated.template"))
                imports = static + ([""] if static and normal else []) + normal
                lines[first:last + 1] = imports
                text = "\n".join(lines) + "\n"
        destination = owner / relative
        emit(destination, text)
    rules_file = owner / "src/main/resources/sharding-rules.yaml"
    if template == "microservice":
        emit(rules_file, (ROOT / "scripts/persistence/sharding-rules.yaml").read_text())
    elif rules_file.exists():
        if CHECK:
            raise SystemExit(
                "Sharding rules belong in application configuration: " + str(rules_file)
            )
        rules_file.unlink()
    readme = root / "README.md"
    text = readme.read_text()
    section = (ROOT / "scripts/persistence/README-section.md").read_text()
    if "## 内置 MyBatis / MyBatis-Plus" not in text:
        emit(readme, text + "\n" + section)
    else:
        suffix = ""
        if "## 日志配置" in text:
            suffix = "\n## 日志配置" + text.split("## 日志配置", 1)[1]
        emit(readme, text.split("## 内置 MyBatis / MyBatis-Plus")[0] + section + suffix)
    resources_directories = set(root.rglob("src/main/resources"))
    resources_directories.add(owner / "src/main/resources")
    for resources in sorted(resources_directories):
        base = resources / "application.yml"
        if base.exists():
            content = base.read_text()
            if "  profiles:\n    default: local\n" not in content:
                emit(
                    base,
                    content.replace(
                        "spring:\n", "spring:\n  profiles:\n    default: local\n", 1
                    ),
                )
        for obsolete in ["application-default.yml", "application-mysql.yml"]:
            path = resources / obsolete
            if path.exists():
                if CHECK:
                    raise SystemExit("Obsolete functional profile: " + str(path))
                path.unlink()
        for environment in ["local", "box", "test", "prod"]:
            testing = environment == "test"
            url = "jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1" if testing else "${DB_URL}"
            username = "sa" if testing else "${DB_USERNAME}"
            password = '""' if testing else "${DB_PASSWORD}"
            driver = "org.h2.Driver" if testing else "com.mysql.cj.jdbc.Driver"
            if template == "microservice":
                sharding_config = "    sharding:\n      config-location: ${SHARDING_CONFIG_LOCATION:classpath:sharding-rules.yaml}\n"
            else:
                sharding_config = (
                    "    sharding:\n      rules-yaml: |\n"
                    "        rules:\n          - !SINGLE\n            tables:\n              - ds_0.*\n"
                    "        props:\n          sql-show: false\n"
                )
            emit(
                resources / ("application-" + environment + ".yml"),
                "#[[\nspring:\n  autoconfigure:\n"
                "    exclude: org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration\n"
                "app:\n  datasource:\n    mode: ${DB_MODE:druid}\n"
                + sharding_config
                + "    url: "
                + url
                + "\n    username: "
                + username
                + "\n"
                "    password: " + password + "\n"
                "    driver-class-name: " + driver + "\n"
                "    initial-size: 1\n    min-idle: 1\n    max-active: 20\n"
                "    max-wait: 30000\n    validation-query: SELECT 1\n"
                "    test-while-idle: true\n    test-on-borrow: false\n"
                "    test-on-return: false\n    time-between-eviction-runs-millis: 60000\n"
                "    min-evictable-idle-time-millis: 300000\n"
                "mybatis-plus:\n  mapper-locations: classpath*:/mapper/**/*.xml\n"
                "  configuration:\n    map-underscore-to-camel-case: true\n"
                "springdoc:\n  api-docs:\n    enabled: "
                + ("false" if environment == "prod" else "true")
                + "\n"
                "  swagger-ui:\n    enabled: "
                + ("false" if environment == "prod" else "true")
                + "\n"
                "knife4j:\n  enable: "
                + ("false" if environment == "prod" else "true")
                + "\n"
                "  production: " + ("true" if environment == "prod" else "false") + "\n"
                "  setting:\n    language: zh_cn\n]]#\n",
            )
    for test in root.rglob("*.java"):
        if "/src/test/java/" not in str(test):
            continue
        text = test.read_text()
        if "@SpringBootTest" in text and 'ActiveProfiles("test")' not in text:
            emit(
                test,
                text.replace(
                    "@SpringBootTest",
                    '@org.springframework.test.context.ActiveProfiles("test")\n@SpringBootTest',
                    1,
                ),
            )
print("Persistence support synchronized into five archetypes")
