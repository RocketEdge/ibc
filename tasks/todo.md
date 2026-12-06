# tasks/todo.md — RocketEdge/ibc

- [x] Fork `IbcAlpha/IBC` into the organisation (2026-11-01)
- [x] Branch `brokersre` with FORK.md, SECURITY.md, CODEOWNERS, Dependabot, workflows, docs, agent contract
- [x] Release `3.24.2-rocketedge.1` byte-identical to upstream with SHA-256 checksums
- [ ] First `build.yml` run green (needs the IBKR installer download on the runner)
- [ ] First `verify-upstream.yml` run: class lists match
- [ ] Operator-gated: when a Gateway UI change breaks login, follow the patch policy in FORK.md

## Patch 1 — a Gateway dialog's text-pane message is logged (2026-12-06)

- [x] Patch, tests, docs; pull request #1 carries the evidence (issues are disabled)
- [ ] Independent review; green `build.yml`; merge
- [ ] Paper-gateway verification: the BrokerSRE paper soak logs in with this branch's `IBC.jar`
- [ ] Tag `3.24.2-rocketedge.2` (`release.yml`); check its Linux zip against upstream's: only `IBC.jar` differs
- [ ] The first real weekly expiry logs `Gateway dialog text: Connection to server failed: The security tokens ...` (2026-12-13 01:00 US/Eastern at the earliest)
- [ ] Owner decision: offer the patch to the IBC User Group
