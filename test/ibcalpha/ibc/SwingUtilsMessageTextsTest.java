// This file is part of the RocketEdge maintenance fork of IBC (GPL-3.0-or-later).
// Added by RocketEdge on 2026-12-06 (GPL section 5(a) notice): tests for
// SwingUtils.getMessageTexts, which GatewayDialogHandler uses to log the text of a
// Gateway dialog whose message is in a text pane, not a label (docs/changes.md, 2026-12-06).

package ibcalpha.ibc;

import java.util.regex.Pattern;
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
 * Headless checks of {@link SwingUtils#getMessageTexts} and its masking helpers
 * ({@link SwingUtils#maskUserNames} on its own too). Run as a plain program (no test
 * framework, so the fork's build gains no dependency): it prints one line per check and exits
 * with status 1 when any check fails. Only lightweight Swing components are created, inside a
 * {@link JPanel}, so it runs with {@code -Djava.awt.headless=true} and without a display.
 *
 * <p>Why these cases: on 2026-12-06 Gateway 10.50.1j showed "Connection to server failed: The
 * security tokens ... have expired" in a dialog whose only labels were its header and an empty
 * one, and IBC 3.24.2, which reads labels only, logged nothing of it. A third party's static
 * inspection of 10.50.1e found the message in a non-editable {@code JTextPane} with an HTML
 * editor kit; the component 10.50.1j uses and its editability have not been observed, so editor
 * panes are read editable or not. The helper must return that text as one plain line, must
 * never return what a person types (a text, password or formatted field, editable or not,
 * whatever it holds; an editable text area), must mask a configured user name wherever it stands as
 * a whole word while leaving IBKR's own words intact (the BrokerSRE supervisor matches the expiry
 * phrase), must never show a word cut in part (a cut username or account id would leak past the
 * masking and past the downstream redaction, which recognises whole identifiers only), and must
 * never let one overlong word empty the line.
 */
public final class SwingUtilsMessageTextsTest {

    private static final String USER = "synthuser2026";

    private static int failures = 0;

    private SwingUtilsMessageTextsTest() {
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
        fieldsAreNeverReadEditableOrNotWhateverTheyHold();
        labelsAreLeftOut();
        severalComponentsAreJoinedInOrder();
        emptyTextsAreLeftOut();
        nothingToReadGivesAnEmptyString();
        controlCharactersAndLineSeparatorsBecomeOneSpace();
        userNamesAreMaskedWhateverTheirCase();
        blankUserNamesMaskNothingAndNamesAreLiteral();
        aNameInsideAWordIsNotMasked();
        aNameAtTheStartOrEndOfAWordOrGluedToDigitsIsNotMasked();
        aNameThatIsAWordOfTheExpiryPhraseIsMaskedThere();
        overlappingNamesLeaveNoTailInEitherOrder();
        theLongerOfTwoNamesThatStartAlikeWinsWhole();
        theMaskIsNeverMaskedAgain();
        theWordBoundaryIsJudgedByCodePointOnBothSides();
        aNameIsFoldedLikeTheText();
        anEmptyMatchMasksNothingAndNeverHangs();
        namesThatFoldToNothingBuildNoPattern();
        aNamesFullUpperCaseFormIsMasked();
        aNamesFullLowerCaseFormIsMasked();
        nonAsciiLettersAreMatchedInAnyCase();
        theResultIsCutAtAWordBoundaryWithin1000Characters();
        aCutAfterASeparatorDropsTheSeparator();
        anUncutLineKeepsATrailingSeparatorOfItsOwn();
        theFoldingAndTheWordBoundariesAgreeOnEveryBmpCharacter();
        aWordLongerThanTheCapIsShownAsAFixedText();
        aLongWordDoesNotHideLaterComponents();
        aLongWordMarkerAcrossTheCapGoesWhole();
        aWordOfExactlyTheCapIsKept();
        aWordCutAtTheReadLimitIsLeftOut();
        aNameWithInnerSpaceSplitByTheReadLimitLeavesItsFirstWord();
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
                SwingUtils.getMessageTexts(panel));
    }

    private static void editableTextAreasAreLeftOutButEditorPanesAreRead() {
        JPanel panel = new JPanel();
        panel.add(new JTextArea("typed by a person"));
        JTextPane editablePane = new JTextPane();
        editablePane.setText("a message pane left editable");
        panel.add(editablePane);
        check("an editable text area is left out; an editor pane is read even when editable",
                "a message pane left editable", SwingUtils.getMessageTexts(panel));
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
                SwingUtils.getMessageTexts(panel));
    }

    private static void fieldsAreNeverReadEditableOrNotWhateverTheyHold() {
        // A field holds what a person types (a user name, a password): never logged, editable or
        // not, even when it holds the very phrase the BrokerSRE supervisor looks for.
        JPanel panel = new JPanel();
        for (boolean editable : new boolean[] {true, false}) {
            JTextField field = new JTextField(EXPIRY);
            field.setEditable(editable);
            panel.add(field);
            JPasswordField password = new JPasswordField(EXPIRY);
            password.setEditable(editable);
            panel.add(password);
            JFormattedTextField formatted = new JFormattedTextField(EXPIRY);
            formatted.setEditable(editable);
            panel.add(formatted);
        }
        check("text, password and formatted fields are never read, editable or not, whatever they hold",
                "", SwingUtils.getMessageTexts(panel));
    }

    private static void labelsAreLeftOut() {
        JPanel panel = new JPanel();
        panel.add(new JLabel("IBKR GATEWAY"));
        check("labels are left out (IBC already logs them)", "",
                SwingUtils.getMessageTexts(panel));
    }

    private static void severalComponentsAreJoinedInOrder() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("first\n   line"));
        JPanel inner = new JPanel();
        inner.add(readOnlyHtmlPane("<html><body><p>second</p></body></html>"));
        panel.add(inner);
        check("several components are joined in order", "first line | second",
                SwingUtils.getMessageTexts(panel));
    }

    private static void emptyTextsAreLeftOut() {
        // The blank comes after a text, where keeping it would add a separator.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("text"));
        panel.add(readOnlyArea(" \n\t "));
        panel.add(readOnlyArea("more"));
        panel.add(readOnlyArea(""));
        check("empty texts are left out", "text | more", SwingUtils.getMessageTexts(panel));
    }

    private static void nothingToReadGivesAnEmptyString() {
        check("a container without text components gives an empty string", "",
                SwingUtils.getMessageTexts(new JPanel()));
    }

    private static void controlCharactersAndLineSeparatorsBecomeOneSpace() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("a" + (char) 0x85 + "b" + (char) 0x2028 + "c" + (char) 0x2029
                + "d" + (char) 0x00 + "e" + (char) 0x0B + "f\r\n\tg" + (char) 0x1B + (char) 0x7F
                + "h"));
        check("control characters and Unicode line separators become one space",
                "a b c d e f g h", SwingUtils.getMessageTexts(panel));
    }

    private static void userNamesAreMaskedWhateverTheirCase() {
        // The mixed-case form matters: the all-upper and all-lower forms are also masked as
        // literal alternatives, so only a mixed case proves that matching ignores case.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("Welcome " + USER.toUpperCase() + ", user " + USER + " (SynthUser2026)."));
        panel.add(readOnlyArea("FIX user fixsynth9"));
        check("user names are masked whatever their case",
                "Welcome [USERNAME], user [USERNAME] ([USERNAME]). | FIX user [USERNAME]",
                SwingUtils.getMessageTexts(panel, USER, "fixsynth9"));
    }

    private static void blankUserNamesMaskNothingAndNamesAreLiteral() {
        // The text ends with a non-word character, where an empty name would match.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("axb and a.b stay apart."));
        check("blank or missing user names mask nothing; a name is matched literally",
                "axb and [USERNAME] stay apart.",
                SwingUtils.getMessageTexts(panel, null, "", "  ", "a.b"));
    }

    /** Returns what {@link SwingUtils#getMessageTexts} gives for one read-only text area. */
    private static String maskedText(String text, String... userNames) {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea(text));
        return SwingUtils.getMessageTexts(panel, userNames);
    }

    /** The phrase the BrokerSRE classifier matches after IBKR's weekly token expiry. */
    private static final String EXPIRY = "Connection to server failed: The security tokens associated"
            + " with your login credentials have expired (routinely) in accordance with our security"
            + " protocols.";

    private static void aNameInsideAWordIsNotMasked() {
        // A substring match turned "tokens" into "to[USERNAME]s", and the classifier missed it.
        check("a name inside a word is not masked: IBKR's expiry phrase stays intact", EXPIRY,
                maskedText(EXPIRY, "ken"));
    }

    private static void aNameAtTheStartOrEndOfAWordOrGluedToDigitsIsNotMasked() {
        // Letters, digits and the underscore join a name to a word; other characters part it.
        check("a name at a word's start or end, or glued to digits or _, is not masked",
                "security expired synth_2026 2026synth [USERNAME] ([USERNAME]) [USERNAME]-2026",
                maskedText("security expired synth_2026 2026synth synth (synth) synth-2026",
                        "secur", "pired", "synth"));
    }

    private static void aNameThatIsAWordOfTheExpiryPhraseIsMaskedThere() {
        // The accepted cost of masking whole words: such a name breaks the phrase (L05).
        check("a name that is a word of the expiry phrase is masked there, the rest stays",
                EXPIRY.replace(" your ", " [USERNAME] "), maskedText(EXPIRY, "your"));
    }

    private static void overlappingNamesLeaveNoTailInEitherOrder() {
        check("overlapping names leave no tail (abc, abcd)", "[USERNAME] [USERNAME] [USERNAME]",
                maskedText("abc abcd ABCD", "abc", "abcd"));
        check("overlapping names leave no tail (abcd, abc)", "[USERNAME] [USERNAME] [USERNAME]",
                maskedText("abc abcd ABCD", "abcd", "abc"));
    }

    private static void theLongerOfTwoNamesThatStartAlikeWinsWhole() {
        // "synth" is a whole word before the hyphen, so only longest-first keeps "-2026" masked.
        check("the longer of two names that start alike wins whole (short first)",
                "[USERNAME] and [USERNAME]", maskedText("synth-2026 and synth", "synth", "synth-2026"));
        check("the longer of two names that start alike wins whole (long first)",
                "[USERNAME] and [USERNAME]", maskedText("synth-2026 and synth", "synth-2026", "synth"));
    }

    private static void theMaskIsNeverMaskedAgain() {
        check("the mask is never masked again (user, username)",
                "[USERNAME], [USERNAME] and [USERNAME]",
                maskedText("user, username and Username", "user", "username"));
        check("the mask is never masked again (username, user)",
                "[USERNAME], [USERNAME] and [USERNAME]",
                maskedText("user, username and Username", "username", "user"));
    }

    private static void theWordBoundaryIsJudgedByCodePointOnBothSides() {
        // U+1D400 (a letter) and U+1D7CE (a digit) lie outside the BMP: two UTF-16 units each. A
        // name directly after or before one is glued to a word, on both sides alike; one unit at a
        // time, the unit before a name is a low surrogate, which is neither letter nor digit.
        String letter = new String(Character.toChars(0x1D400));
        String digit = new String(Character.toChars(0x1D7CE));
        String glued = letter + "synth9 synth9" + letter + " " + digit + "synth9 synth9" + digit;
        check("a letter or digit outside the BMP joins a name to a word on either side", glued,
                maskedText(glued, "synth9"));
        // U+1F600 (an emoji) is neither: it parts a name from a word like punctuation does.
        String emoji = new String(Character.toChars(0x1F600));
        check("a symbol outside the BMP parts a name from a word on either side",
                emoji + "[USERNAME] [USERNAME]" + emoji, maskedText(emoji + "synth9 synth9" + emoji, "synth9"));
    }

    private static void aNameIsFoldedLikeTheText() {
        // The text's white space and control characters are folded to one space before masking,
        // so a name must be folded the same way or it never matches: a trailing no-break space
        // (U+00A0) survives String.trim(), and an inner tab or double space never meets the text.
        String nbsp = String.valueOf((char) 0xA0);
        check("a name with a trailing no-break space still masks the name",
                "[USERNAME] end", maskedText("synth9 end", "synth9" + nbsp));
        check("a name with an inner tab or double space masks the folded text",
                "[USERNAME] and [USERNAME] end",
                maskedText("john smith and jane\tdoe end", "john\tsmith", "jane  doe"));
        check("a name of Unicode white space only masks nothing", "stay apart.",
                maskedText("stay apart.", nbsp + (char) 0x2028));
    }

    private static void anEmptyMatchMasksNothingAndNeverHangs() {
        // userNamePattern never builds a pattern that can match empty text, but maskUserNames runs
        // on the event dispatch thread, so it must not depend on that: find returns an empty match
        // at the same index again and again, and masking it there never ends.
        check("an empty pattern masks nothing", "a short text.",
                SwingUtils.maskUserNames("a short text.", Pattern.compile("")));
        check("an empty match masks nothing in an empty text", "",
                SwingUtils.maskUserNames("", Pattern.compile("x?")));
        check("a pattern that can match empty masks only its non-empty whole-word matches",
                "a b [USERNAME].", SwingUtils.maskUserNames("a b x.", Pattern.compile("x?")));
        check("a non-empty whole-word match after empty ones is masked", "hi [USERNAME]",
                SwingUtils.maskUserNames("hi john", Pattern.compile("(?:john)?")));
        check("a non-empty match glued to a word before it is not masked", "xjohn [USERNAME]",
                SwingUtils.maskUserNames("xjohn john", Pattern.compile("(?:john)?")));
        // After an empty match the search goes on from the next code point, never from inside a
        // surrogate pair: there this pattern would find the emoji's low surrogate and "john".
        int emoji = 0x1F600;
        String glued = new String(Character.toChars(emoji)) + "john";
        check("after an empty match the search steps a whole code point", glued,
                SwingUtils.maskUserNames(glued,
                        Pattern.compile("(?:" + Character.lowSurrogate(emoji) + "john)?")));
    }

    private static void namesThatFoldToNothingBuildNoPattern() {
        // Since maskUserNames skips empty matches, an empty alternative in the pattern would mask
        // nothing, so the masked text cannot show whether such a name was left out: the contract
        // of userNamePattern (null when no name is left to mask) can.
        String nbsp = String.valueOf((char) 0xA0);
        check("names that fold to nothing build no pattern", "null",
                String.valueOf(SwingUtils.userNamePattern(null, "", "  ", nbsp + (char) 0x2028)));
    }

    private static void aNamesFullUpperCaseFormIsMasked() {
        // Case-insensitive matching compares one character at a time: U+00DF (sharp s) never
        // matches "SS", which is its full upper-case form.
        String strasse = "stra" + (char) 0xDF + "e";
        check("a name's full upper-case form is masked (sharp s as SS)", "[USERNAME] [USERNAME]",
                maskedText("STRASSE " + strasse, strasse));
    }

    private static void aNamesFullLowerCaseFormIsMasked() {
        // U+0130 (capital I with dot above) lower-cases to "i" plus U+0307 (combining dot above):
        // two characters, which per-character case folding never matches.
        String name = (char) 0x130 + "pek";
        String lower = "i" + (char) 0x307 + "pek";
        check("a name's full lower-case form is masked (capital I with dot)", "[USERNAME] left",
                maskedText(lower + " left", name));
    }

    private static void nonAsciiLettersAreMatchedInAnyCase() {
        // Capital E acute, then lower-case i diaeresis: neither the all-lower nor the all-upper
        // form of the name equals this text, so only Unicode case folding matches it.
        String lower = (char) 0xE9 + "lo" + (char) 0xEF + "se";
        String titled = (char) 0xC9 + "lo" + (char) 0xEF + "se";
        check("non-ASCII letters are matched in any case", "[USERNAME] left",
                maskedText(titled + " left", lower));
    }

    private static void theResultIsCutAtAWordBoundaryWithin1000Characters() {
        // 497 words "y" fill 993 characters plus a space; the next word straddles character
        // 1000, so it must go whole, not in part.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("y ".repeat(497) + "DUX000000tail and more"));
        check("the result is cut at a word boundary within 1000 characters",
                "y ".repeat(497).trim(), SwingUtils.getMessageTexts(panel));
    }

    private static void aCutAfterASeparatorDropsTheSeparator() {
        // 993 characters, the separator (to 996), then a word that straddles character 1000.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("y ".repeat(497).trim()));
        panel.add(readOnlyArea("DUX000000tail"));
        check("a cut right after a separator drops the separator too",
                "y ".repeat(497).trim(), SwingUtils.getMessageTexts(panel));
    }

    private static void anUncutLineKeepsATrailingSeparatorOfItsOwn() {
        // The dangling " |" is dropped only when the cut made it; a text may end that way.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("a |"));
        check("an uncut line keeps a trailing \" |\" of its own text", "a |",
                SwingUtils.getMessageTexts(panel));
    }

    private static void theFoldingAndTheWordBoundariesAgreeOnEveryBmpCharacter() {
        // The cut and the long-word scan judge one character at a time (isSpaceOrControl), the
        // folding by pattern: a character only one of them treats as a space would let a cut
        // land inside what the folding shows as one word, or leave a line break in the line.
        int disagreements = 0;
        StringBuilder firstFew = new StringBuilder();
        for (int code = 0; code <= 0xFFFF; code++) {
            char c = (char) code;
            boolean folded = SwingUtils.SPACE_OR_CONTROL_RUN.matcher(String.valueOf(c)).matches();
            if (folded != SwingUtils.isSpaceOrControl(c) && disagreements++ < 5) {
                firstFew.append(String.format(" U+%04X", code));
            }
        }
        check("the folding pattern and isSpaceOrControl agree on all 65,536 BMP characters", "0",
                disagreements + firstFew.toString());
    }

    private static void aWordLongerThanTheCapIsShownAsAFixedText() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("before " + "x".repeat(1500) + " after"));
        check("a word longer than 1000 characters is shown as [long-word]",
                "before [long-word] after", SwingUtils.getMessageTexts(panel));
    }

    private static void aLongWordDoesNotHideLaterComponents() {
        // Before, the loop stopped at the cap and the final cut emptied the line, so the message
        // pane after such a word was never read and nothing was logged.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("x".repeat(SwingUtils.MESSAGE_TEXTS_MAX_LENGTH + 1)));
        panel.add(readOnlyArea("w"));
        check("a word of 1001 characters does not hide the next component", "[long-word] | w",
                SwingUtils.getMessageTexts(panel));
    }

    private static void aLongWordMarkerAcrossTheCapGoesWhole() {
        // 497 words "y" fill 994 characters; the marker that replaces the next word straddles
        // character 1000, so the cut must drop it whole. A marker with a space in it was two words
        // to the cut, which left "[long" at the end of the line.
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("y ".repeat(497) + "x".repeat(SwingUtils.MESSAGE_TEXTS_MAX_LENGTH + 1)));
        check("a long-word marker that crosses character 1000 is dropped whole",
                "y ".repeat(497).trim(), SwingUtils.getMessageTexts(panel));
    }

    private static void aWordOfExactlyTheCapIsKept() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea("x".repeat(SwingUtils.MESSAGE_TEXTS_MAX_LENGTH)));
        check("a word of exactly 1000 characters is kept",
                "x".repeat(SwingUtils.MESSAGE_TEXTS_MAX_LENGTH), SwingUtils.getMessageTexts(panel));
    }

    private static void aWordCutAtTheReadLimitIsLeftOut() {
        JPanel panel = new JPanel();
        panel.add(readOnlyArea(" ".repeat(SwingUtils.MESSAGE_TEXT_READ_LIMIT - 2) + USER));
        check("a word cut at the per-component read limit is left out", "",
                SwingUtils.getMessageTexts(panel));
    }

    private static void aNameWithInnerSpaceSplitByTheReadLimitLeavesItsFirstWord() {
        // Pins the documented limitation L08: the read limit cuts each component before the
        // masking, so a configured name with inner white space that the cut splits between its
        // words is never seen whole, and its first word is logged. A name that follows IBKR's
        // username rules holds no white space.
        JPanel panel = new JPanel();
        // The read stops after "john " (the limit plus one character), so "smith" is never read.
        String text = "\n".repeat(SwingUtils.MESSAGE_TEXT_READ_LIMIT - 4) + "john smith end";
        panel.add(readOnlyArea(text));
        check("a two-word name split by the read limit leaves its first word (L08)", "john",
                SwingUtils.getMessageTexts(panel, "john smith"));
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
        area.setText("word ".repeat(SwingUtils.MESSAGE_TEXT_READ_LIMIT));
        area.setEditable(false);
        JPanel panel = new JPanel();
        panel.add(area);
        document.longestRead = 0;
        SwingUtils.getMessageTexts(panel);
        check("a long document is read only up to the limit (plus one character)",
                String.valueOf(SwingUtils.MESSAGE_TEXT_READ_LIMIT + 1),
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
                SwingUtils.getMessageTexts(panel));
    }
}
