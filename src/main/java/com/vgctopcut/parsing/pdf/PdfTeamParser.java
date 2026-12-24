package com.vgctopcut.parsing.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.util.*;

/**
 * Parses a Pokemon VGC "Team List (For Opponents)" tournament PDF into a
 * list of per-Pokemon maps (species, item, ability, nature, move1..move4).
 *
 * That sheet does not include Tera Type, EVs or IVs (hidden from opponents
 * by design), so none of those fields are available here.
 *
 * PDFBox's PDFTextStripper.writeString() callback already hands us each
 * table cell's full text as one coherent unit with an accurate position
 * (this PDF's content stream shows one Tj-run per cell, e.g. "Held Item" and
 * "Light Clay" each arrive whole) — so unlike a character-level extractor,
 * there's no need to re-segment words ourselves; each call is bucketed
 * directly into a column by its x0, mirroring the original word-level
 * left/right label/value split.
 */
public class PdfTeamParser {

    private static final Map<String, String> FIELD_LABELS = new LinkedHashMap<>();
    static {
        FIELD_LABELS.put("pokemon", "species");
        FIELD_LABELS.put("stat alignment", "nature");
        FIELD_LABELS.put("ability", "ability");
        FIELD_LABELS.put("held item", "item");
        FIELD_LABELS.put("move 1", "move1");
        FIELD_LABELS.put("move 2", "move2");
        FIELD_LABELS.put("move 3", "move3");
        FIELD_LABELS.put("move 4", "move4");
    }

    private static final double LEFT_LABEL_MAX_X = 90;
    private static final double LEFT_VALUE_MAX_X = 300;
    private static final double RIGHT_LABEL_MAX_X = 380;
    private static final double LINE_TOLERANCE = 3;

    private static final Map<String, String> GRID_FIELD_LABELS = new LinkedHashMap<>();
    static {
        GRID_FIELD_LABELS.put("nature", "nature");
        GRID_FIELD_LABELS.put("ability", "ability");
        GRID_FIELD_LABELS.put("item", "item");
        GRID_FIELD_LABELS.put("move 1", "move1");
        GRID_FIELD_LABELS.put("move 2", "move2");
        GRID_FIELD_LABELS.put("move 3", "move3");
        GRID_FIELD_LABELS.put("move 4", "move4");
    }
    private static final java.util.regex.Pattern GRID_POKEMON_LABEL =
        java.util.regex.Pattern.compile("^pokemon \\d+$");
    private static final String GRID_LANGUAGE_COLUMN = "EN";

    private static final java.util.regex.Pattern PLAYER_NAME_LINE =
        java.util.regex.Pattern.compile("^(.+?)\\s*\\|\\s*Player\\s*ID\\s*:.*$", java.util.regex.Pattern.CASE_INSENSITIVE);

    /**
     * Reads the player's name off a team-list PDF's header line (e.g. "Ana Cláudia Lira | Player ID:
     * 4714372", from the Play Smart List Engine format), for renaming the file to match.
     *
     * @param pdfFile a team-list PDF
     * @return the player's name, or {@code null} if the PDF's first line isn't in a recognized
     *         "Name | Player ID: ..." format
     * @throws IOException if the PDF can't be read
     */
    public static String extractPlayerName(File pdfFile) throws IOException {
        List<Word> words = extractWords(pdfFile);
        if (words.isEmpty()) return null;

        double topmostTop = words.stream().mapToDouble(Word::getTop).min().orElseThrow();
        String headerLine = words.stream()
            .filter(w -> Math.abs(w.getTop() - topmostTop) <= LINE_TOLERANCE)
            .min(Comparator.comparingDouble(Word::getX0))
            .map(Word::getText)
            .orElse("");

        java.util.regex.Matcher m = PLAYER_NAME_LINE.matcher(headerLine);
        return m.matches() ? m.group(1).strip() : null;
    }


    private static String normalizePokemonChar(String text) {
        return text.replace("Pok�mon", "Pokemon").replace("Pokémon", "Pokemon");
    }

