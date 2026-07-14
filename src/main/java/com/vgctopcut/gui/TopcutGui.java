package com.vgctopcut.gui;

import com.vgctopcut.Constants;
import com.vgctopcut.resources.Messages;
import com.vgctopcut.resources.Resources;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.File;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.*;

/**
 * Desktop GUI for the batch top-cut generator: load PDF teams and standings (from a .tdf file or OCR)
 * into an editable table, then render the top-cut PNG. Delegates the "load" and "generate" actions to
 * {@link GuiStandings} and {@link GuiGenerateImage} respectively, sharing state via {@link GuiHelpers}.
 */
public class TopcutGui {
    private static final String[] TOUR_TYPES = {
            "WEEKLY", "GRASSROOTS", "PREMIER", "MSS", "REGIONAL", "INTERNATIONAL",
            "WORLDS", "CUP", "CHALLENGE", "OLDREGIONAL", "OLDINTERNATIONAL",
            "GREATBALL", "ULTRABALL", "PREMIERBALL", "MASTERBALL",
    };

    private final JFrame frame = new JFrame(Messages.get("gui.title"));
    private final JTextField pdfsDirField = new JTextField();
    private final JTextField standingsField = new JTextField();
    private final JTextField tourNameField = new JTextField(Messages.get("gui.default.tourName"));
    private final JTextField formatField = new JTextField(Messages.get("gui.default.format"));
    private final JTextField dateField = new JTextField();
    private final JTextField outputField = new JTextField();
    private final JComboBox<String> tourTypeCombo = new JComboBox<>(TOUR_TYPES);
    private final JComboBox<String> divisionCombo = new JComboBox<>(new String[]{"auto", "junior", "senior", "master"});
    private final RowsTableModel tableModel = new RowsTableModel();
    private final JTable table = new JTable(tableModel);
    private final JTextArea logArea = new JTextArea();
    private final JLabel previewLabel = new JLabel(Messages.get("gui.preview.placeholder"), SwingConstants.CENTER);
    private final JButton loadButton = new JButton(Messages.get("gui.button.load"));
    private final JButton generateButton = new JButton(Messages.get("gui.button.generate"));
    private final JButton openOutputButton = new JButton(Messages.get("gui.button.openOutput"));
    private final JButton prefetchButton = new JButton(Messages.get("gui.button.prefetch"));

    private final GuiHelpers helper;
    private final GuiStandings standings;
    private final GuiGenerateImage generateImage;

    /** Builds and shows the main window, wiring up all panels, buttons, and background-task handlers. */
    public TopcutGui() {
        helper = new GuiHelpers(frame, loadButton, generateButton, prefetchButton, tableModel);
        standings = new GuiStandings(tableModel,pdfsDirField,standingsField,divisionCombo,generateButton,helper);

        generateImage = new GuiGenerateImage( tableModel,  tourNameField,  formatField,
                 dateField,  outputField,  tourTypeCombo,
                 divisionCombo,  openOutputButton,  previewLabel,
                 helper,  standings);

        tourTypeCombo.setEditable(true);

        redirectSystemOutToLog();
        buildLayout();
        wireActions();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1050, 820);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void buildLayout() {
        frame.setLayout(new BorderLayout(8, 8));
        frame.add(buildFormPanel(), BorderLayout.NORTH);
        frame.add(buildCenterSplit(), BorderLayout.CENTER);
        frame.add(buildLogPanel(), BorderLayout.SOUTH);
    }

