# Manager Agent Guide

Read the root AGENTS.md, ARCHITECTURE.md and this module's README before adding an integration.

Own external HTTP/SDK and technical adapters. Depend on common and required framework libraries, not Server implementations. Keep business rules, authorization decisions and cross-DAO transactions in the owning Server service. Let Server services coordinate manager and persistence.

For each real integration, define timeouts, resource ownership, failure mapping, retry limits and idempotency. Test success and failure paths without production credentials. Keep vendor SDK types out of public HTTP contracts.

Validate from the project root with `bash scripts/verify.sh module ${rootArtifactId}-manager`, then full for integrated changes. This extension point currently has no runtime integration or tests; build-only is not integration acceptance.