    private static List<Word> extractWords(File pdfFile) throws IOException {
        List<Word> words = new ArrayList<>();

        try (PDDocument doc = PDDocument.load(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper() {
                @Override
                protected void writeString(String text, List<TextPosition> textPositions) {
                    if (textPositions.isEmpty() || text.isBlank())
                        return;

                    TextPosition first = textPositions.getFirst();
                    double x0 = first.getXDirAdj();
                    double top = first.getYDirAdj() - first.getHeightDir();
                    words.add(new Word(top, x0, normalizePokemonChar(text.strip())));
                }
            };
            stripper.setSortByPosition(true);
            stripper.writeText(doc, new StringWriter());
        }

        return words;
    }

    private static List<Row> extractRows(File pdfFile) throws IOException {
        List<Word> words = extractWords(pdfFile);
        words.sort(Comparator.comparingDouble(Word::getTop).thenComparingDouble(Word::getX0));

        List<Row> rows = new ArrayList<>();
        for (Word w : words) {
            Row placed = null;
            for (Row row : rows) {
                if (Math.abs(row.getTop() - w.getTop()) <= LINE_TOLERANCE) {
                    placed = row;
                    break;
                }
            }
            if (placed == null) {
                placed = new Row();
                placed.setTop(w.getTop());
                rows.add(placed);
            }
            placed.getWords().add(w);
        }
        rows.sort(Comparator.comparingDouble(Row::getTop));
        return rows;
    }

    private record SplitLine(String leftLabel, String leftValue, String rightLabel, String rightValue) {}

    private static SplitLine splitLine(List<Word> words) {
        List<String> leftLabel = new ArrayList<>(), leftValue = new ArrayList<>();
        List<String> rightLabel = new ArrayList<>(), rightValue = new ArrayList<>();
        List<Word> sorted = new ArrayList<>(words);
        sorted.sort(words.getFirst());
        for (Word w : sorted) {
            double x = w.getX0();
            if (x < LEFT_LABEL_MAX_X)
                leftLabel.add(w.getText());
            else if (x < LEFT_VALUE_MAX_X)
                leftValue.add(w.getText());
            else if (x < RIGHT_LABEL_MAX_X)
                rightLabel.add(w.getText());
            else
                rightValue.add(w.getText());
        }
        return new SplitLine(
            String.join(" ", leftLabel).strip(),
            String.join(" ", leftValue).strip(),
            String.join(" ", rightLabel).strip(),
            String.join(" ", rightValue).strip()
        );
    }

    /**
     * @param pdfFile a "Team List (For Opponents)" tournament PDF, in either the official
     *                two-Pokemon-per-row layout or the Play Smart List Engine per-language-column layout
     * @return the six parsed Pokemon sets, in sheet reading order
     * @throws IOException if the PDF can't be read
     */
    public static List<MonSet> parseSets(File pdfFile) throws IOException {
        List<Row> rows = extractRows(pdfFile);
        Row header = findLanguageGridHeader(rows);
        if (header != null) {
            return parseLanguageGridSets(rows, header);
        }

        List<MonSet> leftSets = new ArrayList<>(), rightSets = new ArrayList<>();
        MonSet leftCurrent = null, rightCurrent = null;

        for (Row row : rows) {
            SplitLine split = splitLine(row.getWords());

            String leftKey = split.leftLabel().toLowerCase();
            if (FIELD_LABELS.containsKey(leftKey)) {
                String field = FIELD_LABELS.get(leftKey);
                if (field.equals("species")) {
                    if (leftCurrent != null) leftSets.add(leftCurrent);
                    leftCurrent = new MonSet();
                }

                if (leftCurrent != null && !split.leftValue().isEmpty()) {
                    leftCurrent.put(field, split.leftValue());
                }
            }

            String rightKey = split.rightLabel().toLowerCase();
            if (FIELD_LABELS.containsKey(rightKey)) {
                String field = FIELD_LABELS.get(rightKey);
                if (field.equals("species")) {
                    if (rightCurrent != null) rightSets.add(rightCurrent);
                    rightCurrent = new MonSet();
                }

                if (rightCurrent != null && !split.rightValue().isEmpty()) {
                    rightCurrent.put(field, split.rightValue());
                }
            }
        }
        if (leftCurrent != null)
            leftSets.add(leftCurrent);
        if (rightCurrent != null)
            rightSets.add(rightCurrent);

        List<MonSet> sets = new ArrayList<>();
        int n = Math.min(leftSets.size(), rightSets.size());
        for (int i = 0; i < n; i++) {
            sets.add(leftSets.get(i));
            sets.add(rightSets.get(i));
        }

        List<MonSet> result = new ArrayList<>();
        for (MonSet s : sets) {
            if (s.get("species") != null && !s.get("species").isEmpty()) result.add(s);
        }

        return result;
    }

    /**
     * Play Smart List Engine sheets (e.g. "Sharp League" tournaments) transpose the table: each
     * row is a field ("Pokemon N", "Nature", "Ability", ...) and each column is a language
     * (EN, ES-EU, ES-LA, ...), rather than two Pokemon side by side with label/value pairs.
     *
     * @return the header row listing language codes (e.g. "EN", "ES-EU", ...), or {@code null}
     *         if {@code rows} isn't in that layout
     */
    private static Row findLanguageGridHeader(List<Row> rows) {
        for (Row row : rows) {
            for (Word w : row.getWords()) {
                if (w.getText().equalsIgnoreCase(GRID_LANGUAGE_COLUMN)) return row;
            }
        }
        return null;
    }

    /** @return [lo, hi) x-range of the {@link #GRID_LANGUAGE_COLUMN} column, from the header row's language positions */
    private static double[] languageColumnRange(Row header) {
        List<Word> sorted = new ArrayList<>(header.getWords());
        sorted.sort(Comparator.comparingDouble(Word::getX0));

        int idx = -1;
        for (int i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).getText().equalsIgnoreCase(GRID_LANGUAGE_COLUMN)) {
                idx = i;
                break;
            }
        }

