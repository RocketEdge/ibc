// This file is part of the RocketEdge maintenance fork of IBC (GPL-3.0-or-later).
// Added by RocketEdge on 2026-12-06 (GPL section 5(a) notice): tests for
// SwingUtils.getReadOnlyTexts, which GatewayDialogHandler uses to log the text of a
// Gateway dialog whose message is in a text pane, not a label (docs/changes.md, 2026-12-06).

package ibcalpha.ibc;

import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.text.BadLocationException;
import javax.swing.text.PlainDocument;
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
 * return that text as one plain line, must never return what a person types (a text field, a
 * password field, an editable text area), must never return a configured username, and must
 * never show a word cut in part (a cut username or account id would leak past the masking and
 * past the downstream redaction, which recognises whole identifiers only).
 */
public final class SwingUtilsReadOnlyTextsTest {

    private static final String USER = "synthuser2026";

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
        editableTextAreasAreLeftOutButEditorPanesAreRead();
        textPasswordAndFormattedFieldsAreLeftOut();
        labelsAreLeftOut();
        severalComponentsAreJoinedInOrder();
        emptyTextsAreLeftOut();
        nothingToReadGivesAnEmptyString();
        controlCharactersAndLineSeparatorsBecomeOneSpace();
        userNamesAreMaskedWhateverTheirCase();
        blankUserNamesMaskNothingAndNamesAreLiteral();
        theResultIsCutAtAWordBoundaryWithin1000Characters();
        aCutAfterASeparatorDropsTheSeparator();
        aSingleWordLongerThanTheCapIsLeftOut();
        aWordCutAtTheReadLimitIsLeftOut();
        aLongDocumentIsReadOnlyUpToTheLimit();
        aComponentThatCannotBeReadIsLeftOut();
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

    private static JTextArea readOnlyArea(String text) {
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        return area;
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

    private static void editableTextAreasAreLeftOutButEditorPanesAreRead() {
        JPanel panel = new JPanel();
        panel.add(new JTextArea("typed by a person"));
        JTextPane editablePane = new JTextPane();
        editablePane.setText("a message pane left editable");
        panel.add(editablePane);
        check("an editable text area is left out; an editor pane is read even when editable",
                "a message pane left editable", SwingUtils.getReadOnlyTexts(panel));
    }

    private static void textPasswordAndFormattedFieldsAreLeftOut() {
        JPanel panel = new JPanel();
        JTextField userName = new JTextField("someuser");
        userName.setEditable(false);
        panel.add(userName);
        JPasswordField password = new JPasswordField("not-a-real-secret");
        password.setEditable(false);
        panel.add(password);
        JFormattedTextField formatted = new JFormattedTextField("formatted");
        formatted.setEditable(false);
        panel.add(formatted);
        check("text, password and formatted fields are left out, even read-only", "",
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
        panel.add(readOnlyArea("first\n   line"));
        JPanel inner = new JPanel();
        inner.add(readOnlyHtmlPane("<html><body><p>second</p></body></html>"));
        panel.add(inner);
        check("several components are joined in order", "first line | second",
                SwingUtils.getReadOnlyTexts(panel));
    }

    private static void emptyTextsAreLeftOut() {
        // The blank comes after a text, where keeping it would add a separator.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("text"));
        panel.add(readOnlyArea(" \n\t "));
        panel.add(readOnlyArea("more"));
        panel.add(readOnlyArea(""));
        check("empty texts are left out", "text | more", SwingUtils.getReadOnlyTexts(panel));
    }

    private static void nothingToReadGivesAnEmptyString() {
        check("a container without text components gives an empty string", "",
                SwingUtils.getReadOnlyTexts(new JPanel()));
    }

    private static void controlCharactersAndLineSeparatorsBecomeOneSpace() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("a" + (char) 0x85 + "b" + (char) 0x2028 + "c" + (char) 0x2029
                + "d" + (char) 0x00 + "e" + (char) 0x0B + "f\r\n\tg" + (char) 0x1B + (char) 0x7F
                + "h"));
        check("control characters and Unicode line separators become one space",
                "a b c d e f g h", SwingUtils.getReadOnlyTexts(panel));
    }

