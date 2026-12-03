#!/usr/bin/env python3
"""Generated-project Harness. Synced from project-scaffolds/scripts/harness-runtime.py."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import platform
import re
import shutil
import signal
import subprocess
import sys
import time
import uuid
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
NS = {"m": "http://maven.apache.org/POM/4.0.0"}
EXCLUDED = {
    ".git",
    ".idea",
    ".harness",
    "target",
    "__pycache__",
    "node_modules",
    "dist",
    "logs",
}
CURRENT = None


def sources():
    for directory, dirs, files in os.walk(ROOT):
        dirs[:] = sorted(
            d
            for d in dirs
            if d not in EXCLUDED and Path(directory, d) != ROOT / ".pi/loops"
        )
        for name in sorted(files):
            path = Path(directory) / name
            if not path.is_symlink():
                yield path


def fingerprint():
    digest = hashlib.sha256()
    for path in sources():
        digest.update(str(path.relative_to(ROOT)).encode() + b"\0")
        digest.update(path.read_bytes() + b"\0")
    return digest.hexdigest()


def atomic_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    temporary = path.with_name(path.name + ".tmp")
    temporary.write_text(json.dumps(data, indent=2) + "\n")
    temporary.replace(path)


def save(mode, data):
    key = mode + ("--" + data["module"] if data.get("module") else "")
    atomic_json(ROOT / ".harness/verifications" / (key + ".json"), data)
    if data.get("runId"):
        atomic_json(ROOT / ".harness/runs" / data["runId"] / "result.json", data)


def checkpoint():
    if CURRENT is not None:
        save(CURRENT["mode"], CURRENT)


def run(argv):
    print("+ " + " ".join(argv), flush=True)
    if CURRENT is None:
        subprocess.run(argv, cwd=ROOT, check=True)
        return
    command = {"argv": argv, "startedAtEpoch": time.time()}
    CURRENT["commands"].append(command)
    checkpoint()
    log = ROOT / CURRENT["logPath"]
    with log.open("a") as output:
        output.write("+ " + " ".join(argv) + "\n")
        output.flush()
        process = subprocess.Popen(
            argv,
            cwd=ROOT,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            errors="replace",
            start_new_session=True,
        )
        try:
            for line in process.stdout:
                output.write(line)
                output.flush()
                print(line, end="", flush=True)
            code = process.wait()
        except BaseException:
            os.killpg(process.pid, signal.SIGTERM)
            try:
                process.wait(timeout=5)
            except subprocess.TimeoutExpired:
                os.killpg(process.pid, signal.SIGKILL)
                process.wait()
            command["exitCode"] = process.returncode
            raise
        finally:
            process.stdout.close()
            command["finishedAtEpoch"] = time.time()
        command["exitCode"] = code
        checkpoint()
        if code:
            raise subprocess.CalledProcessError(code, argv)


def modules():
    found = []

    def visit(directory):
        pom = ET.parse(directory / "pom.xml").getroot()
        found.append((directory, pom))
        for child in pom.findall("m:modules/m:module", NS):
            visit(directory / child.text)

    visit(ROOT)
    return found


def readiness():
    for tool in ["java", "mvn", "git"]:
        if not shutil.which(tool):
            raise ValueError(
                "Missing tool: " + tool + "; install it and add it to PATH"
            )
    expected = ET.parse(ROOT / "pom.xml").findtext(
        "m:properties/m:java.version", namespaces=NS
    )
    output = subprocess.check_output(
        ["java", "-version"], stderr=subprocess.STDOUT, text=True
    )
    match = re.search(r'version "([^".]+)', output)
    if not match or match[1] != expected:
        raise ValueError("Expected JDK " + expected + "; set JAVA_HOME and PATH")
    maven = subprocess.check_output(
        ["mvn", "--version"], stderr=subprocess.STDOUT, text=True
    )
    if CURRENT is not None:
        CURRENT["environment"].update(java=output.strip(), maven=maven.strip())
    print(output.strip(), flush=True)
    run(["mvn", "--version"])


def drift():
    for directory, pom in modules():
        for name in ["README.md", "AGENTS.md"]:
            if not (directory / name).is_file():
                raise ValueError("Missing module guide: " + str(directory / name))
        if (
            pom.findtext("m:packaging", namespaces=NS) == "pom"
            and (directory / "src/main/java").exists()
        ):
            raise ValueError("Aggregator contains production Java: " + str(directory))
    for path in sources():
        if path.suffix != ".md":
            continue
        for target in re.findall(r"\]\(([^)]+)\)", path.read_text(encoding="utf-8")):
            if "://" in target or target.startswith("#"):
                continue
            target = target.split("#")[0]
            if not (path.parent / target).exists():
                raise ValueError("Broken local link: " + str(path) + " -> " + target)
    print("Module guides, aggregators and Markdown file links passed")


def report_files():
    return sorted(ROOT.rglob("target/surefire-reports/TEST-*.xml"))


def report_stamp(path):
    return (path.stat().st_mtime_ns, hashlib.sha256(path.read_bytes()).hexdigest())


def report_snapshot():
    return {str(path): report_stamp(path) for path in report_files()}


def reports(before=None, require_tests=True):
    count = 0
    evidence = []
    for path in report_files():
        if before is not None and before.get(str(path)) == report_stamp(path):
            continue
        suite = ET.parse(path).getroot()
        tests = int(suite.get("tests", "0"))
        count += tests
        evidence.append(
            {
                "path": str(path.relative_to(ROOT)),
                "tests": tests,
                "sha256": hashlib.sha256(path.read_bytes()).hexdigest(),
            }
        )
        if CURRENT is not None:
            CURRENT.update(testCount=count, testReports=evidence)
        if any(int(suite.get(k, "0")) for k in ["failures", "errors", "skipped"]):
            raise ValueError("Failed or skipped tests: " + str(path))
    if CURRENT is not None:
        CURRENT.update(
            testCount=count,
            testReports=evidence,
            testOutcome="executed" if count else "no-tests",
            verificationKind="tests" if count else "build-only",
        )
    if count == 0 and require_tests:
        raise ValueError("No executed Surefire tests found for this run")
    print("Executed tests:", count, "(build-only)" if count == 0 else "")
    return count


def report():
    current = fingerprint()
    items = []
    for path in sorted((ROOT / ".harness/verifications").glob("*.json")):
        item = json.loads(path.read_text())
        item["fresh"] = item.get("fingerprint") == current and item.get("stable", False)
        items.append(item)
    return {"fingerprint": current, "verifications": items}


def handoff(data):
    git = subprocess.run(
        ["git", "status", "--short"], cwd=ROOT, capture_output=True, text=True
    )
    lines = [
        "# Handoff",
        "",
        "Read PROGRESS.md and its active execution plan for task state and blockers.",
        "",
        "## Task entry",
        "",
    ]
    progress = ROOT / "PROGRESS.md"
    lines.extend(
        [
            progress.read_text() if progress.exists() else "PROGRESS.md missing",
            "",
            "## Latest verifications",
            "",
        ]
    )
    for item in data["verifications"]:
        lines.append(
            "- {mode} {module}: {status}; fresh={fresh}; tests={tests}; log={log}".format(
                mode=item["mode"],
                module=item.get("module") or "",
                status=item["status"],
                fresh=item["fresh"],
                tests=item.get("testCount", "n/a"),
                log=item.get("logPath", "n/a"),
            )
        )
    lines.extend(
        [
            "",
            "## Git status",
            "",
            "```text",
            git.stdout if git.returncode == 0 else "Git repository not initialized",
            "```",
            "",
            "Freshness does not imply success or independent review. Full logs are in the run directories.",
            "",
        ]
    )
    (ROOT / ".harness/handoff.md").write_text("\n".join(lines))


def interrupted(signum, frame):
    raise KeyboardInterrupt("Signal " + str(signum))


def main():
    global CURRENT
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument(
        "mode",
        choices=[
            "format",
            "format-fix",
            "packaging",
            "readiness",
            "drift",
            "module",
            "self-test",
            "quick",
            "architecture",
            "e2e",
            "full",
            "report",
            "handoff",
        ],
    )
    parser.add_argument("module", nargs="?")
    args = parser.parse_args()
    if args.mode != "module" and args.module:
        parser.error("Only module mode accepts a module artifactId")
    if args.mode in ["report", "handoff"]:
        data = report()
        atomic_json(ROOT / ".harness/report.json", data)
        if args.mode == "handoff":
            handoff(data)
        print(json.dumps(data, indent=2))
        return
    directory = ROOT / ".harness"
    directory.mkdir(exist_ok=True)
    lock = directory / "build.lock"
    try:
        descriptor = os.open(lock, os.O_CREAT | os.O_EXCL | os.O_WRONLY)
    except FileExistsError:
        parser.exit(
            1,
            "Harness is locked; inspect .harness/build.lock and its process before removing a stale lock.\n",
        )
    started = time.time()
    run_id = str(time.time_ns()) + "-" + uuid.uuid4().hex[:8]
    os.write(descriptor, json.dumps({"pid": os.getpid(), "runId": run_id}).encode())
    os.close(descriptor)
    signal.signal(signal.SIGTERM, interrupted)
    signal.signal(signal.SIGINT, interrupted)
    code = 1
    before = None
    CURRENT = {
        "mode": args.mode,
        "module": args.module,
        "runId": run_id,
        "startedAtEpoch": started,
        "status": "running",
        "stable": False,
        "commands": [],
        "environment": {"platform": platform.platform(), "python": sys.version},
        "logPath": ".harness/runs/" + run_id + "/output.log",
    }
    try:
        before = fingerprint()
        CURRENT.update(fingerprint=before, startedFingerprint=before)
        checkpoint()
        (ROOT / CURRENT["logPath"]).touch()
        git = subprocess.run(
            ["git", "rev-parse", "HEAD"], cwd=ROOT, capture_output=True, text=True
        )
        CURRENT["environment"]["gitRevision"] = (
            git.stdout.strip() if git.returncode == 0 else None
        )
        if args.mode in ["format", "format-fix"]:
            run(
                [
                    "mvn",
                    "-B",
                    "-ntp",
                    "spotless:apply" if args.mode == "format-fix" else "spotless:check",
                ]
            )
        elif args.mode == "packaging":
            run([sys.executable, str(ROOT / "scripts/check-packaging.py")])
        elif args.mode == "readiness":
            readiness()
        elif args.mode == "drift":
            drift()
        elif args.mode == "self-test":
            run([sys.executable, str(ROOT / "scripts/test-harness.py")])
        elif args.mode == "quick":
            drift()
            run(["mvn", "-B", "-ntp", "-DskipTests", "compile"])
            CURRENT["verificationKind"] = "build-only"
        elif args.mode == "module":
            allowed = [p.findtext("m:artifactId", namespaces=NS) for _, p in modules()]
            if args.module not in allowed:
                raise ValueError("Supply a module artifactId from the current reactor")
            readiness()
            previous = report_snapshot()
            run(["mvn", "-B", "-ntp", "-pl", ":" + args.module, "-am", "test"])
            reports(previous, require_tests=False)
        elif args.mode in ["architecture", "e2e"]:
            readiness()
            drift()
            if args.mode == "architecture":
                selector = "*ArchitectureTest,LayeringTest"
            else:
                selector = "*E2eTest"
            previous = report_snapshot()
            run(
                [
                    "mvn",
                    "-B",
                    "-ntp",
                    "clean",
                    "test",
                    "-Dtest=" + selector,
                    "-Dsurefire.failIfNoSpecifiedTests=false",
                ]
            )
            reports(previous)
        elif args.mode == "full":
            readiness()
            run([sys.executable, str(ROOT / "scripts/test-harness.py")])
            drift()
            run(["mvn", "-B", "-ntp", "spotless:check"])
            previous = report_snapshot()
            run(["mvn", "-B", "-ntp", "clean", "verify"])
            reports(previous)
            run([sys.executable, str(ROOT / "scripts/check-packaging.py")])
        CURRENT["status"] = "passed"
        code = 0
    except KeyboardInterrupt as error:
        CURRENT.update(status="incomplete", error=str(error) or "Interrupted")
        code = 130
    except (ValueError, OSError, subprocess.CalledProcessError, ET.ParseError) as error:
        CURRENT.update(status="failed", error=str(error))
        print(str(error), file=sys.stderr)
    finally:
        try:
            after = fingerprint()
            CURRENT.update(
                fingerprint=after,
                stable=before is not None
                and (before == after or args.mode == "format-fix"),
                finishedAtEpoch=time.time(),
                durationSeconds=round(time.time() - started, 3),
                exitCode=code,
            )
            if before is not None and before != after and args.mode != "format-fix":
                CURRENT.update(status="incomplete", exitCode=1)
                code = 1
            checkpoint()
            log = ROOT / CURRENT["logPath"]
            log.parent.mkdir(parents=True, exist_ok=True)
            with log.open("a") as output:
                output.write("\nHarness: " + CURRENT["status"] + "\n")
                if CURRENT.get("error"):
                    output.write(CURRENT["error"] + "\n")
            print("Harness:", CURRENT["status"], "| evidence:", CURRENT["logPath"])
        finally:
            lock.unlink()
            CURRENT = None
    sys.exit(code)


if __name__ == "__main__":
    main()
