package com.vgctopcut.batchtopcut;

import com.vgctopcut.parsing.StandingsJson;
import com.vgctopcut.parsing.Teams;
import com.vgctopcut.parsing.ocr.StandingsOcr;
import com.vgctopcut.parsing.pdf.MonSet;
import com.vgctopcut.parsing.tdf.TdfParser;
import com.vgctopcut.resources.Messages;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Resolves a set of standings rows for the CLI: from a .tdf file, a
 * pre-filled --standings-json draft, or OCR (writing a draft and exiting if
 * OCR couldn't confidently resolve everyone).
 */
final class BatchStandings {
    private BatchStandings() {}


    static Map<String, List<MonSet>> loadTeamsOrExit(File pdfsDir) throws IOException {
        Map<String, List<MonSet>> teams = Teams.loadTeams(pdfsDir);
        for (var e : teams.entrySet()) {
            if (e.getValue().size() != 6) {
                System.out.println(Messages.get("cli.log.warnPokemonCount", e.getValue().size(), e.getKey()));
            }
        }
        if (teams.isEmpty()) {
            System.err.println(Messages.get("cli.error.noPdfsFound", pdfsDir));
            System.exit(1);
        }
        return teams;
    }

    static Resolution resolve(File standings, String standingsJsonArg, String divisionArg,
                              Map<String, List<MonSet>> teams) throws Exception {
        if (standings.getName().toLowerCase().endsWith(".tdf")) {
            TdfParser.ParseResult result = TdfParser.parseTdf(standings, divisionArg);
            List<StandingsEntry> rows = new ArrayList<>();
            for (TdfParser.StandingsRow r : result.rows()) rows.add(new StandingsEntry(r.name(), r.record()));
            return new Resolution(rows, result.divisionUsed());
        }

        if (standingsJsonArg != null) {
            List<StandingsEntry> rows = loadStandingsJson(new File(standingsJsonArg));
            return new Resolution(rows, divisionArg != null ? divisionArg : "master");
        }

        StandingsOcr.ExtractResult ocrResult = StandingsOcr.extractStandings(standings, new ArrayList<>(teams.keySet()));
        if (!ocrResult.warnings().isEmpty()) {
            File draft = draftPathFor(standings);
            writeDraft(ocrResult.rows(), draft);
            System.out.println(Messages.get("cli.log.ocrUnresolved"));
            for (String w : ocrResult.warnings()) System.out.println(Messages.get("cli.log.warningBullet", w));
            System.out.println(Messages.get("cli.log.draftWritten", draft));
            System.out.println(Messages.get("cli.log.rerunWith", draft));
            System.exit(1);
            return null; // unreachable: System.exit terminates the JVM
        }

        List<StandingsEntry> rows = new ArrayList<>();
        for (StandingsOcr.StandingsRow r : ocrResult.rows()) rows.add(new StandingsEntry(r.name(), r.record()));
        return new Resolution(rows, divisionArg != null ? divisionArg : "master");
    }

    private static File draftPathFor(File standingsPath) {
        String path = standingsPath.getPath();
        int dot = path.lastIndexOf('.');
        String stem = dot >= 0 ? path.substring(0, dot) : path;
        return new File(stem + ".standings.json");
    }

    private static void writeDraft(List<StandingsOcr.StandingsRow> rows, File path) throws IOException {
        List<StandingsJson.Row> jsonRows = new ArrayList<>();
        for (StandingsOcr.StandingsRow r : rows) jsonRows.add(new StandingsJson.Row(r.name(), r.record()));
        StandingsJson.write(jsonRows, path);
    }

    private static List<StandingsEntry> loadStandingsJson(File path) throws IOException {
        List<StandingsEntry> rows = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (StandingsJson.Row r : StandingsJson.read(path)) {
            if (r.record() == null || r.record().isEmpty()) missing.add(r.name());
            rows.add(new StandingsEntry(r.name(), r.record()));
        }
        if (!missing.isEmpty()) {
            System.err.println(Messages.get("cli.error.missingRecords", path, String.join(", ", missing)));
            System.exit(1);
        }
        return rows;
    }
}
