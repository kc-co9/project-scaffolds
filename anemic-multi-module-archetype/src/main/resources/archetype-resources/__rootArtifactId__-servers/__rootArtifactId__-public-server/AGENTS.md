# public-server Agent Guide

## Ownership

Own public Controllers, Services and DTOs. Controllers delegate to Services; Services own business rules, orchestration and transactions; DAO/Mapper owns data access. Entities are data carriers.

Read [root architecture](../../ARCHITECTURE.md) before changing module dependencies. Read [module usage](README.md) before changing contracts or configuration. Root agent rules remain applicable.

## Verification

Run from the repository root:

```bash
bash scripts/verify.sh module ${rootArtifactId}-public-server
```

For an aggregator-only change use `bash scripts/verify.sh drift`; when dependencies or multiple owners change use `bash scripts/verify.sh full` before completion. Record actual failures and evidence gaps in the active execution plan.

## Anemic architecture checks

Place HTTP adapters in controller, business logic in service, and data access in repository.dao or repository.mapper. Use repository.entity for persistent data carriers. Run `bash scripts/verify.sh architecture` after layer or dependency changes. Architecture checks enforce package dependencies, not transaction correctness or entity behavior.

Read [DAO conventions](../../docs/references/DAO_GUIDE.md) before changing persistence calls or transaction boundaries. Services interpret missing rows, version conflicts and idempotency according to the use case; database constraints enforce concurrent uniqueness.
