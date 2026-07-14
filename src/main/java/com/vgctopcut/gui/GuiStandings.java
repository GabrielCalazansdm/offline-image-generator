package com.vgctopcut.gui;

import com.vgctopcut.parsing.Teams;
import com.vgctopcut.parsing.ocr.StandingsOcr;
import com.vgctopcut.parsing.pdf.MonSet;
import com.vgctopcut.parsing.tdf.TdfParser;
import com.vgctopcut.resources.Messages;

import javax.swing.*;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Handles the GUI's "Load Standings" action: loads PDF teams and standings (from a .tdf file or OCR) into the table. */
public class GuiStandings {
    private Map<String, List<MonSet>> teams;
    private final JTextField pdfsDirField;
    private final RowsTableModel tableModel;
    private final JTextField standingsField;
    private final JComboBox<String> divisionCombo;
    private final JButton generateButton;
    private final GuiHelpers helper;

    /** Wires this handler to the form fields, table, and helper it reads from/updates; loading starts via {@link #onLoadStandings()}. */
    public GuiStandings(RowsTableModel tableModel, JTextField pdfsDirField, JTextField standingsField,
                        JComboBox<String> divisionCombo, JButton generateButton, GuiHelpers helper) {
        this.tableModel = tableModel;
        this.pdfsDirField = pdfsDirField;
        this.standingsField = standingsField;
        this.divisionCombo = divisionCombo;
        this.generateButton = generateButton;
        this.helper = helper;
        this.teams = new LinkedHashMap<>();
    }

    /** @return the most recently loaded PDF teams, keyed by team (file stem) name; empty until a successful load */
    public Map<String, List<MonSet>> getTeams() {
        return teams;
    }

    /**
     * Loads PDF teams from the selected folder and standings from the selected file (a {@code .tdf}
     * file or, otherwise, OCR of a screenshot/photo), then populates the standings table in the
     * background, logging progress and any OCR warnings along the way.
     */
    public void onLoadStandings() {
        String pdfsDirText = pdfsDirField.getText().strip();
        String standingsText = standingsField.getText().strip();
        if (pdfsDirText.isEmpty() || standingsText.isEmpty()) {
            helper.showError(Messages.get("gui.error.pickFolderAndFile"));
            return;
        }
        File pdfsDir = new File(pdfsDirText);
        File standingsFile = new File(standingsText);
        if (!pdfsDir.isDirectory()) {
            helper.showError(Messages.get("gui.error.notFolder", pdfsDir));
            return;
        }
        if (!standingsFile.isFile()) {
            helper.showError(Messages.get("gui.error.notFile", standingsFile));
            return;
        }

        String selectedDivision = (String) divisionCombo.getSelectedItem();
        String divisionArg = "auto".equals(selectedDivision) ? null : selectedDivision;

        helper.setBusy(true, Messages.get("gui.log.loadingStandings"));
        helper.runInBackground(() -> {
            Map<String, List<MonSet>> loadedTeams = Teams.loadTeams(pdfsDir);
            if (loadedTeams.isEmpty()) {
                throw new IllegalStateException(Messages.get("gui.error.noPdfsFound", pdfsDir));
            }
            for (var entry : loadedTeams.entrySet()) {
                if (entry.getValue().size() != 6) {
                    System.out.println(Messages.get("gui.log.warnPokemonCount",
                            entry.getValue().size(), entry.getKey()));
                }
            }

            List<RowData> rows = new ArrayList<>();
            String divisionUsed = divisionArg != null ? divisionArg : "master";

            if (standingsFile.getName().toLowerCase().endsWith(".tdf")) {
                TdfParser.ParseResult result = TdfParser.parseTdf(standingsFile, divisionArg);
                divisionUsed = result.divisionUsed();
                for (TdfParser.StandingsRow r : result.rows()) rows.add(new RowData(r.name(), r.record()));
                System.out.println(Messages.get("gui.log.readTdfPlayers", rows.size(), divisionUsed));
            } else {
                StandingsOcr.ExtractResult ocrResult = StandingsOcr.extractStandings(standingsFile,
                        new ArrayList<>(loadedTeams.keySet()));
                for (StandingsOcr.StandingsRow r : ocrResult.rows()) {
                    rows.add(new RowData(r.name(), r.record() == null ? "" : r.record()));
                }

                if (ocrResult.warnings().isEmpty()) {
                    System.out.println(Messages.get("gui.log.ocrResolvedAll", rows.size()));
                } else {
                    System.out.println(Messages.get("gui.log.ocrUnresolved"));

                    for (String w : ocrResult.warnings())
                        System.out.println(Messages.get("gui.log.warningBullet", w));

                    System.out.println(Messages.get("gui.log.fixHighlightedRows"));
                }
            }

            teams = loadedTeams;

            final String finalDivision = divisionUsed;
            SwingUtilities.invokeLater(() -> {
                tableModel.setRows(rows);
                divisionCombo.setSelectedItem(finalDivision);
                generateButton.setEnabled(true);
            });

            return null;
        }, "Load Standings");
    }
}
