# Scaffold Maintenance Guide

## Ownership

This repository maintains five Maven Archetypes, not a generated business application. Read README.md and PROGRESS.md before cross-template work. Only anemic-multi-module has a manager module; single-module templates remain without a full Harness.

Shared sources live in scripts/persistence, scripts/web, scripts/logging, and scripts/harness-*. Edit these sources first, then run the corresponding sync scripts. Template-only classes and POMs live under each archetype's src/main/resources. Keep archetype-metadata.xml aligned with new modules and resources.

## Workflow

1. Inspect local changes when Git is available; preserve unrelated work.
2. State acceptance criteria and non-goals. Record cross-template work in docs/exec-plans and link it from PROGRESS.md.
3. Run focused checker fixtures before full generation. Use `python3 scripts/test-packaging.py` for packaging changes.
4. Run `python3 scripts/sync-build.py`, the relevant sync scripts, then `python3 scripts/format-templates.py` under JDK 21; synchronize again after formatting shared Java. Check all sync scripts with --check.
5. Freeze edits before `JAVA21_HOME=/path/to/jdk21 bash scripts/verify.sh`. Do not modify scripts or sources during validation. If interrupted, inspect the process before removing a stale Harness lock and record the actual rerun scope.
6. Report exact verification, gaps and production boundaries. Never equate H2, routing fixtures or local HTTP tests with real MySQL, HA or security acceptance.

## Stable boundaries

Servlet filters belong in filter, response advice in advice, MapStruct mappings in a single top-level transformer package, mapping DTOs in model.dto. Domain stays independent of persistence and HTTP implementations. Essential DataSource/Mapper/Service wiring is mandatory and fail-fast; tests explicitly choose test resources, not disabled dependencies.

Keep credentials out of source and logs. Generated MapStruct implementations and target outputs are disposable. Do not introduce third-party SDKs, Redis or business demo endpoints without a concrete requirement. Do not commit or push without permission.
