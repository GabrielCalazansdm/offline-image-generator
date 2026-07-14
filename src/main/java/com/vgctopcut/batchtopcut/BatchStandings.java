package com.vgctopcut.batchtopcut;

import com.vgctopcut.parsing.Teams;
import com.vgctopcut.parsing.ocr.StandingsOcr;
import com.vgctopcut.parsing.pdf.MonSet;
import com.vgctopcut.parsing.tdf.TdfParser;
import com.vgctopcut.resources.Messages;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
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
        JSONArray players = new JSONArray();
        for (StandingsOcr.StandingsRow r : rows) {
            JSONObject obj = new JSONObject();
            obj.put("name", r.name());
            obj.put("record", r.record() == null ? JSONObject.NULL : r.record());
            players.put(obj);
        }
        JSONObject payload = new JSONObject();
        payload.put("players", players);
        Files.writeString(path.toPath(), payload.toString(2), StandardCharsets.UTF_8);
    }

    private static List<StandingsEntry> loadStandingsJson(File path) throws IOException {
        String text = Files.readString(path.toPath(), StandardCharsets.UTF_8);
        JSONObject payload = new JSONObject(text);
        JSONArray players = payload.getJSONArray("players");
        List<StandingsEntry> rows = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (int i = 0; i < players.length(); i++) {
            JSONObject p = players.getJSONObject(i);
            String name = p.getString("name");
            String record = p.isNull("record") ? null : p.optString("record", null);
            if (record == null || record.isEmpty()) missing.add(name);
            rows.add(new StandingsEntry(name, record));
        }
        if (!missing.isEmpty()) {
            System.err.println(Messages.get("cli.error.missingRecords", path, String.join(", ", missing)));
            System.exit(1);
        }
        return rows;
    }
}