    private static void userNamesAreMaskedWhateverTheirCase() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("Welcome " + USER.toUpperCase() + ", user " + USER + "."));
        panel.add(readOnlyArea("FIX user fixsynth9"));
        check("user names are masked whatever their case",
                "Welcome [USERNAME], user [USERNAME]. | FIX user [USERNAME]",
                SwingUtils.getReadOnlyTexts(panel, USER, "fixsynth9"));
    }

    private static void blankUserNamesMaskNothingAndNamesAreLiteral() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("axb and a.b stay apart"));
        check("blank or missing user names mask nothing; a name is matched literally",
                "axb and [USERNAME] stay apart",
                SwingUtils.getReadOnlyTexts(panel, null, "", "  ", "a.b"));
    }

    private static void theResultIsCutAtAWordBoundaryWithin1000Characters() {
        // 497 words "y" fill 993 characters plus a space; the next word straddles character
        // 1000, so it must go whole, not in part.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("y ".repeat(497) + "DUX000000tail and more"));
        check("the result is cut at a word boundary within 1000 characters",
                "y ".repeat(497).trim(), SwingUtils.getReadOnlyTexts(panel));
    }

    private static void aCutAfterASeparatorDropsTheSeparator() {
        // 993 characters, the separator (to 996), then a word that straddles character 1000.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("y ".repeat(497).trim()));
        panel.add(readOnlyArea("DUX000000tail"));
        check("a cut right after a separator drops the separator too",
                "y ".repeat(497).trim(), SwingUtils.getReadOnlyTexts(panel));
    }

    private static void aSingleWordLongerThanTheCapIsLeftOut() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("x".repeat(1500)));
        check("a single word longer than 1000 characters is left out", "",
                SwingUtils.getReadOnlyTexts(panel));
    }

    private static void aWordCutAtTheReadLimitIsLeftOut() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea(" ".repeat(SwingUtils.READ_ONLY_TEXT_READ_LIMIT - 2) + USER));
        check("a word cut at the per-component read limit is left out", "",
                SwingUtils.getReadOnlyTexts(panel));
    }

    /** A document that remembers the longest text a reader asked it for. */
    private static final class ReadRecordingDocument extends PlainDocument {
        private int longestRead = 0;

        @Override
        public String getText(int offset, int length) throws BadLocationException {
            longestRead = Math.max(longestRead, length);
            return super.getText(offset, length);
        }
    }

    private static void aLongDocumentIsReadOnlyUpToTheLimit() {
        // The read runs on the event dispatch thread: a huge document must not be read whole.
        ReadRecordingDocument document = new ReadRecordingDocument();
        JTextArea area = new JTextArea(document);
        area.setText("word ".repeat(SwingUtils.READ_ONLY_TEXT_READ_LIMIT));
        area.setEditable(false);
        JPanel panel = new JPanel();
        panel.add(area);
        document.longestRead = 0;
        SwingUtils.getReadOnlyTexts(panel);
        check("a long document is read only up to the limit (plus one character)",
                String.valueOf(SwingUtils.READ_ONLY_TEXT_READ_LIMIT + 1),
                String.valueOf(document.longestRead));
    }

    private static void aComponentThatCannotBeReadIsLeftOut() {
        JPanel panel = new JPanel();
        PlainDocument broken = new PlainDocument() {
            @Override
            public String getText(int offset, int length) throws BadLocationException {
                throw new IllegalStateException("cannot read");
            }
        };
        JTextArea unreadable = new JTextArea(broken);
        unreadable.setEditable(false);
        panel.add(unreadable);
        PlainDocument nullText = new PlainDocument() {
            @Override
            public String getText(int offset, int length) {
                return null;
            }
        };
        JTextArea empty = new JTextArea(nullText);
        empty.setEditable(false);
        panel.add(empty);
        panel.add(readOnlyArea("still read"));
        check("a component whose document throws or gives null is left out", "still read",
                SwingUtils.getReadOnlyTexts(panel));
    }
}
