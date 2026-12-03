# persistence Agent Guide

## Ownership

Own data entities and DAO/Mapper implementations. Data entities carry data; business rules and transactions belong to Service classes in server modules.

Read [root architecture](../ARCHITECTURE.md) before changing module dependencies. Read [module usage](README.md) before changing contracts or configuration. Root agent rules remain applicable.

## Verification

Run from the repository root:

```bash
bash scripts/verify.sh module ${rootArtifactId}-persistence
```

For an aggregator-only change use `bash scripts/verify.sh drift`; when dependencies or multiple owners change use `bash scripts/verify.sh full` before completion. Record actual failures and evidence gaps in the active execution plan.

## Persistence changes

Read [DAO conventions](../docs/references/DAO_GUIDE.md) before adding entities, DAO, Mapper, queries or writes. Avoid pass-through DAO wrappers. Document empty-input behavior, affected-row semantics, concurrency and real-database evidence. Transaction ownership remains in the calling Service.