    private JComponent buildFormPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(8, 8, 8, 8));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 3, 3, 3);
        c.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        row = addFileRow(panel, c, row, Messages.get("gui.field.pdfsDir"), pdfsDirField, true);
        row = addFileRow(panel, c, row, Messages.get("gui.field.standings"), standingsField, false);
        row = addFieldRow(panel, c, row, Messages.get("gui.field.tourName"), tourNameField);
        row = addFieldRow(panel, c, row, Messages.get("gui.field.format"), formatField);
        row = addFieldRow(panel, c, row, Messages.get("gui.field.date"), dateField);

        c.gridx = 0;
        c.gridy = row;
        c.weightx = 0;
        panel.add(new JLabel(Messages.get("gui.field.tourType")), c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(tourTypeCombo, c);
        c.gridx = 2;
        c.weightx = 0;
        panel.add(new JLabel(Messages.get("gui.field.division")), c);
        c.gridx = 3;
        c.weightx = 1;
        panel.add(divisionCombo, c);
        row++;

        row = addFileRow(panel, c, row, Messages.get("gui.field.output"), outputField, false);

        c.gridx = 0;
        c.gridy = row;
        c.gridwidth = 4;
        c.weightx = 1;
        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT));
        buttonRow.add(loadButton);
        buttonRow.add(generateButton);
        buttonRow.add(openOutputButton);
        buttonRow.add(prefetchButton);
        openOutputButton.setEnabled(false);
        generateButton.setEnabled(false);
        prefetchButton.setToolTipText(Messages.get("gui.tooltip.prefetch"));
        panel.add(buttonRow, c);

        return panel;
    }

    private int addFieldRow(JPanel panel, GridBagConstraints c, int row, String label, JTextField field) {
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.gridwidth = 3;
        c.weightx = 1;
        panel.add(field, c);
        return row + 1;
    }

    private int addFileRow(JPanel panel, GridBagConstraints c, int row, String label, JTextField field, boolean directory) {
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 1;
        c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.gridwidth = 2;
        c.weightx = 1;
        panel.add(field, c);
        c.gridx = 3;
        c.gridwidth = 1;
        c.weightx = 0;
        JButton browse = new JButton(Messages.get("gui.button.browse"));
        browse.addActionListener(e -> browseFor(field, directory));
        panel.add(browse, c);
        return row + 1;
    }

    private void browseFor(JTextField field, boolean directory) {
        JFileChooser chooser = new JFileChooser();
        if (directory) {
            chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        } else if (field == standingsField) {
            chooser.setFileFilter(new FileNameExtensionFilter(
                    Messages.get("gui.filter.standings"), "jpg", "jpeg", "png", "bmp", "gif", "tdf"));
        } else if (field == outputField) {
            chooser.setFileFilter(new FileNameExtensionFilter(Messages.get("gui.filter.png"), "png"));
            chooser.setDialogType(JFileChooser.SAVE_DIALOG);
        }
        if (!field.getText().isBlank()) {
            File current = new File(field.getText());
            if (current.getParentFile() != null && current.getParentFile().isDirectory()) {
                chooser.setCurrentDirectory(current.getParentFile());
            }
        }
        int result = chooser.showOpenDialog(frame);
        if (result == JFileChooser.APPROVE_OPTION) {
            field.setText(chooser.getSelectedFile().getAbsolutePath());
        }
    }

    private JComponent buildCenterSplit() {
        JPanel tablePanel = new JPanel(new BorderLayout(4, 4));
        tablePanel.setBorder(BorderFactory.createTitledBorder(
                Messages.get("gui.border.standingsTable")));
        table.setRowHeight(24);
        table.getColumnModel().getColumn(0).setMaxWidth(40);
        tablePanel.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel rowButtons = getJPanel();
        tablePanel.add(rowButtons, BorderLayout.SOUTH);

        previewLabel.setVerticalAlignment(SwingConstants.TOP);
        JScrollPane previewScroll = new JScrollPane(previewLabel);
        previewScroll.setBorder(BorderFactory.createTitledBorder(Messages.get("gui.border.preview")));
        previewScroll.setPreferredSize(new Dimension(420, 400));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, tablePanel, previewScroll);
        split.setResizeWeight(0.6);
        return split;
    }

    private JPanel getJPanel() {
        JPanel rowButtons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton up = new JButton(Messages.get("gui.button.moveUp"));
        JButton down = new JButton(Messages.get("gui.button.moveDown"));
        JButton addRow = new JButton(Messages.get("gui.button.addRow"));
        JButton removeRow = new JButton(Messages.get("gui.button.removeRow"));
        up.addActionListener(e -> tableModel.moveSelected(table, -1));
        down.addActionListener(e -> tableModel.moveSelected(table, 1));
        addRow.addActionListener(e -> tableModel.addRow());
        removeRow.addActionListener(e -> tableModel.removeSelected(table));
        rowButtons.add(up);
        rowButtons.add(down);
        rowButtons.add(addRow);
        rowButtons.add(removeRow);
        return rowButtons;
    }

    private JComponent buildLogPanel() {
        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setPreferredSize(new Dimension(100, 160));
        scroll.setBorder(BorderFactory.createTitledBorder(Messages.get("gui.border.log")));
        return scroll;
    }

    private void redirectSystemOutToLog() {
        PrintStream original = System.out;
        OutputStream teeStream = new OutputStream() {
            private final StringBuilder buf = new StringBuilder();

            @Override
            public void write(int b) {
                original.write(b);
                if (b == '\n') {
                    String line = buf.toString();
                    buf.setLength(0);
                    SwingUtilities.invokeLater(() -> appendLog(line));
                } else {
                    buf.append((char) b);
                }
            }
        };
        System.setOut(new PrintStream(teeStream, true));
    }

    private void appendLog(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void wireActions() {
        loadButton.addActionListener(e -> standings.onLoadStandings());
        generateButton.addActionListener(e -> generateImage.onGenerate());
        openOutputButton.addActionListener(e -> generateImage.openOutputFolder());
        prefetchButton.addActionListener(e -> onPrefetchAll());
    }

    private void onPrefetchAll() {
        int confirm = JOptionPane.showConfirmDialog(frame,
                Messages.get("gui.dialog.prefetchConfirm"),
                Messages.get("gui.dialog.prefetchTitle"), JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        prefetchButton.setEnabled(false);
        helper.setBusy(true, Messages.get("gui.log.prefetchingAll"));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                Resources.prefetchAllSprites();
                return null;
            }

            @Override
            protected void done() {
                helper.setBusy(false, null);
                prefetchButton.setEnabled(true);
                try {
                    get();
                    System.out.println(Messages.get("gui.log.prefetchComplete"));
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    System.out.println(Messages.get("gui.log.prefetchFailed", cause.getMessage()));
                }
            }
        }.execute();
    }

}
