// This file is part of IBC.
// Copyright (C) 2004 Steven M. Kearns (skearns23@yahoo.com )
// Copyright (C) 2004 - 2018 Richard L King (rlking@aultan.com)
// For conditions of distribution and use, see copyright notice in COPYING.txt

// IBC is free software: you can redistribute it and/or modify
// it under the terms of the GNU General Public License as published by
// the Free Software Foundation, either version 3 of the License, or
// (at your option) any later version.

// IBC is distributed in the hope that it will be useful,
// but WITHOUT ANY WARRANTY; without even the implied warranty of
// MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
// GNU General Public License for more details.

// You should have received a copy of the GNU General Public License
// along with IBC.  If not, see <http://www.gnu.org/licenses/>.

// Modified by RocketEdge on 2026-12-06 (GPL section 5(a) notice): added getReadOnlyTexts and
// its constants and helpers (cutAtWordBoundary, replaceLongWords, isSpaceOrControl,
// userNamePattern, maskUserNames, isWordCodePointBefore), used by GatewayDialogHandler.

package ibcalpha.ibc;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.ComboBoxModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButton;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.JToggleButton;
import javax.swing.JTree;
import javax.swing.ListModel;
import javax.swing.MenuElement;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.JTextComponent;
import javax.swing.tree.TreeModel;

class SwingUtils {

    static final String NEWLINE = System.lineSeparator();

    /**
     * Performs a click on the button labelled with the specified text.
     * @param window
     *  The window containing the button.
     * @param buttonText
     *  The button's label.
     * @return
     *  true if the button was found;  false if the button was not found
     */
    static boolean clickButton(final Window window, final String buttonText) {
        final JButton button = findButton(window, buttonText);
        if (button == null) return false;
        clickButton(button);
        return true;
    }

    static void clickButton(final JButton button) {
        if (! button.isEnabled()) {
            button.setEnabled(true);
            Utils.logToConsole("Button was disabled, has been enabled: " + button.getText());
        }

        Utils.logToConsole("Click button: " + button.getText());
        button.doClick();
        if (! button.isEnabled()) Utils.logToConsole("Button now disabled: " + button.getText());
    }

