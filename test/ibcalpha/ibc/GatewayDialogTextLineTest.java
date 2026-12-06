// This file is part of the RocketEdge maintenance fork of IBC (GPL-3.0-or-later).
// Added by RocketEdge on 2026-12-06 (GPL section 5(a) notice): tests for
// GatewayDialogHandler.dialogTextLine, the one line the handler logs for a Gateway dialog's
// text-pane message (docs/changes.md, 2026-12-06).

package ibcalpha.ibc;

import java.awt.Component;
import javax.swing.JPanel;
import javax.swing.JTextArea;

/**
 * Headless checks of {@link GatewayDialogHandler#dialogTextLine}. Run as a plain program, like
 * {@link SwingUtilsReadOnlyTextsTest}: one line per check, exit status 1 when any failed.
 *
 * <p>Why these cases: the handler runs on the Swing event thread, and any exception that leaves
 * a window handler ends IBC with UNHANDLED_EXCEPTION (TwsListener), which would stop a healthy
 * Gateway for an extra log line. So a failure while reading the dialog or the configured user
 * names must give a fixed line instead, and must never fall back to unmasked text.
 */
public final class GatewayDialogTextLineTest {

    private static int failures = 0;

    private GatewayDialogTextLineTest() {
    }

    /**
     * Runs every check and exits with status 1 when one failed.
     *
     * @param args ignored
     */
    public static void main(String[] args) {
        aPaneTextGivesOnePrefixedLineWithUserNamesMasked();
        noPaneTextGivesNoLine();
        aFailureWhileReadingTheDialogGivesAFixedLine();
        aFailureWhileReadingTheUserNamesGivesAFixedLineWithoutText();
        missingUserNamesStillGiveTheText();
        if (failures > 0) {
            System.out.println(failures + " check(s) failed");
            System.exit(1);
        }
        System.out.println("all checks passed");
    }

    private static void check(String name, String expected, String actual) {
        if (expected == null ? actual == null : expected.equals(actual)) {
            System.out.println("ok   " + name);
        } else {
            failures++;
            System.out.println("FAIL " + name + System.lineSeparator()
                    + "     expected: [" + expected + "]" + System.lineSeparator()
                    + "     actual:   [" + actual + "]");
        }
    }

    private static JPanel panelWithText(String text) {
        JPanel panel = new JPanel();
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        panel.add(area);
        return panel;
    }

    private static void aPaneTextGivesOnePrefixedLineWithUserNamesMasked() {
        check("a pane's text gives one prefixed line, user names masked",
                "Gateway dialog text: Session of [USERNAME] ended",
                GatewayDialogHandler.dialogTextLine(panelWithText("Session of synthuser2026 ended"),
                        () -> new String[] {"synthuser2026", ""}));
    }

    private static void noPaneTextGivesNoLine() {
        check("a dialog without pane text gives no line", null,
                GatewayDialogHandler.dialogTextLine(new JPanel(),
                        () -> new String[] {"synthuser2026"}));
    }

    private static void aFailureWhileReadingTheDialogGivesAFixedLine() {
        JPanel broken = new JPanel() {
            @Override
            public Component[] getComponents() {
                throw new IllegalStateException("component tree changed");
            }
        };
        check("a failure while reading the dialog gives a fixed line",
                "Gateway dialog text: unreadable (java.lang.IllegalStateException)",
                GatewayDialogHandler.dialogTextLine(broken, () -> new String[] {"synthuser2026"}));
    }

    private static void aFailureWhileReadingTheUserNamesGivesAFixedLineWithoutText() {
        check("a failure while reading the user names gives a fixed line, never the text",
                "Gateway dialog text: unreadable (java.lang.NullPointerException)",
                GatewayDialogHandler.dialogTextLine(panelWithText("Session of synthuser2026 ended"),
                        () -> {
                            throw new NullPointerException("no login manager");
                        }));
    }

    private static void missingUserNamesStillGiveTheText() {
        check("no configured user names still give the text",
                "Gateway dialog text: Connection to server failed",
                GatewayDialogHandler.dialogTextLine(panelWithText("Connection to server failed"),
                        () -> null));
    }
}
