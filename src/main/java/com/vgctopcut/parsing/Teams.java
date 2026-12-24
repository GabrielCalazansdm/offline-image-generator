package com.vgctopcut.parsing;

import com.vgctopcut.exceptions.TeamMatchException;
import com.vgctopcut.parsing.pdf.MonSet;
import com.vgctopcut.parsing.pdf.PdfTeamParser;
import com.vgctopcut.resources.Messages;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * Loading PDF team files and matching a standings display name to one of
 * them — shared between the CLI (BatchTopcut) and the GUI (TopcutGui) so
 * both stay in sync.
 */
public final class Teams {
    private Teams() {
    }

    /**
     * @param pdfsDir folder of per-player team PDFs
     * @return teams keyed by file stem (e.g. "Gabriel Calazans.pdf" -> "Gabriel Calazans"), in filename order;
     *         empty if the folder has no PDFs
     * @throws IOException if a team PDF can't be parsed
     */
    public static Map<String, List<MonSet>> loadTeams(File pdfsDir) throws IOException {
        Map<String, List<MonSet>> teams = new LinkedHashMap<>();
        File[] pdfs = pdfsDir.listFiles((d, name) -> name.toLowerCase().endsWith(".pdf"));
        if (pdfs != null) {
            Arrays.sort(pdfs);
            for (File pdf : pdfs) {
                String name = pdf.getName().replaceFirst("\\.pdf$", "");
                List<MonSet> monSets = PdfTeamParser.parseSets(pdf);
                teams.put(name, monSets);
            }
        }
        return teams;
    }

    private static String sanitizeFilename(String name) {
        return name.replaceAll("[\\\\/:*?\"<>|]", "_");
    }

    /**
     * Renames each PDF in {@code pdfsDir} to its player's name (read off the sheet itself via
     * {@link PdfTeamParser#extractPlayerName}), so {@link #loadTeams} — which keys teams by
     * filename — can match them to standings names without the files having been hand-renamed first.
     *
     * @param pdfsDir folder of per-player team PDFs
     * @return one human-readable log line per PDF, describing what happened to it (renamed, already
     *         correctly named, no name found, or a naming conflict/failure), in filename order
     * @throws IOException if a PDF's text can't be read
     */
    public static List<String> renamePdfsByPlayerName(File pdfsDir) throws IOException {
        List<String> log = new ArrayList<>();
        File[] pdfs = pdfsDir.listFiles((d, name) -> name.toLowerCase().endsWith(".pdf"));
        if (pdfs == null) return log;
        Arrays.sort(pdfs);

        for (File pdf : pdfs) {
            String playerName = PdfTeamParser.extractPlayerName(pdf);
            if (playerName == null || playerName.isEmpty()) {
                log.add(Messages.get("parsing.log.renameNoName", pdf.getName()));
                continue;
            }

            File target = new File(pdfsDir, sanitizeFilename(playerName) + ".pdf");
            if (target.equals(pdf)) {
                log.add(Messages.get("parsing.log.renameAlreadyNamed", pdf.getName()));
            } else if (target.exists()) {
                log.add(Messages.get("parsing.log.renameTargetExists", pdf.getName(), target.getName()));
            } else if (pdf.renameTo(target)) {
                log.add(Messages.get("parsing.log.renamed", pdf.getName(), target.getName()));
            } else {
                log.add(Messages.get("parsing.log.renameFailed", pdf.getName()));
            }
        }
        return log;
    }


    private static boolean isSubsequence(List<String> shorter, List<String> longer) {
        int i = 0;
        for (String tok : longer) {
            if (i < shorter.size() && shorter.get(i).equals(tok)) i++;
        }
        return i == shorter.size();
    }

    private static boolean tokensMatch(List<String> a, List<String> b) {
        List<String> shorter = a.size() <= b.size() ? a : b;
        List<String> longer = a.size() <= b.size() ? b : a;
        return isSubsequence(shorter, longer);
    }

    /**
     * Matches a standings display name to exactly one loaded team, tolerant of accents/case and of
     * the standings name being a subsequence of the team's full name (or vice versa).
     *
     * @param name  standings display name to match (e.g. from OCR or a .tdf file)
     * @param teams loaded teams, as returned by {@link #loadTeams}
     * @return the matching team's key
     * @throws TeamMatchException if no team matches, or more than one team matches ambiguously
     */
    public static String matchTeam(String name, Map<String, List<MonSet>> teams) {
        if (teams.containsKey(name))
            return name;
        Token nameTokens = new Token();
        nameTokens.addAll(Arrays.asList(name.split(" ")));

        List<String> candidates = new ArrayList<>();
        for (String t : teams.keySet()) {
            Token tTokens = new Token();
            tTokens.addAll(Arrays.asList(t.split(" ")));
            if (tokensMatch(nameTokens, tTokens)) candidates.add(t);
        }
        if (candidates.size() == 1)
            return candidates.getFirst();
        if (candidates.size() > 1) {
            throw new TeamMatchException(Messages.get("parsing.error.multipleTeamMatches", name, candidates));
        }
        List<String> available = new ArrayList<>(teams.keySet());
        Collections.sort(available);
        throw new TeamMatchException(Messages.get("parsing.error.noTeamMatch", name, available));
    }
}
