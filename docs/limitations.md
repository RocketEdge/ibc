# Limitations

| # | Limitation | What resolves it |
|---|---|---|
| L01 | Builds are not byte-reproducible: Ant stamps jar and zip entries with build time. `verify-upstream.yml` compares class names instead (sizes differ by design from Patch 1 on; a patch that adds a class must update the comparison). | Add `modificationtime` to the jar/zip tasks as a declared patch if byte identity is ever required. |
| L02 | The build classpath needs the IB Gateway jars, fetched from IBKR's unversioned stable URL at build time; a Gateway release that changes the jar layout can break compilation without any change here. | Pin the installer SHA-256 from the BrokerSRE archive once it exists; watch `build.yml`. |
| L03 | No paper or live login is exercised in CI; a Gateway UI change is only detected when the BrokerSRE sandbox or a client gateway fails to log in. | The BrokerSRE regression suite on the paper environment (operator-gated). |
| L04 | Upstream intended an IBC 4.0 that never shipped; outstanding upstream issues remain open with no maintainer. | Triage upstream's open issues when a patch is needed; nothing proactive. |
| L05 | Patch 1 logs a dialog's message only while the Gateway keeps it in a Swing text component (10.50: a read-only `JTextPane`); a message drawn another way (a browser view, custom painting) is logged as before, labels only. The test builds the components itself; no real dialog has been logged yet. User names are masked only as IBC was configured with them (API and FIX); other identifiers a dialog shows (an account id) are left to the BrokerSRE image's redaction, and upstream's label echo on the line before is not masked. | The first real weekly expiry on `3.24.2-rocketedge.2`; then a fixture from that log. |
