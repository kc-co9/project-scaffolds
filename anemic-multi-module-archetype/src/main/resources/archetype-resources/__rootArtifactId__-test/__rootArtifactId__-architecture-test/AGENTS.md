# Test Module Guide

Read [architecture](../../ARCHITECTURE.md) and [test conventions](../../docs/references/UNIT_TEST_GUIDE.md). Keep architecture checks in architecture-test and HTTP journeys in e2e-test. Server modules own startup and local unit tests. Do not add load/HA modules before an executable workload or topology exists.

Run `bash scripts/verify.sh architecture` from the repository root. Full includes both test modules. Report external integration gaps explicitly.
