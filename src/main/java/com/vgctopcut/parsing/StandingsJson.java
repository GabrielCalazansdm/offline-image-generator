package com.vgctopcut.parsing;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared JSON schema for a standings draft: {@code {"players":[{"name":..., "record":...}, ...]}}.
 * Written either as an OCR draft for a human to fix up, or saved directly from the GUI table, and
 * read back the same way by both the CLI ({@code --standings-json}) and the GUI.
 */
public final class StandingsJson {
    private StandingsJson() {
    }

    /** One player's name and record (record may be {@code null}/blank if not yet filled in). */
    public record Row(String name, String record) {
    }

    /**
     * @param rows rows to write, in order
     * @param path file to write the JSON draft to
     * @throws IOException if the file can't be written
     */
    public static void write(List<Row> rows, File path) throws IOException {
        JSONArray players = new JSONArray();
        for (Row r : rows) {
            JSONObject obj = new JSONObject();
            obj.put("name", r.name());
            obj.put("record", r.record() == null || r.record().isEmpty() ? JSONObject.NULL : r.record());
            players.put(obj);
        }
        JSONObject payload = new JSONObject();
        payload.put("players", players);
        Files.writeString(path.toPath(), payload.toString(2), StandardCharsets.UTF_8);
    }

    /**
     * @param path a JSON draft previously written by {@link #write}
     * @return the rows, in file order (a row's {@code record} is {@code null} if it was blank/missing)
     * @throws IOException if the file can't be read or isn't valid JSON in the expected shape
     */
    public static List<Row> read(File path) throws IOException {
        return rowsFromPlayers(new JSONObject(Files.readString(path.toPath(), StandardCharsets.UTF_8)));
    }

    /**
     * The GUI's full save/restore unit: every form field plus the standings table, so a session can
     * be picked back up exactly where it was left off (unlike {@link Row}, which is just the OCR/CLI
     * draft schema of names+records). Any field may be blank/default if it was never filled in.
     */
    public record Session(
        String pdfsDir, String standingsPath, String tourName, String format, String date,
        String tourType, String division, String outputPath, String logo,
        boolean transparentBackground, int scale, List<Row> players
    ) {
    }

    /**
     * @param session the full form state (and table rows) to write
     * @param path    file to write the session to
     * @throws IOException if the file can't be written
     */
    public static void writeSession(Session session, File path) throws IOException {
        JSONArray players = new JSONArray();
        for (Row r : session.players()) {
            JSONObject obj = new JSONObject();
            obj.put("name", r.name());
            obj.put("record", r.record() == null || r.record().isEmpty() ? JSONObject.NULL : r.record());
            players.put(obj);
        }
        JSONObject payload = new JSONObject();
        payload.put("pdfsDir", session.pdfsDir());
        payload.put("standings", session.standingsPath());
        payload.put("tourName", session.tourName());
        payload.put("format", session.format());
        payload.put("date", session.date());
        payload.put("tourType", session.tourType());
        payload.put("division", session.division());
        payload.put("output", session.outputPath());
        payload.put("logo", session.logo());
        payload.put("transparentBackground", session.transparentBackground());
        payload.put("scale", session.scale());
        payload.put("players", players);
        Files.writeString(path.toPath(), payload.toString(2), StandardCharsets.UTF_8);
    }

    /**
     * Reads a session previously written by {@link #writeSession}. Also accepts a plain
     * {@link #write} draft (players-only): the extra fields simply come back blank/default, since
     * this reads each one with a fallback rather than requiring it.
     *
     * @param path file to read the session from
     * @return the restored session
     * @throws IOException if the file can't be read or isn't valid JSON in the expected shape
     */
    public static Session readSession(File path) throws IOException {
        JSONObject payload = new JSONObject(Files.readString(path.toPath(), StandardCharsets.UTF_8));
        return new Session(
            payload.optString("pdfsDir", ""),
            payload.optString("standings", ""),
            payload.optString("tourName", ""),
            payload.optString("format", ""),
            payload.optString("date", ""),
            payload.optString("tourType", ""),
            payload.optString("division", ""),
            payload.optString("output", ""),
            payload.optString("logo", ""),
            payload.optBoolean("transparentBackground", false),
            payload.optInt("scale", 1),
            rowsFromPlayers(payload)
        );
    }

    private static List<Row> rowsFromPlayers(JSONObject payload) {
        JSONArray players = payload.getJSONArray("players");
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < players.length(); i++) {
            JSONObject p = players.getJSONObject(i);
            String name = p.getString("name");
            String record = p.isNull("record") ? null : p.optString("record", null);
            rows.add(new Row(name, record));
        }
        return rows;
    }
}