        double lo = idx <= 0 ? 0 : (sorted.get(idx - 1).getX0() + sorted.get(idx).getX0()) / 2;
        double hi = idx == sorted.size() - 1
            ? Double.MAX_VALUE
            : (sorted.get(idx).getX0() + sorted.get(idx + 1).getX0()) / 2;
        return new double[]{lo, hi};
    }

    private static Word findGridLabel(List<Word> words) {
        for (Word w : words) {
            String norm = normalizePokemonChar(w.getText()).toLowerCase().strip();
            if (GRID_FIELD_LABELS.containsKey(norm) || GRID_POKEMON_LABEL.matcher(norm).matches()) {
                return w;
            }
        }
        return null;
    }

    private static List<MonSet> parseLanguageGridSets(List<Row> rows, Row header) {
        double[] range = languageColumnRange(header);
        List<MonSet> sets = new ArrayList<>();
        MonSet current = null;

        for (Row row : rows) {
            Word label = findGridLabel(row.getWords());
            if (label == null) continue;

            List<String> values = new ArrayList<>();
            for (Word w : row.getWords()) {
                if (w == label) continue;
                if (w.getX0() >= range[0] && w.getX0() < range[1]) values.add(w.getText());
            }
            String value = String.join(" ", values).strip();

            String norm = normalizePokemonChar(label.getText()).toLowerCase().strip();
            if (GRID_POKEMON_LABEL.matcher(norm).matches()) {
                if (current != null) sets.add(current);
                current = new MonSet();
                if (!value.isEmpty()) current.put("species", value);
            } else if (current != null && !value.isEmpty()) {
                current.put(GRID_FIELD_LABELS.get(norm), value);
            }
        }
        if (current != null) sets.add(current);

        List<MonSet> result = new ArrayList<>();
        for (MonSet s : sets) {
            if (s.get("species") != null && !s.get("species").isEmpty()) result.add(s);
        }
        return result;
    }
}
