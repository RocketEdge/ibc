# Change Log — RocketEdge/ibc

Append-only; newest first. Fields: Date, What changed, Result, What did NOT work / root cause,
Next step.

## Change History

### 2026-12-06 — Patch 1: a Gateway dialog's text-pane message is logged (3.24.2-rocketedge.2)

- **What changed:** `GatewayDialogHandler` also logs the text of the dialog's non-editable
  text components and editor panes (editable or not) as one line, `Gateway dialog text:
  <text>`, from the new `SwingUtils.getMessageTexts`: document text, at most 8,192 characters
  read per component, white space and control characters (Unicode line separators included)
  folded to one space, the user names IBC was configured with (API and FIX), folded the same
  way, masked as `[USERNAME]` where they stand as whole words (one pass over one alternation
  of the names and their full upper- and lower-case forms, longest first, case ignored, the
  character on each side judged by code point; an empty match masks nothing and is stepped
  over, so the masking loop ends for any pattern), a word over 1,000 characters shown as
  `[long-word]` (no space, so the cut keeps or drops it whole), never a text, password or
  formatted field (editable or not, whatever it holds), at most 1,000
  characters cut before a word (never inside one, so no name or id is shown in part). A
  RuntimeException while reading the names or the dialog logs `Gateway dialog text: unreadable
  (<exception class>)` instead, because anything a window handler throws ends IBC
  (TwsListener). The cold-restart decision is unchanged (labels only). Plain-Java headless
  tests (`test/`, not shipped) run through `test/run-tests.sh` in `build.yml` and
  `release.yml`; the runner stops with exit status 2 when a test file is not named
  `*Test.java` or there is none. `.gitattributes` checks every `*.sh` out with LF endings.
  Up to `25f8be3` the helper was `getReadOnlyTexts`, its test class `SwingUtilsReadOnlyTextsTest`
  and its constants `READ_ONLY_TEXTS_MAX_LENGTH` and `READ_ONLY_TEXT_READ_LIMIT`; they are now
  `getMessageTexts`, `SwingUtilsMessageTextsTest`, `MESSAGE_TEXTS_MAX_LENGTH` and
  `MESSAGE_TEXT_READ_LIMIT`, because the helper also reads editable editor panes.
- **Result:** 56 checks in three test classes pass (47 helper, 7 handler line, 2 runner). 52
  of 54 mutants each fail a check (each exclusion, fields editable or not, the read limit, each
  cut, the separator rules, the empty-text skip, the folding and its agreement with the word
  scan, the masking: names folded like the text, blank names left out, whole words, each
  boundary judged by code point and its character class, longest first, both case forms,
  Unicode case, one pass, the empty-match skip, its step and its end; the long word, its bound
  and its marker; both catches, the failure line, both configured names, both runner
  refusals; a name split by the read limit, pinned as L08 documents it). The two that survive
  (W1: `handleWindow` passes no names; W3: it logs no line) change `handleWindow`, which needs
  a real window that a headless test cannot create. The review's seeded fuzz oracle finds no
  mismatch in 20,000 inputs (14 on `efbe955`). Unverified on a real dialog until the next
  weekly expiry.
- **What did NOT work / root cause:** on 2026-12-06 a BrokerSRE paper gateway (IB Gateway
  10.50.1j) lost its session to IBKR's weekly token expiry and showed "Connection to server
  failed: The security tokens associated with your login credentials have expired ..."; IBC
  logged only `IBKR GATEWAY` and an empty line, because the message is not in a label and
  `getLabelTexts` reads labels only (a third party's static inspection of 10.50.1e found it in
  a non-editable `JTextPane` with an HTML editor kit; the component 10.50.1j uses and its
  editability have not been observed, so editor panes are read editable or not). The gateway
  stayed logged out behind the dialog for 19 minutes until an operator restarted it. Upstream
  reports the same: IbcAlpha/IBC#360, #361. IBC's own remedy was not enabled: `ibcstart.sh`
  relaunches after a cold restart without a bound, and the "Connection to server failed"
  prefix also carries reasons a login cannot fix; the BrokerSRE image ends the Gateway itself,
  within its restart budget (its ADR 0020). The pull request's review of `f27eb95` found: masking by
  substring mutilated IBKR's own words (a name `ken` turned "tokens" into `to[USERNAME]s`, so
  the classifier would miss the expiry), masked its own output again (`[[USERNAME]]`) and left
  the tail of an overlapping name (`[USERNAME]d`); one word over 1,000 characters emptied the
  whole line and stopped the read before the message pane; the runner passed when a test file
  was not named `*Test.java` (it compiled and never ran); a Windows checkout with
  `core.autocrlf=true` gave `run-tests.sh` CRLF endings, on which bash fails (`set: pipefail:
  invalid option name`); and mutants of the handler's name supplier (FIX name only) and of the
  space set survived every check. Whole-word masking has a cost (L05): a name glued to other
  letters or digits is not masked. The re-review of `efbe955` found: the marker `[long word]`
  held a space, so the cut, which never splits a word, could keep `[long` and drop `word]`
  (the review's seeded fuzz oracle: 14 of 20,000 lines ended so); names were trimmed with
  `String.trim()`, which removes only characters up to U+0020, while the text was folded, so
  a name ending in a no-break space or holding a tab never met the folded text and was logged
  unmasked; the boundary before a name was a lookbehind, which java.util.regex steps back one
  UTF-16 unit unless the pattern holds a supplementary character, so a name glued after
  U+1D400 was masked while one glued before it was not; and the docs called the Gateway's
  message pane read-only, which a third party read from 10.50.1e and no one here observed.
  A mutant that let a blank name through showed that `maskUserNames` never ended on an empty
  match: `find` returns it at the same index again, and each pass appended a mask until the
  `StringBuilder` overflowed (a check with an empty pattern died with an OutOfMemoryError
  after 16 s). `userNamePattern` never builds such a pattern, but the loop runs on the event
  dispatch thread, where a hang would stall IBC's window handling, so an empty match is now
  skipped like a name glued to a word before it. With that skip an empty alternative masks
  nothing, so the masked text no longer showed whether a blank name was left out (both
  blank-name mutants survived): a check now asserts `userNamePattern`'s own contract (no
  pattern for names that fold to nothing). The probe's two remaining findings are accepted
  and recorded: no Unicode normalisation of names (L06) and a component's own trailing ` |`
  dropped by the cut (L07). The review of `25f8be3` found no defect; it found that the read
  limit cuts a component before the masking, so a name with inner white space split by that
  cut logs its first word (recorded as L08, with a check that pins it; a name that follows
  IBKR's rules has no white space), and that L06 left out look-alike forms (fullwidth,
  mathematical alphanumerics, invisible characters inside a name), which NFC does not fix
  either.
- **Next step:** paper-gateway verification (the BrokerSRE paper soak logs in with the patched
  IBC), then tag `3.24.2-rocketedge.2`; the first real expiry afterwards confirms the line.
  `handleWindow`'s own wiring (the names it passes, the line it logs) has no headless test: the
  line on a real dialog checks that it is logged; the names it passes are checked by review.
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
