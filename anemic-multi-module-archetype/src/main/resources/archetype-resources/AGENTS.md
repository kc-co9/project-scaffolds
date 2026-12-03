# Coding Agent Guide

## Context routing

Read PROGRESS.md for current work, ARCHITECTURE.md for ownership, and the nearest module AGENTS.md and README.md before editing. For design changes read docs/design-docs/index.md; for multi-module work use docs/PLANS.md. Human-facing documentation is Chinese; agent-only instructions are English.

## Workflow

1. Inspect `git status --short` when Git is initialized; preserve unrelated changes.
2. Run `bash scripts/verify.sh readiness` before implementation requiring Java/Maven.
3. Identify affected owners, acceptance criteria and non-goals. For multi-module work create a plan from docs/exec-plans/TEMPLATE.md and link it in PROGRESS.md. Keep at most one task active per plan.
4. Read the nearest module guide; search existing implementations before adding abstractions.
5. Validate at the narrowest meaningful boundary. Use `bash scripts/verify.sh module <module-artifactId>` for focused tests, then full for integrated code/configuration changes. Documentation-only changes use drift.
6. Fix or attribute failures before broadening checks. Record exact commands, outcomes, blockers and the next action in the plan. Never report skipped or unavailable verification as passing.
7. Update owning module docs when behavior, contracts or configuration change. Use `bash scripts/verify.sh handoff` before session transfer.

## Boundaries and evidence

Use the anemic model: Controllers delegate to Services; Services own business rules and transactions; DAO/Mapper owns persistence. Entity/DTO types carry data. Follow CODING_GUIDE.md package conventions and run architecture mode for layer changes. Do not impose DDD aggregates or repository ports on this template. Shared modules stay independent of runtime implementations. API contracts stay independent of their server implementations. Controllers delegate business decisions to the owning service.

Follow docs/references/CODING_GUIDE.md and UNIT_TEST_GUIDE.md for production/test changes. Use CODE_REVIEW_GUIDE.md for independent review; implementation and machine checks do not establish reviewer approval. Stable, repeated conventions should acquire focused tests or checker fixtures; record remaining Review-only rules in HARNESS_GUIDE.md.

## Completion

Report changed behavior, actual verification and remaining gaps. Require full for integrated code changes; quick is not acceptance. Keep active plan recovery state accurate. Commit only when explicitly requested. Local .harness evidence is disposable and never the sole source of design decisions.

## Engineering references

Read docs/references/index.md when changing production code, tests, SQL, CI or engineering rules. Read GIT_GUIDE.md before an explicitly requested commit. For trust boundaries read docs/SECURITY.md; for transactions, external effects and asynchronous resources read docs/RELIABILITY.md. Run self-test before broader gates when modifying Harness scripts.
