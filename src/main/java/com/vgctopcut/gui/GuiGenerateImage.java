package com.vgctopcut.gui;

import com.vgctopcut.Constants;
import com.vgctopcut.parsing.Teams;
import com.vgctopcut.render.LocalRender;
import com.vgctopcut.render.Player;
import com.vgctopcut.resources.Messages;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Handles the GUI's "Generate Image" action: validates the table/form, renders the top-cut PNG in the background, and shows a preview. */
public class GuiGenerateImage {
    private File lastOutputFile;
    private final JTextField tourNameField;
    private final JTextField formatField;
    private final RowsTableModel tableModel;
    private final JTextField dateField;
    private final JComboBox<String> tourTypeCombo;
    private final JComboBox<String> divisionCombo;
    private final JTextField outputField;
    private final JButton openOutputButton;
    private final JLabel previewLabel;
    private final GuiStandings standings;
    private final GuiHelpers helper;

    /** Wires this handler to the form fields, table, and buttons it reads from/updates; rendering starts via {@link #onGenerate()}. */
    public GuiGenerateImage(RowsTableModel tableModel, JTextField tourNameField, JTextField formatField,
                            JTextField dateField, JTextField outputField, JComboBox<String> tourTypeCombo,
                            JComboBox<String> divisionCombo, JButton openOutputButton, JLabel previewLabel,
                            GuiHelpers helper, GuiStandings standings) {
        this.tableModel = tableModel;
        this.tourNameField = tourNameField;
        this.formatField = formatField;
        this.dateField = dateField;
        this.outputField = outputField;
        this.tourTypeCombo = tourTypeCombo;
        this.divisionCombo = divisionCombo;
        this.openOutputButton = openOutputButton;
        this.previewLabel = previewLabel;

        this.helper = helper;
        this.standings = standings;
    }

    /**
     * Validates the standings table and tournament fields, then (if valid) matches each row to a PDF
     * team and renders the top-cut image on a background thread, updating the preview when done.
     */
    public void onGenerate() {
        List<RowData> rows = tableModel.getRows();
        List<String> blanks = new ArrayList<>();

        String tourName = tourNameField.getText().strip();
        String tourFormat = formatField.getText().strip();
        String date = dateField.getText().strip();

        if (rows.isEmpty()) {
            helper.showError(Messages.get("gui.error.noRowsToRender"));
            return;
        }

        if (tourName.isEmpty() || tourFormat.isEmpty() || date.isEmpty()) {
            helper.showError(Messages.get("gui.error.tourFieldsRequired"));
            return;
        }

        for (RowData r : rows) {
            if (r.getName().isBlank() || r.getRecord().isBlank())
                blanks.add(r.getName().isBlank() ? Messages.get("gui.blankName") : r.getName());
        }

        if (!blanks.isEmpty()) {
            helper.showError(Messages.get("gui.error.blanksFilledIn", String.join(", ", blanks)));
            return;
        }

        String tourType = (String) tourTypeCombo.getSelectedItem();
        String division = (String) divisionCombo.getSelectedItem();
        if (division == null || "auto".equals(division))
            division = "master";

        String outputText = outputField.getText().strip();
        File outputPath = outputText.isEmpty() ? new File(tourName + "-top-cut.png") : new File(outputText);
        final String finalDivision = division;

        helper.setBusy(true, Messages.get("gui.log.renderingImage"));
        helper.runInBackground(() -> {
            List<Player> rankedPlayers = new ArrayList<>();
            for (RowData row : rows) {
                String teamName = Teams.matchTeam(row.getName(), standings.getTeams());
                rankedPlayers.add(new Player(row.getName(), row.getRecord(), standings.getTeams().get(teamName)));
            }
            Map<String, Integer> divisions = new HashMap<>();
            divisions.put("junior", 0);
            divisions.put("senior", 0);
            divisions.put("master", 0);
            divisions.put(finalDivision, rankedPlayers.size());

            LocalRender.renderTopcut(tourName, tourType, date, tourFormat, divisions, rankedPlayers, outputPath);
            System.out.println(Messages.get("gui.log.wroteOutput", outputPath.getAbsolutePath()));
            lastOutputFile = outputPath;

            BufferedImage image = ImageIO.read(outputPath);
            SwingUtilities.invokeLater(() -> {
                showPreview(image);
                openOutputButton.setEnabled(true);
            });
            return null;
        }, "Generate Image");
    }

    private void showPreview(BufferedImage image) {
        int maxWidth = 380;
        int width = image.getWidth(), height = image.getHeight();

        double scale = Math.min(1.0, maxWidth / (double) width);
        int w = (int) (width * scale), h = (int) (height * scale);

        Image scaled = image.getScaledInstance(w, h, Image.SCALE_SMOOTH);
        previewLabel.setIcon(new ImageIcon(scaled));
        previewLabel.setText(null);
    }

    /** Opens the OS file browser at the folder containing the last successfully rendered image, if any. */
    public void openOutputFolder() {
        if (lastOutputFile == null)
            return;

        try {
            File parent = lastOutputFile.getAbsoluteFile().getParentFile();
            Desktop.getDesktop().open(parent);
        } catch (Exception e) {
            helper.showError(Messages.get("gui.error.openOutputFolder", e.getMessage()));
        }
    }
}
