package com.vgctopcut.parsing.tdf;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Computes Swiss-stage seeding for a TDF category using the standard
 * match-points / opponents'-win-% / opponents'-opponents'-win-% tiebreakers.
 *
 * TDF match outcome codes (single-player &lt;match&gt; entries pair a player
 * against no one — a bye or a no-show):
 *   1 = player1 won      2 = player2 won      3 = draw
 *   4 = unpaired loss (no-show / insufficient players)
 *   5 = unpaired win (bye)
 */
final class SwissSeeding {
    private SwissSeeding() {}

    private static final String SWISS_ROUND_TYPE = "3";
    private static final double MIN_WIN_PCT = 0.25; // standard tiebreaker floor for a player's own win percentage

    private static class MatchLog {
        int wins, losses, ties;
        List<String> opponents = new ArrayList<>();
    }

    /**
     * {userid: MatchLog} tallied from this category's Swiss (type=3) rounds.
     * Byes/no-shows count toward the player's own record but are not added
     * to "opponents" (there's no real opponent to factor into resistance).
     */
    private static Map<String, MatchLog> swissMatchLog(Element root, String category) {
        Map<String, MatchLog> log = new LinkedHashMap<>();
        Element podsEl = XmlHelpers.firstChild(root, "pods");
        if (podsEl == null) return log;

        for (Element pod : XmlHelpers.children(podsEl, "pod")) {
            if (!pod.getAttribute("category").equals(category)) continue;

            NodeList roundNodes = pod.getElementsByTagName("round");
            for (int i = 0; i < roundNodes.getLength(); i++) {
                Element roundEl = (Element) roundNodes.item(i);
                if (!roundEl.getAttribute("type").equals(SWISS_ROUND_TYPE)) continue;

                NodeList matchNodes = roundEl.getElementsByTagName("match");
                for (int j = 0; j < matchNodes.getLength(); j++) {
                    Element match = (Element) matchNodes.item(j);
                    String outcome = match.getAttribute("outcome");
                    Element p1 = XmlHelpers.firstChild(match, "player1");
                    Element p2 = XmlHelpers.firstChild(match, "player2");
                    Element single = XmlHelpers.firstChild(match, "player");

                    if (p1 != null && p2 != null) {
                        String u1 = p1.getAttribute("userid"), u2 = p2.getAttribute("userid");
                        MatchLog l1 = log.computeIfAbsent(u1, k -> new MatchLog());
                        MatchLog l2 = log.computeIfAbsent(u2, k -> new MatchLog());
                        switch (outcome) {
                            case "1" -> { l1.wins++; l2.losses++; }
                            case "2" -> { l2.wins++; l1.losses++; }
                            case "3" -> { l1.ties++; l2.ties++; }
                            default -> { continue; }
                        }
                        l1.opponents.add(u2);
                        l2.opponents.add(u1);
                    } else if (single != null) {
                        String uid = single.getAttribute("userid");
                        MatchLog l = log.computeIfAbsent(uid, k -> new MatchLog());
                        if (outcome.equals("5")) l.wins++;
                        else if (outcome.equals("4")) l.losses++;
                    }
                }
            }
        }
        return log;
    }

    private static double winPct(MatchLog rec) {
        int rounds = rec.wins + rec.losses + rec.ties;
        if (rounds == 0) return MIN_WIN_PCT;
        double pct = (rec.wins * 3.0 + rec.ties) / (rounds * 3.0);
        return Math.max(pct, MIN_WIN_PCT);
    }

    private static double oowp(Map<String, MatchLog> log, Map<String, Double> owpCache, String uid) {
        List<String> opponents = log.get(uid).opponents;
        if (opponents.isEmpty()) return 0.0;
        return opponents.stream().mapToDouble(owpCache::get).average().orElse(0.0);
    }

    /** Returns (userid, "W-L"/"W-L-T") pairs sorted by Swiss seeding, best first. */
    static List<Map.Entry<String, String>> seedDivision(Element root, String category) {
        Map<String, MatchLog> log = swissMatchLog(root, category);
        Map<String, Double> winPct = new HashMap<>();
        for (var e : log.entrySet()) winPct.put(e.getKey(), winPct(e.getValue()));

        Map<String, Double> owpCache = new HashMap<>();
        for (String uid : log.keySet()) {
            List<String> opponents = log.get(uid).opponents;
            double owp = opponents.isEmpty() ? 0.0
                : opponents.stream().mapToDouble(winPct::get).average().orElse(0.0);
            owpCache.put(uid, owp);
        }

        List<String> ordered = new ArrayList<>(log.keySet());
        ordered.sort((a, b) -> {
            MatchLog ra = log.get(a), rb = log.get(b);
            int pointsA = ra.wins * 3 + ra.ties, pointsB = rb.wins * 3 + rb.ties;
            if (pointsA != pointsB) return Integer.compare(pointsB, pointsA);
            double owpA = owpCache.get(a), owpB = owpCache.get(b);
            if (owpA != owpB) return Double.compare(owpB, owpA);
            double oowpA = oowp(log, owpCache, a), oowpB = oowp(log, owpCache, b);
            return Double.compare(oowpB, oowpA);
        });

        List<Map.Entry<String, String>> rows = new ArrayList<>();
        for (String uid : ordered) {
            MatchLog rec = log.get(uid);
            String record = rec.ties > 0
                ? rec.wins + "-" + rec.losses + "-" + rec.ties
                : rec.wins + "-" + rec.losses;
            rows.add(Map.entry(uid, record));
        }
        return rows;
    }
}
