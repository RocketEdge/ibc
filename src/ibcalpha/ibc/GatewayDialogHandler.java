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
// text of the dialog's read-only text components, on one line that starts with
// "Gateway dialog text: ". The decision to cold-restart is unchanged.

package ibcalpha.ibc;

import java.awt.Window;
import java.awt.event.WindowEvent;
import javax.swing.JDialog;

/**
 * Handles every dialog whose title contains "Gateway": logs what it says and, when its labels
 * begin with "Connection to server failed", stops IB Gateway for a cold restart.
 *
 * <p>RocketEdge change (2026-12-06): IB Gateway 10.50 shows that message in a read-only text
 * pane, not a label (for example "Connection to server failed: The security tokens associated
 * with your login credentials have expired ..." after IBKR's weekly token expiry), so the label
 * echo logged only the dialog's header. The handler now also logs the text pane's text as
 * {@code Gateway dialog text: <text>}, which a supervisor can act on. The cold-restart decision
 * deliberately still reads the labels only: the same prefix carries reasons a new login cannot
 * fix, and IBC's start script relaunches after a cold restart without any bound, so whether to
 * start a fresh Gateway is left to the supervisor that can bound it.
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
        // RocketEdge: the message may be in a text pane (Gateway 10.50); log it on one line.
        String paneText = SwingUtils.getReadOnlyTexts(window);
        if (!paneText.isEmpty()) Utils.logToConsole("Gateway dialog text: " + paneText);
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

    @Override
    public boolean recogniseWindow(Window window) {
        if (! (window instanceof JDialog)) return false;

        return (SwingUtils.titleContains(window, "Gateway"));
    }
    
}
