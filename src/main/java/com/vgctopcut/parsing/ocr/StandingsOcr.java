package com.vgctopcut.parsing.ocr;

import com.vgctopcut.resources.Messages;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Best-effort OCR extraction of a tournament standings/classification table
 * (rank order + W-L record per player) from a screenshot/photo, matched
 * against a list of known player names (typically the stems of the uploaded
 * PDF team sheets).
 *
 * Real standings screenshots are noisy (compression artifacts, wrapped long
 * names, stray marks) and tesseract can and does mangle individual rows, and
 * short names (e.g. "Tiago") can spuriously fuzzy-match inside a longer
 * OCR'd name (e.g. "Thiago"). To avoid silently pairing a player with the
 * wrong row in a shareable image, this class:
 *   1. clusters OCR words into table rows by vertical position,
 *   2. scores every (name, row) pair,
 *   3. greedily assigns the *globally* highest-confidence pairs first, so a
 *      strong two-token match (e.g. "Thiago Pilotto") locks in its row
 *      before a weaker single-token match (e.g. "Tiago") can steal it,
 *   4. reports anything left unresolved instead of guessing.
 */
public class StandingsOcr {
    private static final int[] CANDIDATE_SCALES = {1, 3, 2, 4};

    /**
     * A single resolved (or unresolved) standings row.
     *
     * @param name      the candidate player name this row was matched against
     * @param record    W-L or W-L-T record string, or {@code null} if it couldn't be read
     * @param top       vertical position in the source image (used to sort into table order)
     * @param confident whether the name-to-row match score was high enough to trust without review
     */
    public record StandingsRow(String name, String record, double top, boolean confident) {}

    /**
     * @param rows     one row per requested name, sorted by table position (unresolved names sort last)
     * @param warnings human-readable issues needing manual review (name not found, or found but no record read)
     */
    public record ExtractResult(List<StandingsRow> rows, List<String> warnings) {}

    private static ExtractResult extractAtScale(File imagePath, List<String> playerNames, int scale) throws IOException {
        List<OcrWord> words = OcrReader.ocrWords(imagePath, scale);
        List<OcrRow> rows = RowClustering.clusterRows(words, scale);
        List<String> warnings = new ArrayList<>();

        List<Pair> pairs = new ArrayList<>();
        for (String name : playerNames) {
            for (int ridx = 0; ridx < rows.size(); ridx++) {
                double score = NameMatcher.nameRowScore(name, rows.get(ridx));
                if (score >= NameMatcher.MIN_ROW_SCORE) pairs.add(new Pair(score, name, ridx));
            }
        }
        pairs.sort((a, b) -> Double.compare(b.score(), a.score()));

        Map<String, Integer> assignedRowForName = new LinkedHashMap<>();
        Map<String, Double> assignedScore = new HashMap<>();
        Set<Integer> rowTaken = new HashSet<>();
        for (Pair p : pairs) {
            if (assignedRowForName.containsKey(p.name()) || rowTaken.contains(p.rowIdx())) continue;
            assignedRowForName.put(p.name(), p.rowIdx());
            assignedScore.put(p.name(), p.score());
            rowTaken.add(p.rowIdx());
        }

        List<StandingsRow> results = new ArrayList<>();
        for (String name : playerNames) {
            if (!assignedRowForName.containsKey(name)) {
                warnings.add(Messages.get("parsing.warn.nameNotFound", name));
                results.add(new StandingsRow(name, null, Double.MAX_VALUE, false));
                continue;
            }
            int ridx = assignedRowForName.get(name);
            double score = assignedScore.get(name);
            OcrRow row = rows.get(ridx);
            String record = RowClustering.rowRecord(row);

            boolean confident = score >= 0.82;
            if (record == null) {
                warnings.add(Messages.get("parsing.warn.recordNotFound", name));
                confident = false;
            }
            if (!confident && record != null) {
                warnings.add(Messages.get("parsing.warn.lowConfidence", name, score));
            }
            results.add(new StandingsRow(name, record, row.getTop(), confident));
        }

        results.sort(Comparator.comparingDouble(StandingsRow::top));
        return new ExtractResult(results, warnings);
    }

    /**
     * Runs OCR at several image scales (a photo of a screen needs upscaling to read cleanly; a
     * screenshot that's already crisp gets blurred by the same upscaling) and keeps whichever scale
     * resolves every player with a clean, confident record — falling back to whichever scale got closest.
     *
     * @param imagePath   standings screenshot/photo
     * @param playerNames candidate display names to look for (e.g. PDF team-file stems)
     * @return rows (one per name, sorted by table position/rank order) and warnings for anything needing manual review
     * @throws IOException if the image can't be read
     */
    public static ExtractResult extractStandings(File imagePath, List<String> playerNames) throws IOException {
        ExtractResult best = null;
        for (int scale : CANDIDATE_SCALES) {
            ExtractResult result = extractAtScale(imagePath, playerNames, scale);
            if (result.warnings().isEmpty()) return result;
            if (best == null || result.warnings().size() < best.warnings().size()) {
                best = result;
            }
        }
        return best;
    }
}
