# service-facade Agent Guide

## Ownership

Own public service contracts and DTOs. Never depend on service-server implementation types.

Read [root architecture](../../ARCHITECTURE.md) before changing module dependencies. Read [module usage](README.md) before changing contracts or configuration. Root agent rules remain applicable.

## Verification

Run from the repository root:

```bash
bash scripts/verify.sh module ${rootArtifactId}-service-facade
```

For an aggregator-only change use `bash scripts/verify.sh drift`; when dependencies or multiple owners change use `bash scripts/verify.sh full` before completion. Record actual failures and evidence gaps in the active execution plan.
