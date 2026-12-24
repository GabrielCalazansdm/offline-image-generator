package com.vgctopcut.gui;

import com.vgctopcut.parsing.StandingsJson;
import com.vgctopcut.parsing.Teams;
import com.vgctopcut.parsing.ocr.StandingsOcr;
import com.vgctopcut.parsing.pdf.MonSet;
import com.vgctopcut.parsing.tdf.TdfParser;
import com.vgctopcut.resources.Messages;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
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
    private final JButton saveStandingsButton;
    private final GuiHelpers helper;

    /** Wires this handler to the form fields, table, and helper it reads from/updates; loading starts via {@link #onLoadStandings()}. */
    public GuiStandings(RowsTableModel tableModel, JTextField pdfsDirField, JTextField standingsField,
                        JComboBox<String> divisionCombo, JButton generateButton, JButton saveStandingsButton, GuiHelpers helper) {
        this.tableModel = tableModel;
        this.pdfsDirField = pdfsDirField;
        this.standingsField = standingsField;
        this.divisionCombo = divisionCombo;
        this.generateButton = generateButton;
        this.saveStandingsButton = saveStandingsButton;
        this.helper = helper;
        this.teams = new LinkedHashMap<>();
    }

    private java.util.function.Consumer<StandingsJson.Session> sessionListener;

    /**
     * Called (on the EDT) when standings are loaded from a {@code .json} file, so the window can fill
     * in the tournament fields (name, format, date, type, ...) saved alongside the players.
     */
    public void setSessionListener(java.util.function.Consumer<StandingsJson.Session> listener) {
        this.sessionListener = listener;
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
            Map<String, List<MonSet>> loadedTeams = loadTeamsWithWarnings(pdfsDir);

            List<RowData> rows = new ArrayList<>();
            String divisionUsed = divisionArg != null ? divisionArg : "master";

            String standingsLower = standingsFile.getName().toLowerCase();
            if (standingsLower.endsWith(".tdf")) {
                TdfParser.ParseResult result = TdfParser.parseTdf(standingsFile, divisionArg);
                divisionUsed = result.divisionUsed();
                for (TdfParser.StandingsRow r : result.rows()) rows.add(new RowData(r.name(), r.record()));
                System.out.println(Messages.get("gui.log.readTdfPlayers", rows.size(), divisionUsed));
            } else if (standingsLower.endsWith(".json")) {
                StandingsJson.Session session = StandingsJson.readSession(standingsFile);
                for (StandingsJson.Row r : session.players()) {
                    rows.add(new RowData(r.name(), r.record() == null ? "" : r.record()));
                }
                if (!session.division().isEmpty() && !"auto".equals(session.division()) && divisionArg == null)
                    divisionUsed = session.division();
                System.out.println(Messages.get("gui.log.readJsonPlayers", rows.size(), standingsFile));
                if (sessionListener != null) SwingUtilities.invokeLater(() -> sessionListener.accept(session));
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
                saveStandingsButton.setEnabled(true);
            });

            return null;
        }, "Load Standings");
    }

    private Map<String, List<MonSet>> loadTeamsWithWarnings(File pdfsDir) throws IOException {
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
        return loadedTeams;
    }

    /**
     * Re-loads just the PDF teams (no standings source involved) — used after restoring a saved
     * session, so Generate is usable again without the user having to re-pick the standings file.
     * A blank/invalid {@code pdfsDir} is silently skipped rather than erroring, since it just means
     * the session didn't have one saved.
     *
     * @param pdfsDir folder of per-player team PDFs
     */
    public void reloadTeams(File pdfsDir) {
        if (pdfsDir == null || !pdfsDir.isDirectory()) return;

        helper.setBusy(true, Messages.get("gui.log.loadingStandings"));
        helper.runInBackground(() -> {
            teams = loadTeamsWithWarnings(pdfsDir);
            SwingUtilities.invokeLater(() -> generateButton.setEnabled(!tableModel.getRows().isEmpty()));
            return null;
        }, "Load Teams");
    }
}