    /**
     * Traverses a container hierarchy and returns the button with
     * the given text.
     * @param container
     *  the Container to search in
     * @param text
     *  the label of the button to be found
     * @return
     *  the button, if was found;  otherwise null
     */
    static JButton findButton(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JButton && text.equalsIgnoreCase(((JButton)component).getText())) return (JButton)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the checkbox with
     * the given text.
     * @param container
     *  the Container to search in
     * @param text
     *  the label of the checkbox to be found
     * @return
     *  the checkbox, if it was found;  otherwise null
     */
    static JCheckBox findCheckBox(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JCheckBox && text.equalsIgnoreCase(((JCheckBox)component).getText())) return (JCheckBox)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the ith JComboBox
     * (0 based indexing).
     *
     * @param container
     *  the Container to search in
     * @param ith
     *   specifies which JComboBox to return (the first one is specified by 0,
     * the next by 1, etc)
     * @return
     *  the required JComboBox if it is found, otherwise null
     */
    static JComboBox<?> findComboBox(Container container, int ith) {
        ComponentIterator iter = new ComponentIterator(container);
        int i = 0;
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JComboBox<?> && i++ == ith) return (JComboBox<?>)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the Component with
     * the given text.
     * @param container
     *  the Container to search in
     * @param text
     *  the label of the Component to be found
     * @return
     *  the Component, if it was found;  otherwise null
     */
    static Component findComponent(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (text.equalsIgnoreCase(component.getName())) return component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the radio button with
     * the given text.
     * @param container
     *  the Container to search in
     * @param text
     *  the label of the radio button to be found
     * @return
     *  the radio button, if it was found;  otherwise null
     */
    static JRadioButton findRadioButton(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JRadioButton && text.equalsIgnoreCase(((JRadioButton)component).getText())) return (JRadioButton)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the JTextLabel
     * that contains the given substring.
     * @param container
     *  the Container to search in
     * @param text
     *  the substring to find in a JLabel
     * @return
     *  the JLabel, if it was found;  otherwise null
     */
    static JLabel findLabel(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JLabel && ((JLabel)component).getText() != null &&  ((JLabel)component).getText().toLowerCase().contains(text.toLowerCase())) return (JLabel)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the ith JList
     * (0 based indexing).
     *
     * @param container
     *  the Container to search in
     * @param ith
     *   specifies which JList to return (the first one is specified by 0,
     * the next by 1, etc)
     * @return
     *  the required JList if it is found, otherwise null
     */
    static JList<?> findList(Container container, int ith) {
        ComponentIterator iter = new ComponentIterator(container);
        int i = 0;
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JList<?> && i++ == ith) return (JList<?>)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the JTextArea
     * that contains the given substring.
     * @param container
     *  the Container to search in
     * @param text
     *  the substring to find in a JTextArea
     * @return
     *  the JTextArea, if it was found;  otherwise null
     */
    static JTextArea findTextArea(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JTextArea) {
                String content = ((JTextArea)component).getText();
                if (content != null && content.toLowerCase().contains(text.toLowerCase())) {
                    return (JTextArea)component;
                }
            }
        }
        return null;
    }

    static String getLabelTexts(Container container) {
        ComponentIterator iter = new ComponentIterator(container);
        String s = "";
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JLabel) {
                String content = ((JLabel)component).getText();
                if (content != null) {
                    if (s.length() != 0) s += NEWLINE;
                    s += content;
                }
            }
        }
        return s;
    }

    /** The longest text {@link #getReadOnlyTexts} returns, in characters. */
    static final int READ_ONLY_TEXTS_MAX_LENGTH = 1000;

    /**
     * The most characters {@link #getReadOnlyTexts} reads from one component's document: the
     * read runs on the event dispatch thread, so a huge document must not stall the Gateway.
     */
    static final int READ_ONLY_TEXT_READ_LIMIT = 8192;

    /** What {@link #getReadOnlyTexts} shows in place of a configured user name. */
    static final String MASKED_USER_NAME = "[USERNAME]";

    /**
     * What {@link #getReadOnlyTexts} shows in place of a word longer than
     * {@link #READ_ONLY_TEXTS_MAX_LENGTH}. It holds no space or control character, so the cut
     * treats it as one word and drops it whole: a marker with a space in it left its first half,
     * {@code [long}, at the end of a line it crossed the end of.
     */
    static final String LONG_WORD = "[long-word]";

    /**
     * A run of white space or control characters. {@code (?U)} makes {@code \s} Unicode white
     * space (so U+0085, U+2028 and U+2029, which some log readers treat as line breaks, are
     * folded too) and {@code \p{Cntrl}} every control character; {@link #isSpaceOrControl}
     * accepts the same characters one at a time (package-private so a test can prove that on
     * every BMP character).
     */
    static final Pattern SPACE_OR_CONTROL_RUN = Pattern.compile("(?U)[\\s\\p{Cntrl}]+");

    /**
     * Returns the text a dialog shows in its text components that are there to be read (every
     * non-editable one and every editor pane, never a field), as one line, with the given user
     * names masked.
     *
     * <p>RocketEdge addition (2026-12-06): on 2026-12-06 IB Gateway 10.50.1j showed
     * "Connection to server failed: The security tokens ... have expired" in a "Gateway" dialog
     * whose only labels were its header and an empty one, so {@link #getLabelTexts} cannot see
     * that message. A third party's static inspection of 10.50.1e found it in a non-editable
     * {@link JTextPane} with an HTML editor kit; which component 10.50.1j uses, and whether it is
     * editable, has not been observed, so editor panes are read editable or not.
     * GatewayDialogHandler logs this text beside the labels.
     *
     * <p>Contract: walks the container's components in the order of
     * {@link ComponentIterator}; takes every {@link JTextComponent} that is not a
     * {@link JTextField} (so never a {@link JPasswordField} or a formatted field, editable or
     * not, whatever it holds: those hold what a person types) and is either not editable or a
     * {@link JEditorPane} (a message pane is there to be read; whether the Gateway marks its pane
     * editable is not established); reads at most
     * {@link #READ_ONLY_TEXT_READ_LIMIT} characters of its document's text, plus one to tell
     * whether the limit cuts a word (plain text: an HTML document's markup is not part of it),
     * and drops a word the limit cuts; folds each run of
     * white space or control characters to one space and trims it, so the result is one log
     * line; replaces each user name that stands as a whole word, case ignored, by
     * {@link #MASKED_USER_NAME} (see {@link #userNamePattern}: a name glued to other letters or
     * digits is not masked); replaces each word longer than
     * {@link #READ_ONLY_TEXTS_MAX_LENGTH} by {@link #LONG_WORD}, so such a word never empties
     * the line or hides the components after it; leaves out empty texts; joins the rest with
     * {@code " | "}; returns at most {@link #READ_ONLY_TEXTS_MAX_LENGTH} characters, cut before
     * a word, never inside one (a cut user name or account id would escape the masking here and
     * the downstream redaction, which both recognise whole names only), and without a separator
     * left dangling by the cut. A component whose document throws or gives null is left out.
     * Never returns null.
     *
     * <p>Call it on the event dispatch thread, like every other reader of Swing components in
     * IBC (window handlers run there). It throws what {@link ComponentIterator} throws while
     * walking (for example a container that fails to list its components) and what a text
     * component's {@code isEditable} throws (it is called before the per-component catch, which
     * covers only reading the document); the caller decides what to log then
     * (GatewayDialogHandler.dialogTextLine logs a fixed {@code unreadable} line for any
     * RuntimeException).
     *
     * @param container the window or panel to read; never null (ComponentIterator ends IBC on a
     *     null container)
     * @param userNames the user names to mask, folded like the text; null, null elements and
     *     names of white space or control characters only are ignored
     * @return the joined texts, or an empty string when there are none
     */
    static String getReadOnlyTexts(Container container, String... userNames) {
        Pattern userNamePattern = userNamePattern(userNames);
        ComponentIterator iter = new ComponentIterator(container);
        StringBuilder s = new StringBuilder();
        // One character past the cap is enough to tell whether the cap falls inside a word.
        while (iter.hasNext() && s.length() <= READ_ONLY_TEXTS_MAX_LENGTH) {
            Component component = iter.next();
            if (!(component instanceof JTextComponent) || component instanceof JTextField) continue;
            JTextComponent textComponent = (JTextComponent) component;
            if (textComponent.isEditable() && !(textComponent instanceof JEditorPane)) continue;
            String content;
            try {
                Document document = textComponent.getDocument();
                int readLength = Math.min(document.getLength(), READ_ONLY_TEXT_READ_LIMIT + 1);
                content = cutAtWordBoundary(document.getText(0, readLength), READ_ONLY_TEXT_READ_LIMIT);
            } catch (BadLocationException | RuntimeException e) {
                continue;
            }
            content = maskUserNames(SPACE_OR_CONTROL_RUN.matcher(content).replaceAll(" ").trim(), userNamePattern);
            // After masking, which can lengthen a word: a word longer than the line would empty it.
            content = replaceLongWords(content);
            if (content.isEmpty()) continue;
            if (s.length() != 0) s.append(" | ");
            s.append(content);
        }
        String line = cutAtWordBoundary(s.toString(), READ_ONLY_TEXTS_MAX_LENGTH).trim();
        // A cut right after a separator leaves it dangling at the end.
        if (line.length() < s.length() && line.endsWith(" |")) line = line.substring(0, line.length() - 2);
        return line;
    }

    /**
     * Returns at most {@code max} characters of {@code text}, never part of a word.
     *
     * <p>Contract: returns {@code text} unchanged when it is not longer than {@code max};
     * otherwise moves the cut back from index {@code max} to the nearest space or control
     * character at or before it, so the word that index {@code max} falls in is dropped whole
     * (a cut on a space keeps every word before it). Returns an empty string when no such
     * character exists. Never splits a surrogate pair, because it cuts only before a space or a
     * control character.
     *
     * @param text the text to cut; not null
     * @param max the most characters to keep; not negative
     * @return the cut text
     */
    static String cutAtWordBoundary(String text, int max) {
        if (text.length() <= max) return text;
        int end = max;
        while (end > 0 && !isSpaceOrControl(text.charAt(end))) end--;
        return text.substring(0, end);
    }

    /**
     * Returns {@code text} with every word longer than {@link #READ_ONLY_TEXTS_MAX_LENGTH}
     * replaced by {@link #LONG_WORD}.
     *
     * <p>Contract: a word is a run of characters that are not spaces or control characters
     * ({@link #isSpaceOrControl}); every other character, and every word of at most
     * {@link #READ_ONLY_TEXTS_MAX_LENGTH} characters, is kept as it is. One pass, linear in the
     * length of {@code text} (it runs on the event dispatch thread).
     *
     * <p>Why: the line is cut before a word, never inside one, so a word longer than the whole
     * line could only be cut away, and the line with it: reading stopped at the cap, the cut
     * emptied the line, and the components after the word (the message pane) were never logged.
     * The fixed text keeps the rest of the line and shows none of the word (part of a word could
     * be part of an identifier).
     *
     * @param text the text to scan; not null
     * @return the text with its overlong words replaced
     */
    static String replaceLongWords(String text) {
        StringBuilder replaced = new StringBuilder(text.length());
        int wordStart = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i < text.length() && !isSpaceOrControl(text.charAt(i))) continue;
            if (i - wordStart > READ_ONLY_TEXTS_MAX_LENGTH) replaced.append(LONG_WORD);
            else replaced.append(text, wordStart, i);
            if (i < text.length()) replaced.append(text.charAt(i));
            wordStart = i + 1;
        }
        return replaced.toString();
    }

    /**
     * Tells whether {@code c} is one of the characters {@link #SPACE_OR_CONTROL_RUN} folds:
     * Unicode white space (Java white space, space separators, line and paragraph separators)
     * or a control character (U+0000 to U+001F, U+007F to U+009F). The cut and the long-word
     * scan use it, so they part words exactly where the folding puts a space.
     *
     * @param c the character to judge
     * @return true when the folding would turn {@code c} into (part of) one space
     */
    static boolean isSpaceOrControl(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.isISOControl(c);
    }

    /**
     * A character that joins a user name to a longer word: a letter or a digit of any script, or
     * the underscore. In java.util.regex {@code \p{L}} and {@code \p{N}} are Unicode categories
     * whatever the flags, so no flag is needed for other scripts.
     */
    private static final String WORD_CHARACTER = "[\\p{L}\\p{N}_]";

    /** {@link #WORD_CHARACTER} on its own, to judge the one code point before a match. */
    private static final Pattern WORD_CODE_POINT = Pattern.compile(WORD_CHARACTER);

    /**
     * Returns the pattern that finds the given user names as whole words, or null when there is
     * no name to mask.
     *
     * <p>Contract: folds each name exactly like the text (every run of white space or control
     * characters, {@link #SPACE_OR_CONTROL_RUN}, becomes one space, then trims it), so a name
     * with a no-break space at its end or a tab inside still matches the folded text; ignores
     * null, null elements and names that fold to nothing. The pattern is
     * one alternation, so a match is replaced once and the replacement is never searched again (a
     * name such as {@code username} never turns {@code [USERNAME]} into {@code [[USERNAME]]}).
     * Its alternatives are each name, its {@code toUpperCase(Locale.ROOT)} and its
     * {@code toLowerCase(Locale.ROOT)} form, every one quoted (a name is literal text, never a
     * regular expression), longest first (of two names that start alike, such as {@code synth}
     * and {@code synth-2026}, the longer is masked whole and leaves no tail). Matching ignores
     * case, Unicode case too, one character at a time; the full upper- and lower-case forms add
     * what that cannot match, because they change a name's length (U+00DF upper-cases to
     * {@code SS}). A name is masked only as a whole word: neither directly preceded nor directly
     * followed by a {@link #WORD_CHARACTER letter, digit or underscore}, judged by code point on
     * both sides. The pattern checks the side after a name (a lookahead, which reads code
     * points); {@link #maskUserNames} checks the side before it, because a lookbehind reads one
     * UTF-16 unit. Use the pattern only through {@link #maskUserNames}.
     *
     * <p>Why whole words: a short name masked inside a longer word mutilated IBKR's own words
     * (a name {@code ken} turned "security tokens" into "security to[USERNAME]s"), and the
     * supervisor that matches the expiry phrase then missed every expiry. The accepted cost: a
     * name glued to other letters or digits (for example {@code synthuser2026x}) is not masked,
     * and a name that equals a word of a phrase masks that word there.
     *
     * @param userNames the user names to mask; may be null
     * @return the pattern, or null when no name is left to mask
     */
    static Pattern userNamePattern(String... userNames) {
        if (userNames == null) return null;
        Set<String> forms = new LinkedHashSet<>();
        for (String userName : userNames) {
            if (userName == null) continue;
            // Folded and trimmed like the text it is matched against, or it never meets it.
            String name = SPACE_OR_CONTROL_RUN.matcher(userName).replaceAll(" ").trim();
            if (name.isEmpty()) continue;
            forms.add(name);
            forms.add(name.toUpperCase(Locale.ROOT));
            forms.add(name.toLowerCase(Locale.ROOT));
        }
        if (forms.isEmpty()) return null;
        List<String> longestFirst = new ArrayList<>(forms);
        longestFirst.sort(Comparator.comparingInt(String::length).reversed());
        StringJoiner alternatives = new StringJoiner("|");
        for (String form : longestFirst) alternatives.add(Pattern.quote(form));
        return Pattern.compile("(?:" + alternatives + ")(?!" + WORD_CHARACTER + ")",
                Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    }

    /**
     * Replaces every non-empty match of {@code userNames} in {@code text} that no word character
     * directly precedes by {@link #MASKED_USER_NAME}, in one pass.
     *
     * <p>Contract: the pattern ({@link #userNamePattern}) already refuses a name directly followed
     * by a {@link #WORD_CHARACTER}; this method refuses a match directly preceded by one, judged by
     * code point ({@link #isWordCodePointBefore}), and then looks for a name from the next code
     * point on, which is what a failed lookbehind at that position would do. An empty match masks
     * nothing and is skipped the same way, from the next code point; one at the end of the text
     * ends the search. Every pass of the loop therefore moves on by at least one code point, so it
     * ends for any pattern. The text between matches is copied unchanged and a mask is never
     * searched again.
     *
     * <p>Why not a lookbehind in the pattern: java.util.regex steps a lookbehind back one UTF-16
     * unit unless the pattern itself holds a character outside the BMP, so it saw only the low
     * surrogate of a letter such as U+1D400 before a name and masked a name glued to it, while
     * the lookahead, which reads code points, left the same name glued after it alone.
     *
     * <p>Why empty matches are skipped although {@link #userNamePattern} never builds a pattern
     * that can match empty text: fail safe. {@code find} returns an empty match at the same index
     * again and again, so masking it looped until the masks filled the heap; this runs on the
     * event dispatch thread, where a hang would stall IBC's handling of every later window.
     *
     * @param text the text to mask; not null
     * @param userNames the pattern from {@link #userNamePattern}; null masks nothing
     * @return the masked text
     */
    static String maskUserNames(String text, Pattern userNames) {
        if (userNames == null) return text;
        Matcher matcher = userNames.matcher(text);
        StringBuilder masked = new StringBuilder(text.length());
        int copied = 0;
        int from = 0;
        while (matcher.find(from)) {
            int start = matcher.start();
            if (matcher.end() == start || isWordCodePointBefore(text, start)) {
                if (start == text.length()) break;
                from = start + Character.charCount(text.codePointAt(start));
                continue;
            }
            masked.append(text, copied, start).append(MASKED_USER_NAME);
            copied = matcher.end();
            from = copied;
        }
        return masked.append(text, copied, text.length()).toString();
    }

    /**
     * Tells whether the code point that ends just before {@code index} is a
     * {@link #WORD_CHARACTER} (a letter or digit of any script, or the underscore).
     *
     * <p>Contract: false at the start of the text; reads a whole surrogate pair as one code point
     * (an unpaired surrogate as itself, which is no word character). Uses the same character class
     * as the pattern's lookahead, so both sides of a name follow one definition.
     *
     * @param text the text; not null
     * @param index a position in {@code text}, from 0 to its length
     * @return true when a word character directly precedes {@code index}
     */
    static boolean isWordCodePointBefore(String text, int index) {
        if (index == 0) return false;
        int codePoint = text.codePointBefore(index);
        return WORD_CODE_POINT.matcher(text).region(index - Character.charCount(codePoint), index).matches();
    }

    static String getTexts(Container container) {
        ComponentIterator iter = new ComponentIterator(container);
        String s = "";
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JTextComponent) {
                try {
                    String content = ((JTextComponent)component).getText();
                    if (s.length() != 0) s += NEWLINE;
                    s += content;
                } catch (NullPointerException e) {
                }
            }
        }
        return s;
    }

    /**
     * Traverses a container hierarchy and returns the ith JTextField
     * (0 based indexing).
     *
     * @param container
     *  the Container to search in
     * @param ith
     *   specifies which JTextField to return (the first one is specified by 0,
     * the next by 1, etc)
     * @return
     *  the required JTextField if it is found, otherwise null
     */
    static JTextField findTextField(Container container, int ith) {
        ComponentIterator iter = new ComponentIterator(container);
        int i = 0;
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JTextField && i++ == ith) return (JTextField)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the JTextPane
     * that contains the given substring.
     * @param container
     *  the Container to search in
     * @param text
     *  the substring to find in a JTextPane
     * @return
     *  the JTextArea, if it was found;  otherwise null
     */
    static JTextPane findTextPane(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JTextPane) {
                String content = ((JTextPane)component).getText();
                if (content != null && content.toLowerCase().contains(text.toLowerCase())) {
                    return (JTextPane)component;
                }
            }
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the radio button with
     * the given text.
     * @param container
     *  the Container to search in
     * @param text
     *  the label of the radio button to be found
     * @return
     *  the radio button, if it was found;  otherwise null
     */
    static JToggleButton findToggleButton(Container container, String text) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JToggleButton && text.equalsIgnoreCase(((JToggleButton)component).getText())) return (JToggleButton)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the first JMenuBar
     * it finds.
     * @param container
     *  the Container to search in
     * @return
     * the first JMenuBar found, if any; otherwise null
     */
    static JMenuBar findMenuBar(Container container) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JMenuBar) return (JMenuBar)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the ith JMenuBar
     * (0 based indexing).
     *
     * @param container
     *  the Container to search in
     * @param ith
     *   specifies which JMenuBar to return (the first one is specified by 0,
     * the next by 1, etc)
     * @return
     *  the required JMenuBar if it is found, otherwise null
     */
    static JMenuBar findMenuBar(Container container, int ith) {
        ComponentIterator iter = new ComponentIterator(container);
        int i = 0;
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JMenuBar && i++ == ith) return (JMenuBar)component;
        }
        return null;
    }

    /**
     * Searches a MenuElement's subelements for the JMenuItem with
     * the given text.
     * @param container
     *  the MenuElement to search in
     * @param text
     *  the label of the JMenuItem to be found
     * @return
     *  the JMenuItem, if it was found;  otherwise null
     */
    static JMenuItem findMenuItem(MenuElement container, String text) {
        MenuElement[] elements = container.getSubElements();

        for (MenuElement element : elements) {
            if (element instanceof JMenuItem) {
                JMenuItem button = (JMenuItem) element;
                if (button.getText().equalsIgnoreCase(text)) {
                    return button;
                }
            } else {
                JMenuItem button = findMenuItem(element, text);
                if (button != null) {
                    return button;
                }
            }
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the JMenuItem with
     * the given path from the first JMenuBar encountered, or null if the 
     * first JMenuBar doesn't contain an item with that path
     *
     * @param container
     *  the Container to search in
     * @param path
     *  the required menu path
     * @return
     *  the JMenuItem at the specified path, if found; otherwise null
     */
    static JMenuItem findMenuItem(Container container, String[] path) {
        if (path.length == 0) return null;

        JMenuBar menuBar = findMenuBar(container);
        if (menuBar == null) return null;

        return findMenuItem(menuBar, path);
    }

    /**
     * Traverses a container hierarchy and returns the JMenuItem with
     * the given path from the first JMenuBar that contains it
     *
     * @param container
     *  the Container to search in
     * @param path
     *  the required menu path
     * @return
     *  the JMenuItem at the specified path, if found; otherwise null
     */
    static JMenuItem findMenuItemInAnyMenuBar(Container container, String[] path) {
        if (path.length == 0) return null;

        int i = 0;
        while (true) {
            JMenuBar menuBar = findMenuBar(container, i);
            if (menuBar == null) {
                String s = path[0];
                for (int j = 1; j < path.length; j++) s = s + " > " + path[j];
                return null;
            }
            JMenuItem menuItem = findMenuItem(menuBar, path);
            if (menuItem != null) return menuItem;
            i++;
        }
    }

    /**
     * Traverses a JMenubar's menu structure for a JMenuItem with
     * the specified path
     * @param menuBar
     * the JMenuBar to search
     * @param path
     * the required menu path
     * @return
     *  the JMenuItem at the specified path, if found; otherwise null
     */
    static JMenuItem findMenuItem(JMenuBar menuBar, String[] path) {
        if (path.length == 0) return null;

        MenuElement currentItem = menuBar;
        for (String pathElement : path) {
            currentItem = findMenuItem(currentItem, pathElement);
            if (currentItem == null) return null;
        }
        return (JMenuItem)currentItem;
    }

    /**
     * Traverses a container hierarchy and returns the first JOptionPane
     * it finds.
     * @param container
     *  the Container to search in
     * @return
     *  the first JOptionPane, if one was found;  otherwise null
     */
    static JOptionPane findOptionPane(Container container) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JOptionPane) return (JOptionPane)component;
        }
        return null;
    }

    /**
     * Traverses a container hierarchy and returns the first JTree
     * it finds.
     * @param container
     *  the Container to search in
     * @return
     *  the first JTree, if one was found;  otherwise null
     */
    static JTree findTree(Container container) {
        ComponentIterator iter = new ComponentIterator(container);
        while (iter.hasNext()) {
            Component component = iter.next();
            if (component instanceof JTree) return (JTree)component;
        }
        return null;
    }

    /**
     * Returns the node with the given text below the given node in the specified TreeModel
     * @param model
     *  the TreeModel to search
     * @param node
     *  the node to search below
     * @param text
     *  the text associated with the required node
     * @return
     * the required node, if found; otherwise null
     */
    static Object findChildNode(TreeModel model, Object node, String text) {
        for (int i = 0; i < model.getChildCount(node); i++) {
            Object currNode = model.getChild(node, i);
            if (currNode.toString() != null && currNode.toString().equalsIgnoreCase(text)) return currNode;
        }
        return null;
    }

    /**
     * Indicates whether the specified JButton is enabled.
     * @param window
     * the window in which to search for the required JButton
     * @param buttonText
     * the label of the required JButton
     * @return
     * true if the JButton is enabled; false if there is no such JButton, or it
     * is disabled
     */
    static boolean isButtonEnabled(final Window window, final String buttonText) {
        final JButton button = findButton(window, buttonText);
        if (button == null) return false;

        return button.isEnabled();
    }

    /**
     * Indicates whether the specified JCheckBox is selected.
     * @param window
     * the window in which to search for the required JCheckBox
     * @param buttonText
     * the label of the required JCheckBox
     * @return
     * true if the JCheckBox is enabled; false if there is no such JCheckBox, or it
     * is not selected
     */
    static boolean isCheckBoxSelected(Window window, String buttonText) {
        final JCheckBox cb = findCheckBox(window, buttonText);
        if (cb == null) return false;

        return cb.isSelected();
    }

    /**
     * Indicates whether the specified JRadioButton is selected.
     * @param window
     * the window in which to search for the required JRadioButton
     * @param buttonText
     * the label of the required JRadioButton
     * @return
     * true if the JRadioButton is enabled; false if there is no such JRadioButton, or it
     * is not selected
     */
    static boolean isRadioButtonSelected(Window window, String buttonText) {
        final JRadioButton rb = findRadioButton(window, buttonText);
        if (rb == null) return false;

        return rb.isSelected();

    }

