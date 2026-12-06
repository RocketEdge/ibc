# tasks/todo.md — RocketEdge/ibc

- [x] Fork `IbcAlpha/IBC` into the organisation (2026-11-01)
- [x] Branch `brokersre` with FORK.md, SECURITY.md, CODEOWNERS, Dependabot, workflows, docs, agent contract
- [x] Release `3.24.2-rocketedge.1` byte-identical to upstream with SHA-256 checksums
- [ ] First `build.yml` run green (needs the IBKR installer download on the runner)
- [ ] First `verify-upstream.yml` run: class lists match
- [ ] Operator-gated: when a Gateway UI change breaks login, follow the patch policy in FORK.md

## Patch 1 — a Gateway dialog's text-pane message is logged (2026-12-06)

- [x] Patch, tests, docs; pull request #1 carries the evidence (issues are disabled)
- [x] Review of `f27eb95` fixed: user names masked as whole words in one pass, `[long-word]`, the
      handler's name supplier tested, the runner refuses a test that would never run, `*.sh`
      checked out LF (`.gitattributes`); 41 checks in three classes
- [x] Review of `efbe955` fixed: the marker is `[long-word]` (no space, so the cut drops it
      whole), names are folded like the text, the boundary before a name is judged by code
      point, the docs state what is known of the message pane (not its editability), no field
      is ever read; 48 checks in three classes
- [x] Follow-up on `7bf51ac`: `maskUserNames` skips an empty match (fail safe: it looped until
      out of memory), blank names pinned by `userNamePattern`'s contract, the probe's two
      accepted gaps recorded (L06, L07); 55 checks in three classes
- [x] Review of `25f8be3` (no defect): `getReadOnlyTexts` renamed `getMessageTexts` (it reads
      editable editor panes too), L08 recorded and pinned (a name with inner white space split
      by the read limit), L06 widened to look-alike forms; 56 checks in three classes
- [ ] Independent review; green `build.yml`; merge
- [ ] Paper-gateway verification: the BrokerSRE paper soak logs in with this branch's `IBC.jar`.
      `handleWindow`'s own wiring needs a real window, so no headless test covers it (mutants W1,
      handleWindow passes no user names, and W3, handleWindow logs no line, survive): the line
      appearing on a real dialog checks W3; W1 is checked only by reading `handleWindow` in review
      until a dialog that shows a configured user name is logged
- [ ] Tag `3.24.2-rocketedge.2` (`release.yml`); check its Linux zip against upstream's: only
      `IBC.jar` and `version` differ (`build.xml` writes `${ver}`, the tag, into `version`)
- [ ] The first real weekly expiry logs `Gateway dialog text: Connection to server failed: The security tokens ...` (at the earliest 2026-12-13 01:00 America/New_York (EST, UTC−5) = 2026-12-13 06:00 UTC = 2026-12-13 14:00 SGT (UTC+8))
- [ ] Owner decision: offer the patch to the IBC User Group
