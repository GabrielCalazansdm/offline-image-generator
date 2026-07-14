package com.vgctopcut.parsing.ocr;

import com.vgctopcut.parsing.TextNormalizer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Groups OCR'd words into table rows by vertical position (dropping header/footer noise), and reads each row's W-L(-T) record. */
final class RowClustering {
    private RowClustering() {}

    private static final double ROW_CLUSTER_GAP_AT_3X = 20; // max top-coordinate gap within one row, tuned at 3x scale

    private static final String[] HEADER_KEYWORDS = {
        "classificacao", "classificacão", "torneio", "divisao", "divisão",
        "registro", "pontos", "rodada", "abandonada", "oponente", "vitoria",
        "vitória", "porcentagem", "secao", "seção", "partida",
    };

    private static final Pattern RECORD_RE =
        Pattern.compile("(\\d+)\\s*/\\s*([\\dOo]+)\\s*/\\s*([\\dOo]+)\\s*\\(\\s*[\\dOo]+\\s*\\)");

    static List<OcrRow> clusterRows(List<OcrWord> words, int scale) {
        double rowGap = ROW_CLUSTER_GAP_AT_3X * scale / 3.0;
        List<OcrWord> ordered = new ArrayList<>(words);
        ordered.sort(Comparator.comparingDouble(OcrWord::top));

        List<List<OcrWord>> clusters = new ArrayList<>();
        List<Double> maxTops = new ArrayList<>();
        for (OcrWord w : ordered) {
            if (!clusters.isEmpty() && w.top() - maxTops.getLast() <= rowGap) {
                clusters.getLast().add(w);
                maxTops.set(maxTops.size() - 1, Math.max(maxTops.getLast(), w.top()));
            } else {
                List<OcrWord> cluster = new ArrayList<>();
                cluster.add(w);
                clusters.add(cluster);
                maxTops.add(w.top());
            }
        }

        List<OcrRow> result = new ArrayList<>();
        for (int i = 0; i < clusters.size(); i++) {
            List<OcrWord> clusterWords = clusters.get(i);
            String text = TextNormalizer.norm(String.join(" ", clusterWords.stream().map(OcrWord::text).toList()));
            boolean isHeader = Arrays.stream(HEADER_KEYWORDS).anyMatch(kw -> text.contains(TextNormalizer.norm(kw)));

            if (isHeader)
                continue;

            double top = clusterWords.stream().mapToDouble(OcrWord::top).min().orElse(0);
            OcrRow row = new OcrRow(top, maxTops.get(i));
            row.getWords().addAll(clusterWords);
            result.add(row);
        }
        return result;
    }

    static String rowRecord(OcrRow row) {
        List<OcrWord> sorted = new ArrayList<>(row.getWords());
        sorted.sort(Comparator.comparingDouble(OcrWord::left));

        String line = String.join(" ", sorted.stream().map(OcrWord::text).toList());
        Matcher m = RECORD_RE.matcher(line);

        if (!m.find())
            return null;

        int wins = Integer.parseInt(m.group(1));
        int losses = Integer.parseInt(m.group(2).replace("O", "0").replace("o", "0"));
        int ties = Integer.parseInt(m.group(3).replace("O", "0").replace("o", "0"));

        return ties > 0 ? wins + "-" + losses + "-" + ties : wins + "-" + losses;
    }
}
