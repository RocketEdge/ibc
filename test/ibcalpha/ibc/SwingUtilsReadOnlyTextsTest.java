// This file is part of the RocketEdge maintenance fork of IBC (GPL-3.0-or-later).
// Added by RocketEdge on 2026-12-06 (GPL section 5(a) notice): tests for
// SwingUtils.getReadOnlyTexts, which GatewayDialogHandler uses to log the text of a
// Gateway dialog whose message is in a text pane, not a label (docs/changes.md, 2026-12-06).

package ibcalpha.ibc;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.text.html.HTMLEditorKit;

/**
 * Headless checks of {@link SwingUtils#getReadOnlyTexts}. Run as a plain program (no test
 * framework, so the fork's build gains no dependency): it prints one line per check and exits
 * with status 1 when any check fails. Only lightweight Swing components are created, inside a
 * {@link JPanel}, so it runs with {@code -Djava.awt.headless=true} and without a display.
 *
 * <p>Why these cases: Gateway 10.50 shows "Connection to server failed: The security tokens
 * ... have expired" in a read-only {@code JTextPane} with an HTML editor kit inside a
 * {@code JOptionPane}; IBC 3.24.2 read labels only and logged nothing of it. The helper must
 * return that text as one plain line, and must never return what a person types (a text field,
 * a password field, any editable component).
 */
public final class SwingUtilsReadOnlyTextsTest {

    private static int failures = 0;

    private SwingUtilsReadOnlyTextsTest() {
    }

    /**
     * Runs every check and exits with status 1 when one failed.
     *
     * @param args ignored
     */
    public static void main(String[] args) {
        htmlTextPaneGivesItsPlainTextOnOneLine();
        editableComponentsAreLeftOut();
        textFieldsAndPasswordFieldsAreLeftOut();
        labelsAreLeftOut();
        severalComponentsAreJoinedInOrder();
        emptyTextsAreLeftOut();
        nothingToReadGivesAnEmptyString();
        theResultIsCappedAt1000Characters();
        if (failures > 0) {
            System.out.println(failures + " check(s) failed");
            System.exit(1);
        }
        System.out.println("all checks passed");
    }

    private static void check(String name, String expected, String actual) {
        if (expected.equals(actual)) {
            System.out.println("ok   " + name);
        } else {
            failures++;
            System.out.println("FAIL " + name + System.lineSeparator()
                    + "     expected: [" + expected + "]" + System.lineSeparator()
                    + "     actual:   [" + actual + "]");
        }
    }

    private static JTextPane readOnlyHtmlPane(String html) {
        JTextPane pane = new JTextPane();
        pane.setEditorKit(new HTMLEditorKit());
        pane.setText(html);
        pane.setEditable(false);
        return pane;
    }

    private static void htmlTextPaneGivesItsPlainTextOnOneLine() {
        JPanel panel = new JPanel();
        panel.add(new JLabel("IBKR GATEWAY"));
        panel.add(readOnlyHtmlPane("<html><body>Connection to server failed: The security tokens"
                + " associated with your login credentials have expired (routinely) in accordance"
                + " with our security protocols.<br><br>Please manually enter your username and"
                + " password to access IBKR Gateway.<br><a href=\"https://example.invalid/\">Auto"
                + " Restart Information</a></body></html>"));
        check("an HTML text pane gives its plain text on one line",
                "Connection to server failed: The security tokens associated with your login"
                + " credentials have expired (routinely) in accordance with our security"
                + " protocols. Please manually enter your username and password to access IBKR"
                + " Gateway. Auto Restart Information",
                SwingUtils.getReadOnlyTexts(panel));
    }

    private static void editableComponentsAreLeftOut() {
        JPanel panel = new JPanel();
        JTextPane editablePane = new JTextPane();
        editablePane.setText("typed by a person");
        panel.add(editablePane);
        JTextArea editableArea = new JTextArea("also typed");
        panel.add(editableArea);
        check("editable components are left out", "", SwingUtils.getReadOnlyTexts(panel));
    }

    private static void textFieldsAndPasswordFieldsAreLeftOut() {
        JPanel panel = new JPanel();
        JTextField userName = new JTextField("someuser");
        userName.setEditable(false);
        panel.add(userName);
        JPasswordField password = new JPasswordField("not-a-real-secret");
        password.setEditable(false);
        panel.add(password);
        check("text fields and password fields are left out, even read-only", "",
                SwingUtils.getReadOnlyTexts(panel));
    }

    private static void labelsAreLeftOut() {
        JPanel panel = new JPanel();
        panel.add(new JLabel("IBKR GATEWAY"));
        check("labels are left out (IBC already logs them)", "",
                SwingUtils.getReadOnlyTexts(panel));
    }

    private static void severalComponentsAreJoinedInOrder() {
        JPanel panel = new JPanel();
        JTextArea first = new JTextArea("first\n   line");
        first.setEditable(false);
        panel.add(first);
        JPanel inner = new JPanel();
        inner.add(readOnlyHtmlPane("<html><body><p>second</p></body></html>"));
        panel.add(inner);
        check("several components are joined in order", "first line | second",
                SwingUtils.getReadOnlyTexts(panel));
    }

    private static void emptyTextsAreLeftOut() {
        JPanel panel = new JPanel();
        JTextArea blank = new JTextArea(" \n\t ");
        blank.setEditable(false);
        panel.add(blank);
        JTextArea text = new JTextArea("text");
        text.setEditable(false);
        panel.add(text);
        check("empty texts are left out", "text", SwingUtils.getReadOnlyTexts(panel));
    }

    private static void nothingToReadGivesAnEmptyString() {
        check("a container without text components gives an empty string", "",
                SwingUtils.getReadOnlyTexts(new JPanel()));
    }

    private static void theResultIsCappedAt1000Characters() {
        JPanel panel = new JPanel();
        JTextArea longText = new JTextArea("x".repeat(1500));
        longText.setEditable(false);
        panel.add(longText);
        check("the result is capped at 1000 characters", "x".repeat(1000),
                SwingUtils.getReadOnlyTexts(panel));
    }
}
