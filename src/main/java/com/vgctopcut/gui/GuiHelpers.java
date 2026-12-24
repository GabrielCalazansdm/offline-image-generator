package com.vgctopcut.gui;

import com.vgctopcut.resources.Messages;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.Callable;

/** Shared GUI utilities used by {@link GuiStandings} and {@link GuiGenerateImage}: busy-state, error dialogs, and background task execution. */
public class GuiHelpers {
    /** The "2. Generate Image" button; enabled/disabled by {@link #setBusy}. */
    public JButton generateButton;
    /** The "Prefetch All Sprites…" button; enabled/disabled by {@link #setBusy}. */
    public JButton prefetchButton;
    /** The standings table model, consulted by {@link #setBusy} to decide whether generation is possible. */
    public RowsTableModel tableModel;
    /** The main application window, used as the parent for dialogs and cursor changes. */
    public JFrame frame;
    /** The "1. Load Standings" button; enabled/disabled by {@link #setBusy}. */
    public JButton loadButton;

    /** @param frame main window; the rest are the buttons/model whose enabled state {@link #setBusy} toggles */
    public GuiHelpers(JFrame frame, JButton loadButton, JButton generateButton,
                      JButton prefetchButton, RowsTableModel tableModel) {
        this.loadButton = loadButton;
        this.generateButton = generateButton;
        this.prefetchButton = prefetchButton;
        this.tableModel = tableModel;
        this.frame = frame;
    }

    /**
     * Runs {@code task} on a {@link SwingWorker} background thread, clearing the busy state and
     * showing an error dialog (and logging it) if the task throws.
     *
     * @param task       the work to perform off the event dispatch thread
     * @param actionName human-readable name of the action, used in the failure message
     */
    public void runInBackground(Callable<Void> task, String actionName) {
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                setBusy(false, null);
                try {
                    get();
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    System.out.println(Messages.get("gui.log.actionFailed", actionName, cause.getMessage()));
                    showError(Messages.get("gui.error.actionFailed", actionName, cause.getMessage()));
                }
            }
        }.execute();
    }

    /**
     * Toggles the load/generate/prefetch buttons and the wait cursor, and optionally logs a status message.
     *
     * @param busy    {@code true} to disable the buttons and show the wait cursor
     * @param message status line to print, or {@code null} to log nothing
     */
    public void setBusy(boolean busy, String message) {
        loadButton.setEnabled(!busy);
        generateButton.setEnabled(!busy && !tableModel.getRows().isEmpty());
        prefetchButton.setEnabled(!busy);

        frame.setCursor(busy ? Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR) : Cursor.getDefaultCursor());

        if (progressBar != null) {
            progressBar.setVisible(busy);
            progressBar.setIndeterminate(busy);
        }
        if (statusLabel != null) {
            statusLabel.setText(busy ? (message != null ? message : Messages.get("gui.status.working"))
                    : Messages.get("gui.status.ready"));
        }

        if (message != null)
            System.out.println(message);
    }

    private JLabel statusLabel;
    private JProgressBar progressBar;

    /** Attaches the status-bar widgets that {@link #setBusy} updates; both may be {@code null}. */
    public void setStatusWidgets(JLabel statusLabel, JProgressBar progressBar) {
        this.statusLabel = statusLabel;
        this.progressBar = progressBar;
    }

    /** Shows a modal error dialog with the given message, parented to the main window. */
    public void showError(String message) {
        JOptionPane.showMessageDialog(frame, message, Messages.get("gui.dialog.errorTitle"), JOptionPane.ERROR_MESSAGE);
    }
}
