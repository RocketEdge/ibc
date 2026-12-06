// This file is part of the RocketEdge maintenance fork of IBC (GPL-3.0-or-later).
// Added by RocketEdge on 2026-12-06 (GPL section 5(a) notice): tests for
// GatewayDialogHandler.dialogTextLine, the one line the handler logs for a Gateway dialog's
// text-pane message (docs/changes.md, 2026-12-06).

package ibcalpha.ibc;

import java.awt.Component;
import java.util.Arrays;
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
        theConfiguredUserNamesAreTheApiAndTheFixUserName();
        unreadSettingsGiveTheFixedLineThroughTheHandlersSupplier();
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
                            throw new NullPointerException("settings not read yet");
                        }));
    }

    private static void missingUserNamesStillGiveTheText() {
        check("no configured user names still give the text",
                "Gateway dialog text: Connection to server failed",
                GatewayDialogHandler.dialogTextLine(panelWithText("Connection to server failed"),
                        () -> null));
    }

    /**
     * The handler masks the names {@code configuredUserNames} gives, so a name it left out would
     * reach the log unmasked: pin both, from a login manager holding synthetic names (the
     * four-argument constructor takes FIX user name, FIX password, API user name, API password
     * and reads no settings). The default login manager is restored afterwards.
     */
    private static void theConfiguredUserNamesAreTheApiAndTheFixUserName() {
        LoginManager.initialise(new DefaultLoginManager("fixsynth2026", "x", "apisynth2026", "y"));
        try {
            check("the configured user names are the API and the FIX user name",
                    "[apisynth2026, fixsynth2026]",
                    Arrays.toString(GatewayDialogHandler.configuredUserNames()));
        } finally {
            LoginManager.setDefault();
        }
    }

    /**
     * The realistic failure of the handler's own name supplier: the default login manager reads
     * IBC's settings, and before IBC has read them {@code Settings.settings()} is null (no test
     * here initialises it). The line must then be the fixed one, never the unmasked text.
     */
    private static void unreadSettingsGiveTheFixedLineThroughTheHandlersSupplier() {
        LoginManager.setDefault();
        check("unread settings give the fixed line through the handler's own name supplier",
                "Gateway dialog text: unreadable (java.lang.NullPointerException)",
                GatewayDialogHandler.dialogTextLine(panelWithText("Session of synthuser2026 ended"),
                        GatewayDialogHandler::configuredUserNames));
    }
}
