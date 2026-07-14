package com.vgctopcut.parsing.tdf;

import com.vgctopcut.resources.Messages;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.util.*;

/**
 * Parses a TOM/RK9 tournament ".tdf" file (the XML export tournament
 * software produces) directly into rank-ordered top-cut standings — no OCR
 * needed. Player names and per-round match results are structured data, not
 * a photo of a table.
 *
 * Important: this computes the Swiss-stage seeding into the cut ourselves,
 * rather than trusting the file's own &lt;standings&gt;&lt;place&gt; — that
 * element reflects the FINAL placement *after* any single-elimination
 * playoff bracket (rounds with type != "3"), so a player who went undefeated
 * in Swiss but lost early in playoffs would show up ranked below players
 * they out-performed in Swiss. A "top cut" graphic conventionally shows the
 * cut *seeding* (who qualified and in what order, by Swiss record/
 * resistance), which is what SwissSeeding reconstructs using the standard
 * match-points / opponents'-win-% tiebreakers.
 */
public class TdfParser {

    // Standard TOM/RK9 age-division category codes.
    private static final Map<String, String> CATEGORY_TO_DIVISION = Map.of(
        "0", "junior", "1", "senior", "2", "master"
    );

    /**
     * A single seeded standings row.
     *
     * @param name   player display name (title-cased from the TDF file)
     * @param record W-L or W-L-T Swiss record string, e.g. "3-2"
     */
    public record StandingsRow(String name, String record) {}

    /**
     * The result of parsing one division's cut.
     *
     * @param rows         standings rows in Swiss-seeded cut order (rank 1 first)
     * @param divisionUsed the division ("junior"/"senior"/"master") that was parsed
     */
    public record ParseResult(List<StandingsRow> rows, String divisionUsed) {}

    private static String titleCase(String s) {
        if (s == null || s.isEmpty()) return "";
        String lower = s.toLowerCase();
        StringBuilder sb = new StringBuilder();
        boolean startOfWord = true;
        for (char c : lower.toCharArray()) {
            if (Character.isWhitespace(c) || c == '-' || c == '\'') {
                startOfWord = true;
                sb.append(c);
            } else if (startOfWord) {
                sb.append(Character.toUpperCase(c));
                startOfWord = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static Map<String, String> playerNames(Element root) {
        Map<String, String> names = new HashMap<>();
        Element playersEl = XmlHelpers.firstChild(root, "players");
        for (Element p : XmlHelpers.children(playersEl, "player")) {
            String uid = p.getAttribute("userid");
            String first = titleCase(Optional.ofNullable(XmlHelpers.text(p, "firstname")).orElse("").strip());
            String last = titleCase(Optional.ofNullable(XmlHelpers.text(p, "lastname")).orElse("").strip());
            names.put(uid, (first + " " + last).strip());
        }
        return names;
    }

    /** {division: category_code} for every pod that actually has players. */
    private static Map<String, String> divisionsWithPlayers(Element root) {
        Map<String, String> result = new LinkedHashMap<>();
        Element podsEl = XmlHelpers.firstChild(root, "pods");
        if (podsEl == null) return result;
        for (Element pod : XmlHelpers.children(podsEl, "pod")) {
            String cat = pod.getAttribute("category");
            // any <players><player> nested anywhere under this pod (e.g. under <subgroups>)
            NodeList playerLists = pod.getElementsByTagName("players");
            boolean hasPlayers = false;
            for (int i = 0; i < playerLists.getLength() && !hasPlayers; i++) {
                Element playersEl = (Element) playerLists.item(i);
                if (!XmlHelpers.children(playersEl, "player").isEmpty()) hasPlayers = true;
            }
            if (hasPlayers) {
                result.put(CATEGORY_TO_DIVISION.getOrDefault(cat, cat), cat);
            }
        }
        return result;
    }

    private static Integer cutSize(Element root, String category) {
        Element finalsEl = XmlHelpers.firstChild(root, "finalsoptions");
        if (finalsEl == null) return null;
        for (Element cc : XmlHelpers.children(finalsEl, "categorycut")) {
            if (cc.getAttribute("key").equals(category)) {
                String cut = XmlHelpers.text(cc, "cut");
                return cut == null ? null : Integer.parseInt(cut.strip());
            }
        }
        return null;
    }

    /**
     * Returns rows in Swiss-seeded cut order (rank 1 first), limited to the
     * division's cut size if the file defines one (i.e. the players who
     * actually made the cut).
     *
     * @param path     the {@code .tdf} tournament file
     * @param division "junior"/"senior"/"master", or {@code null} to auto-detect (only valid if
     *                 exactly one division has players in this file)
     * @return the seeded rows and the division actually used
     * @throws Exception             if the file can't be parsed as XML
     * @throws IllegalArgumentException if the file has no players, has players in multiple divisions
     *                                   with no {@code division} given, or has no players for the given division
     */
    public static ParseResult parseTdf(File path, String division) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        DocumentBuilder db = dbf.newDocumentBuilder();
        Document doc = db.parse(path);
        Element root = doc.getDocumentElement();

        Map<String, String> names = playerNames(root);
        Map<String, String> divisions = divisionsWithPlayers(root);
        if (divisions.isEmpty()) {
            throw new IllegalArgumentException(Messages.get("parsing.error.noPlayersInFile", path));
        }

        if (division == null) {
            if (divisions.size() > 1) {
                throw new IllegalArgumentException(
                    Messages.get("parsing.error.multipleDivisions", path, sortedKeys(divisions))
                );
            }
            division = divisions.keySet().iterator().next();
        } else if (!divisions.containsKey(division)) {
            throw new IllegalArgumentException(
                Messages.get("parsing.error.noPlayersForDivision", path, division, sortedKeys(divisions))
            );
        }

        String category = divisions.get(division);
        List<Map.Entry<String, String>> seeded = SwissSeeding.seedDivision(root, category);
        Integer cut = cutSize(root, category);
        if (cut != null && cut < seeded.size()) {
            seeded = seeded.subList(0, cut);
        }

        List<StandingsRow> rows = new ArrayList<>();
        for (var e : seeded) {
            String name = names.getOrDefault(e.getKey(), e.getKey());
            rows.add(new StandingsRow(name, e.getValue()));
        }
        return new ParseResult(rows, division);
    }

    private static String sortedKeys(Map<String, String> m) {
        List<String> keys = new ArrayList<>(m.keySet());
        Collections.sort(keys);
        return keys.toString();
    }
}