/**
     * Returns a string representing the structure of the specified window.
     * 
     * Details of each component in the window are included, indented to reflect
     * the component's position in the hierarchy.
     * @param window
     * The Window whose structure is to be returned.
     */
    static String getWindowStructure(Window window) {
        StringBuilder builder = new StringBuilder();
        try {
            for (Component component : window.getComponents()) appendComponentStructure(component, builder);
        } catch (Exception e) {
            builder.append("Exception occurred while generating window structure: ");
            builder.append(e.toString());
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            builder.append(sw.toString());
        }
        builder.append(NEWLINE);
        builder.append(NEWLINE);
        return builder.toString();
    }

    /**
     * Sets or clears the specified JCheckBox.
     * @param window
     * the window in which to search for the required JCheckBox
     * @param buttonText
     * the label for the required JCheckBox
     * @param value
     * true to set the JCheckBox; false to clear it
     * @return
     * true if the JCheckBox was found; otherwise false
     */
    static boolean setCheckBoxSelected(Window window, String buttonText, final boolean value) {
        final JCheckBox cb = findCheckBox(window, buttonText);
        if (cb == null) return false;
        cb.setSelected(value);
        return true;
    }

    /**
     * Sets or clears the specified JRadioButton .
     * @param window
     * the window in which to search for the required JRadioButton 
     * @param buttonText
     * the label for the required JRadioButton 
     * @param value
     * true to set the JRadioButton ; false to clear it
     * @return
     * true if the JRadioButton  was found; otherwise false
     */
    static boolean setRadioButtonSelected(Window window, String buttonText) {
        final JRadioButton rb = findRadioButton(window, buttonText);
        if (rb == null) return false;

        if (rb.isSelected()) return true;

        rb.doClick();
        return true;
    }

    /**
     * Sets the specified JTextField to the given value.
     * @param window
     * the window in which to search for the JTextField
     * @param fieldNumber
     * the number of the required JTextField in the window, counting
     * from 0
     * @param value
     * the value to be set in the JTextField
     * @return
     * true if the required JTextField was found; otherwise false
     */
    static boolean setTextField(Window window, int fieldNumber, final String value) {
        final JTextField tf = findTextField(window, fieldNumber);
        if (tf != null) {
            tf.setText(value);
            return true;
        } else {
            return false;
        }
    }

    /**
     * Indicates whether the specified window's title contains the given string.
     * @param window
     * the window to be checked
     * @param text
     * the text to be searched for
     * @return
     * true if the window's title contains text, otherwise false
     */
    static boolean titleContains(Window window, String text) {
        String title = getWindowTitle(window);
        return (title != null && title.toLowerCase().contains(text.toLowerCase()));
    }

    /**
     * Indicates whether the specified window's title is the same as the given string.
     * @param window
     * the window to be checked
     * @param text
     * the text to be searched for
     * @return
     * true if the window's title equals text, otherwise false
     */
    static boolean titleEquals(Window window, String text) {
        String title = getWindowTitle(window);
        return (title != null && title.equalsIgnoreCase(text));
    }

    static String windowEventToString(int eventID) {
        switch (eventID) { 
            case WindowEvent.WINDOW_ACTIVATED:
                return "Activated";
            case WindowEvent.WINDOW_CLOSED:
                return "Closed";
            case WindowEvent.WINDOW_CLOSING:
                return "Closing";
            case WindowEvent.WINDOW_DEACTIVATED:
                return "Deactivated";
            case WindowEvent.WINDOW_DEICONIFIED:
                return "Deiconified";
            case WindowEvent.WINDOW_GAINED_FOCUS:
                return "Focused";
            case WindowEvent.WINDOW_ICONIFIED:
                return "Iconified";
            case WindowEvent.WINDOW_LOST_FOCUS:
                return "Lost focus";
            case WindowEvent.WINDOW_OPENED:
                return "Opened";
            case WindowEvent.WINDOW_STATE_CHANGED:
                return "State changed";
            default:
                return "???";
        }
    }

    static final String NO_TITLE = "** no title **"; 
      static String getWindowTitle(Window window) {
        String title = NO_TITLE;
        if (window instanceof JDialog) {
            title = ((JDialog)window).getTitle();
        } else  if (window instanceof JFrame) {
            title =((JFrame)window).getTitle();
        }
        if (title == null) title = NO_TITLE;
        return title;
    }

    private static String getComponentDetails(Component component) {
        String s = component.isEnabled() ? "" : "[Disabled]";
        if (component instanceof JButton) {
            s += "JButton: "; 
            s += ((JButton)component).getText();
        } else if (component instanceof JCheckBox) {
            s += "JCheckBox: ";
            s += ((JCheckBox) component).getText();
            s += "(" + (((JCheckBox) component).isSelected() ? "selected" : "unselected") + ")";
        } else if (component instanceof JLabel) {
            s += "JLabel: "; 
            s += ((JLabel) component).getText();
        } else if (component instanceof JOptionPane) {
            s += "JOptionPane: ";
            s += ((JOptionPane) component).getMessage().toString();
        }else if (component instanceof JRadioButton) {
            s += "JRadioButton: "; 
            s += ((JRadioButton) component).getText();
        } else if (component instanceof JPasswordField) {
            s += "JPasswordField: ";
            s += "***";
        } else if (component instanceof JTextArea) {
            s += "JTextArea: ";
            s += ((JTextArea) component).getText();
        } else if (component instanceof JTextField) {
            s += "JTextField: ";
            s += ((JTextField) component).getText();
        } else if (component instanceof JTextPane) {
            s += "JTextPane: ";
            s += ((JTextPane) component).getText();
        } else if (component instanceof JMenuBar) {
            s += "JMenuBar: "; 
            s += ((JMenuBar) component).getName();
        } else if (component instanceof JMenuItem) {
            s += "JMenuItem: ";
            s += ((JMenuItem) component).getText();
        } else if (component instanceof JTree) {
            s += "JTree: ";
        }else if (component instanceof JComboBox) {
            s += "JComboBox: ";
            s += ((JComboBox) component).getSelectedItem().toString();
        } else if (component instanceof JList) {
            s += "JList: ";
        } else if (component instanceof JToggleButton) {
            s += "JToggleButton: ";
            s += ((JToggleButton) component).getText();
        } else {
            s+= getClassDerivation(component);
        }
        return s;
    }

    private static String getClassDerivation(Object object) {
        String s = object.getClass().getSimpleName();
        Class<?> c = object.getClass().getSuperclass();
        while (c != null) {
            s = c.getSimpleName() + "." + s;
            c = c.getSuperclass();
        }
        return s;
    }

    private static void appendComponentStructure(Component component, StringBuilder builder) {
        appendComponentStructure(component, builder, "");
    }

    private static void appendComponentStructure(Component component, StringBuilder builder, String indent) {
        builder.append(NEWLINE);
        builder.append(indent);
        builder.append(component.getName());
        builder.append("(");
        builder.append(component.getClass().getName());
        builder.append(")");
        builder.append("{");
        builder.append(getComponentDetails(component));
        builder.append("}");
        if (component instanceof JTree) appendTreeNodes(((JTree) component).getModel(), ((JTree) component).getModel().getRoot(), builder, "|   " + indent);
        if (component instanceof JList<?>) appendListItems(((JList<?>) component).getModel(), builder, "|   " + indent);
        if (component instanceof JComboBox<?>) appendComboItems(((JComboBox<?>) component).getModel(), builder, "|   " + indent);
        if (component instanceof JMenuBar) {
            appendMenuItem(component, builder, "|   " + indent);
        } else if (component instanceof Container) {
            for (Component subComponent : ((Container)component).getComponents()) appendComponentStructure(subComponent, builder, "|   " + indent);
        }
    }

    private static void appendComboItems(ComboBoxModel<?> model, StringBuilder builder, String indent) {
        for (int i = 0; i < model.getSize(); i++) {
            builder.append(NEWLINE);
            builder.append(indent);
            builder.append(model.getElementAt(i).toString());
        }
    }
    
    private static void appendListItems(ListModel<?> model, StringBuilder builder, String indent) {
        for (int i = 0; i < model.getSize(); i++) {
            builder.append(NEWLINE);
            builder.append(indent);
            builder.append(model.getElementAt(i).toString());
        }
    }
    
    private static void appendTreeNodes(TreeModel model, Object node, StringBuilder builder, String indent) {
        builder.append(NEWLINE);
        builder.append(indent);
        if (node instanceof Component) {
            builder.append(node.toString());
            appendComponentStructure((Component)node, builder, "|   " + indent);
            builder.append(getClassDerivation(node));
        } else {
            builder.append(node.toString());
            builder.append("  (");
            builder.append(getClassDerivation(node));
            builder.append(")");
        }
        for (int i = 0; i < model.getChildCount(node); i++) appendTreeNodes(model, model.getChild(node, i), builder, "|   " + indent);
    }

    private static void appendMenuItem(Component menuItem, StringBuilder builder, String indent) {
        if (menuItem instanceof JMenuBar) {
            appendMenuSubElements((MenuElement)menuItem, builder, indent);
        } else if (menuItem instanceof JPopupMenu) {
            appendMenuSubElements((MenuElement)menuItem, builder, indent);
        } else if (menuItem instanceof JMenuItem) {
            builder.append(NEWLINE);
            builder.append(indent);
            builder.append(((JMenuItem)menuItem).getText());
            builder.append(((JMenuItem)menuItem).isEnabled() ? "" : "[Disabled]");
            appendMenuSubElements((JMenuItem)menuItem, builder, "|   " + indent);
        } else if (menuItem instanceof JSeparator) {
            builder.append(NEWLINE);
            builder.append(indent);
            builder.append("--------");
        }
    }

    private static void appendMenuSubElements(MenuElement element, StringBuilder builder, String indent) {
        for (MenuElement subItem : element.getSubElements()) {
            appendMenuItem((Component)subItem, builder, indent);
        }
    }

}
