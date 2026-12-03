#!/usr/bin/env python3
"""Render common response contracts and per-application Web advice."""

from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
CHECK = "--check" in sys.argv


def emit(path, text):
    if CHECK:
        if not path.exists() or path.read_text() != text:
            raise SystemExit("Web advice drift: " + str(path))
    else:
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(text)


for root in ROOT.glob("*-archetype/src/main/resources/archetype-resources"):
    common = (
        root
        if "single-module" in root.parents[3].name
        else root / "__rootArtifactId__-common"
    )
    for name in ["ApiResponse.java", "BusinessException.java"]:
        emit(
            common / "src/main/java/common" / name,
            (ROOT / "scripts/web" / name).read_text(),
        )
    readme = root / "README.md"
    text = readme.read_text()
    section = (ROOT / "scripts/web/README-section.md").read_text()
    if "## HTTP 返回与异常处理" not in text:
        emit(
            readme,
            text.replace(
                "## 内置 MyBatis / MyBatis-Plus",
                section + "\n## 内置 MyBatis / MyBatis-Plus",
                1,
            ),
        )
    text = readme.read_text()
    rate_note = "默认 Guava 单进程总量限流覆盖 /api 与 /api/**，速率 100 permits/s，超限返回 HTTP 429 / RATE_LIMITED。通过 RATE_LIMIT_ENABLED、RATE_LIMIT_PERMITS_PER_SECOND 配置。OPTIONS、健康检查与文档不参与限流。Guava 允许平滑突发，多实例各自计数，不是严格窗口或分布式配额；部署前按负载调整。请求日志 Filter 在限流前运行。\n\n"
    if "默认 Guava 单进程总量限流" not in text:
        emit(
            readme,
            text.replace(
                "ResultAdvice 将", rate_note + "ResultAdvice 将", 1
            ),
        )
    for app in root.rglob("*Application.java"):
        if "src/main/java" not in str(app):
            continue
        java = next(p for p in app.parents if p.name == "java")
        owner = java.parents[2]
        package = app.relative_to(java).parent.as_posix().replace("/", ".")
        package = (package + ".advice").lstrip(".")
        location = package.replace(".", "/")
        for name in [
            "ResultAdvice.java",
            "ErrorAdvice.java",
            "WebAdviceTest.java",
            "RateLimitFilter.java",
            "RateLimitFilterTest.java",
            "OpenApiTest.java",
            "ApiDocAccessFilter.java",
        ]:
            directory = (
                "src/test/java" if name.endswith("Test.java") else "src/main/java"
            )
            target_package = package
            if name in [
                "RateLimitFilter.java",
                "RateLimitFilterTest.java",
                "ApiDocAccessFilter.java",
            ]:
                target_package = package.removesuffix("advice") + "filter"
            emit(
                owner / directory / target_package.replace(".", "/") / name,
                (ROOT / "scripts/web" / name)
                .read_text()
                .replace("WEB_PACKAGE", target_package)
                .replace(
                    "APP_CLASS",
                    "${package}."
                    + str(app.relative_to(java).with_suffix("")).replace("/", "."),
                ),
            )
        base = owner / "src/main/resources/application.yml"
        text = base.read_text()
        section = "app:\n  rate-limit:\n    enabled: #[[${RATE_LIMIT_ENABLED:true}]]#\n    permits-per-second: #[[${RATE_LIMIT_PERMITS_PER_SECOND:100.0}]]#\n"
        if "  rate-limit:\n" not in text:
            emit(base, text + section)
print("Web advice and rate limiting synchronized into five archetypes")
