package com.vgctopcut.parsing.ocr;

import com.vgctopcut.parsing.TextNormalizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Fuzzy-scores a candidate player name against an OCR'd table row. */
final class NameMatcher {
    private NameMatcher() {}

    static final double MIN_ROW_SCORE = 0.5; // average per-token score below this is not a usable match

    private static double tokenScore(String token, String word) {
        String nt = TextNormalizer.norm(token);
        String nw = TextNormalizer.norm(word);

        if (nt.isEmpty() || nw.isEmpty())
            return 0.0;

        if (nt.length() >= 4 && (nw.contains(nt) || nt.contains(nw)))
            return 1.0;

        return SequenceRatio.ratio(nt, nw);
    }

    static double nameRowScore(String name, OcrRow row) {
        List<String> tokens = new ArrayList<>();
        for (String t : name.split(" "))
            if (t.length() >= 3)
                tokens.add(t);

        if (tokens.isEmpty())
            tokens.addAll(Arrays.asList(name.split(" ")));

        double sum = 0;
        for (String token : tokens) {
            double best = 0;
            for (OcrWord w : row.getWords())
                best = Math.max(best, tokenScore(token, w.text()));
            sum += best;
        }
        return tokens.isEmpty() ? 0.0 : sum / tokens.size();
    }
}
