// This file is part of IBC.
// Copyright (C) 2004 Steven M. Kearns (skearns23@yahoo.com )
// Copyright (C) 2004 - 2025 Richard L King (rlking@aultan.com)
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

// Modified by RocketEdge on 2026-12-06 (GPL section 5(a) notice): handleWindow also logs the
// text of the dialog's non-editable text components and editor panes (never a field),
// configured user names masked, on one line that starts with "Gateway dialog text: "
// (dialogTextLine, configuredUserNames). The decision to cold-restart is unchanged.

package ibcalpha.ibc;

import java.awt.Container;
import java.awt.Window;
import java.awt.event.WindowEvent;
import java.util.function.Supplier;
import javax.swing.JDialog;

/**
 * Handles the dialogs whose title contains "Gateway" that no earlier handler claimed (TwsListener
 * gives a window to the first handler that recognises it, in the order IbcTws.createWindowHandlers
 * sets): logs what it says and, when its labels begin with "Connection to server failed", stops
 * IB Gateway for a cold restart.
 *
 * <p>RocketEdge change (2026-12-06): on 2026-12-06 IB Gateway 10.50.1j showed "Connection to
 * server failed: The security tokens associated with your login credentials have expired ..."
 * (IBKR's weekly token expiry) in a dialog whose only labels were its header and an empty one,
 * so the label echo logged only the header. A third party's static inspection of 10.50.1e
 * found the message in a non-editable text pane; neither the component 10.50.1j uses nor its
 * editability has been observed. The handler now also logs the text of the dialog's
 * non-editable text components and editor panes, editable or not (never a field), as
 * {@code Gateway dialog text: <text>} (configured user names masked as whole words; a fixed
 * {@code unreadable} line when reading fails), which a supervisor can act on. The cold-restart
 * decision deliberately still reads the labels only: the same prefix carries reasons a new
 * login cannot fix, and IBC's start script relaunches after a cold restart without any bound,
 * so whether to start a fresh Gateway is left to the supervisor that can bound it.
 */
public class GatewayDialogHandler implements WindowHandler {
    
    @Override
    public boolean filterEvent(Window window, int eventId) {
        switch (eventId) {
            case WindowEvent.WINDOW_OPENED:
                return true;
            default:
                return false;
        }
    }

    @Override
    public void handleWindow(Window window, int eventID) {
        String text = SwingUtils.getLabelTexts(window);
        // since this is a generic dialog, we always log the text
        Utils.logToConsole(text);
        // RocketEdge: the message may be in a text component, not a label (Gateway 10.50); log
        // it on one line.
        String paneLine = dialogTextLine(window, GatewayDialogHandler::configuredUserNames);
        if (paneLine != null) Utils.logToConsole(paneLine);
        if (text.startsWith("Connection to server failed")) {
            Utils.logToConsole("Cold restart in progress");
            // stop tidily and do a cold restart
            MyCachedThreadPool.getInstance().execute(new StopTask(null, true, "Cold restart after Connection to server failed"));

            if (! SwingUtils.clickButton(window, "OK")) {
                Utils.logError("could not dismiss Login Error dialog because we could not find the OK button");
            }
        } else {
            // for other instances of this dialog, just leave it on display for the user to handle. For example,
            // it is used when setting Trusted IP addresses in the Gateway
        }
    }

    /** The start of the line {@link #dialogTextLine} gives; a supervisor matches on it. */
    static final String DIALOG_TEXT_PREFIX = "Gateway dialog text: ";

    /**
     * Returns the one line to log for the text a Gateway dialog's text components show
     * ({@link SwingUtils#getReadOnlyTexts}: non-editable ones and editor panes, never a field),
     * or null when the dialog shows none.
     *
     * <p>Contract: the line is {@link #DIALOG_TEXT_PREFIX} followed by
     * {@link SwingUtils#getReadOnlyTexts} of the container with the names from
     * {@code userNames} masked. When reading the names or the dialog throws a
     * {@link RuntimeException}, the line is the prefix followed by
     * {@code unreadable (<exception class name>)}: never the text, which could then hold an
     * unmasked name, and never the exception's message. Never throws a RuntimeException.
     *
     * <p>Why it never throws: window handlers run on the Swing event thread, and TwsListener ends
     * IBC with UNHANDLED_EXCEPTION on anything a handler throws, so a failure in this extra log
     * line would otherwise stop a healthy Gateway.
     *
     * @param container the dialog (or, in tests, a panel) to read; never null
     * @param userNames supplies the user names to mask; it may return null
     * @return the line to log, or null when there is no text
     */
    static String dialogTextLine(Container container, Supplier<String[]> userNames) {
        try {
            String text = SwingUtils.getReadOnlyTexts(container, userNames.get());
            return text.isEmpty() ? null : DIALOG_TEXT_PREFIX + text;
        } catch (RuntimeException e) {
            return DIALOG_TEXT_PREFIX + "unreadable (" + e.getClass().getName() + ")";
        }
    }

    /**
     * Returns the user names IBC was configured with, for masking only: the API user name, then
     * the FIX user name, each as the login manager gives it (either may be null or empty).
     *
     * <p>Contract: reads them from {@link LoginManager#loginManager()} on every call, so a login
     * manager set later is used. There always is one (a static initialiser sets a
     * {@link DefaultLoginManager}, and {@code LoginManager.initialise} refuses null). It throws
     * when the login manager cannot give the names: the default one reads them from IBC's settings
     * and throws a {@link NullPointerException} while those are not yet initialised; another login
     * manager may throw anything. {@link #dialogTextLine} turns any such RuntimeException into its
     * fixed line. Package-private so the tests can pin which names the handler masks.
     *
     * @return the API user name and the FIX user name, in that order
     */
    static String[] configuredUserNames() {
        LoginManager loginManager = LoginManager.loginManager();
        return new String[] {loginManager.IBAPIUserName(), loginManager.FIXUserName()};
    }

    @Override
    public boolean recogniseWindow(Window window) {
        if (! (window instanceof JDialog)) return false;

        return (SwingUtils.titleContains(window, "Gateway"));
    }
    
}
