# Change Log — RocketEdge/ibc

Append-only; newest first. Fields: Date, What changed, Result, What did NOT work / root cause,
Next step.

## Change History

### 2026-12-06 — Patch 1: a Gateway dialog's text-pane message is logged (3.24.2-rocketedge.2)

- **What changed:** `GatewayDialogHandler` also logs the text of the dialog's read-only text
  components (and of an editor pane, editable or not) as one line, `Gateway dialog text:
  <text>`, from the new `SwingUtils.getReadOnlyTexts`: document text, at most 8,192 characters
  read per component, white space and control characters (Unicode line separators included)
  folded to one space, the user names IBC was configured with masked as `[USERNAME]`, never a
  text, password or formatted field, at most 1,000 characters cut before a word (never inside
  one, so no name or id is shown in part). A failure while reading the names or the dialog logs
  `Gateway dialog text: unreadable (<exception class>)` instead, because anything a window
  handler throws ends IBC (TwsListener). The cold-restart decision is unchanged (labels only).
  Plain-Java headless tests (`test/`, not shipped) run through `test/run-tests.sh` in
  `build.yml` and `release.yml`.
- **Result:** 21 checks in two test classes pass; 20 mutants of the two classes (each exclusion,
  the read limit, each cut, the dangling separator, the empty-text skip, the folding, the
  masking, both catches, the failure line) each fail a check.
  Unverified on a real dialog until the next weekly expiry.
- **What did NOT work / root cause:** on 2026-12-06 a BrokerSRE paper gateway (IB Gateway
  10.50.1j) lost its session to IBKR's weekly token expiry and showed "Connection to server
  failed: The security tokens associated with your login credentials have expired ..."; IBC
  logged only `IBKR GATEWAY` and an empty line, because Gateway 10.50 puts the message in a
  read-only `JTextPane` (HTML) and `getLabelTexts` reads labels only. The gateway stayed logged
  out behind the dialog for 19 minutes until an operator restarted it. Upstream reports the
  same: IbcAlpha/IBC#360, #361. IBC's own remedy was not enabled: `ibcstart.sh` relaunches after
  a cold restart without a bound, and the "Connection to server failed" prefix also carries
  reasons a login cannot fix; the BrokerSRE image ends the Gateway itself, within its restart
  budget (its ADR 0020).
- **Next step:** paper-gateway verification (the BrokerSRE paper soak logs in with the patched
  IBC), then tag `3.24.2-rocketedge.2`; the first real expiry afterwards confirms the line.
  Offering the patch to the IBC User Group is the owner's decision (`tasks/todo.md`). Issues
  are disabled on this repository, so the pull request carries the evidence FORK.md asks of an
  issue (FORK.md and the agent contract now say so).

### 2026-11-01 — Fork bootstrapped; 3.24.2 re-released byte-identical

- **What changed:** Forked the archived `IbcAlpha/IBC` into `RocketEdge/ibc`; added branch
  `brokersre` (default) with `FORK.md`, security policy, CODEOWNERS, Dependabot, `build.yml`,
  `release.yml`, `verify-upstream.yml`, docs mandate and agent contract files; re-released
  upstream's 3.24.2 zips unchanged as `3.24.2-rocketedge.1` with SHA-256 checksums.
- **Result:** SHA-256 of the re-released artefacts: Linux
  `cc097ca1dfa75413a5fbe02e4743050af15f3308eb6a97c769b3cff9850c80c5`, macOS
  `2449ef36d758ea56c6ca15fc6b6c4cbe626c8f0a95e36f6455c717ee390add93`, Windows
  `ba8e95f61f3c7c252620baef41e550c6aab98f6034179156e11a9a1623fdd892`.
- **What did NOT work / root cause:** the upstream `.gitignore` pattern `.*` would have hidden
  `.github/` from git; a `!.github/` negation was added. The build cannot be reproduced byte for
  byte because Ant's jar and zip tasks stamp file times; the weekly verification therefore
  compares class lists, not bytes (`docs/limitations.md`).
- **Next step:** nothing until a Gateway UI change breaks login; then a patch per the policy.
