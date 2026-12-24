package com.vgctopcut;

import com.vgctopcut.batchtopcut.BatchTopcut;
import com.vgctopcut.gui.TopcutGui;
import picocli.CommandLine;

import javax.swing.*;

/** Application entry point: dispatches to the {@link BatchTopcut} CLI when args are given, otherwise launches the {@link TopcutGui}. */
public class Main {
    /**
     * @param args CLI arguments; if non-empty, delegates to the picocli-driven {@link BatchTopcut} command
     *             and exits with its return code, otherwise starts the Swing GUI on the event dispatch thread.
     */
    public static void main(String[] args) {
        if (args.length > 0) {
            System.exit(new CommandLine(new BatchTopcut()).execute(args));
        }
        SwingUtilities.invokeLater(() -> {
            TopcutGui.installLookAndFeel();
            new TopcutGui();
        });
    }
}
