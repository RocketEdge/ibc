# Architecture

## IBC process model (as shipped by upstream)

```mermaid
flowchart LR
  start["gatewaystart.sh / ibcstart.sh"] --> ibc["IBC (Java, ibcalpha.ibc.IbcGateway)"]
  ibc -- "launches in-process" --> gw["IB Gateway (Java Swing UI)"]
  ibc -- "watches dialogs by title, fills login, clicks buttons" --> gw
  cfg["config.ini"] --> ibc
  cmd["Command server (TCP, CommandServerPort)\nSTOP RESTART PAUSE RECONNECTDATA RECONNECTACCOUNT ENABLEAPI EXIT"] --> ibc
  gw -- "TWS API socket 4001/4002" --> api["API clients"]
```

## Fork and patch flow

```mermaid
flowchart LR
  up["IbcAlpha/IBC master (archived 2026-09-01)"] --> master["RocketEdge/ibc master (verbatim)"]
  master --> br["brokersre branch (default): FORK.md, docs, workflows, patches"]
  br -- "tag <upstream>-rocketedge.N" --> rel["release.yml: ant dist, SHA-256, cosign, provenance"]
  rel --> img["brokersre-ib-gateway image (versions.json pins IBC sha256)"]
  br -- weekly --> verify["verify-upstream.yml: class list == upstream 3.24.2"]
```

The build needs the IB Gateway jars on the classpath (`IBC_BIN`); CI downloads the current
stable installer from IBKR for that purpose only. No IBKR binary is redistributed from here.

## Patches on `brokersre`

| # | Release | Classes | What it changes | Evidence |
|---|---|---|---|---|
| 1 | `3.24.2-rocketedge.2` | `GatewayDialogHandler`, `SwingUtils` | Logs the text of a `Gateway` dialog's non-editable text components and editor panes, editable or not (the editability of 10.50's message pane has not been observed; `docs/limitations.md` L05), as `Gateway dialog text: <text>`: one line, at most 1,000 characters cut before a word, a word longer than that shown as `[long-word]`, configured user names (API and FIX) folded like the text and masked as `[USERNAME]` where they stand as whole words (one pass, longest first, case ignored, word characters judged by code point, so IBKR's own words stay intact), never a text, password or formatted field. A RuntimeException while reading logs `Gateway dialog text: unreadable (<exception class>)` and never leaves the handler. IBC's decision is unchanged | `docs/changes.md` (2026-12-06); tests `test/ibcalpha/ibc/SwingUtilsReadOnlyTextsTest.java`, `GatewayDialogTextLineTest.java` |

```mermaid
flowchart LR
  pane["each non-editable text component<br/>or editor pane (never a field)"] --> read["read at most 8,192 chars;<br/>drop a word the limit cuts"]
  read --> fold["fold white space and<br/>control characters to one space"]
  fold --> mask["mask configured user names<br/>(whole words, one pass)"]
  mask --> long["word over 1,000 chars<br/>becomes [long-word]"]
  long --> join["join non-empty texts with ' | ';<br/>cut the line at 1,000 chars before a word"]
  join --> line["Gateway dialog text: ...<br/>(or ... unreadable (class))"]
```

Tests live in `test/` (plain Java, run headless by `test/run-tests.sh`, which `build.yml` and
`release.yml` call); they are not part of the jar or the zips. The runner stops with exit status
2 before compiling when a `.java` file under `test/` is not named `*Test.java` or when there is
none, so no test compiles and then silently never runs (`test/RunTestsScriptTest.java`).
`.gitattributes` checks every `*.sh` out with LF endings, also on a Windows host.
