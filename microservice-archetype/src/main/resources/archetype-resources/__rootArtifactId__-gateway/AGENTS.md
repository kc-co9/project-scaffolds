# gateway Agent Guide

## Ownership

Own protocol adaptation and ingress. Delegate business use cases to service contracts. Routing and authentication are extension points, not implemented capabilities.

Read [root architecture](../ARCHITECTURE.md) before changing module dependencies. Read [module usage](README.md) before changing contracts or configuration. Root agent rules remain applicable.

## Verification

Run from the repository root:

```bash
bash scripts/verify.sh module ${rootArtifactId}-gateway
```

For an aggregator-only change use `bash scripts/verify.sh drift`; when dependencies or multiple owners change use `bash scripts/verify.sh full` before completion. Record actual failures and evidence gaps in the active execution plan.
