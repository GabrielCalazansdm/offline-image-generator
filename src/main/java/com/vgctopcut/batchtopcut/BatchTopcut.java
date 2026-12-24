package com.vgctopcut.batchtopcut;

import com.vgctopcut.exceptions.TeamMatchException;
import com.vgctopcut.parsing.Teams;
import com.vgctopcut.parsing.pdf.MonSet;
import com.vgctopcut.render.LocalRender;
import com.vgctopcut.render.Player;
import com.vgctopcut.resources.Messages;
import com.vgctopcut.resources.Resources;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.Option;
import picocli.CommandLine.Spec;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;

/**
 * Picocli command that generates a VGC top-cut standings image from team PDFs and standings data
 * (a {@code .tdf} file, a pre-filled {@code --standings-json} draft, or OCR of a screenshot/photo).
 * Also supports a standalone {@code --prefetch-all-sprites} mode that downloads every sprite up front.
 */
@Command(name = "batchtopcut", mixinStandardHelpOptions = true,
        description = "Generates a VGC top-cut standings image from team PDFs and standings data.")
public class BatchTopcut implements Callable<Integer> {

    @Spec
    private CommandSpec spec;

    @Option(names = "--prefetch-all-sprites",
            description = "Downloads every Pokemon/item sprite up front (~3900 images), then exits.")
    private boolean prefetchAllSprites;

    @Option(names = "--pdfs-dir", description = "Folder of per-player PDFs.")
    private File pdfsDir;

    @Option(names = "--standings", description = "Standings image or .tdf path.")
    private File standings;

    @Option(names = "--standings-json", description = "Pre-filled standings draft JSON from a previous OCR run.")
    private String standingsJsonArg;

    @Option(names = "--tour-name", description = "Tournament name, e.g. \"Semanal Dragon shop\".")
    private String tourName;

    @Option(names = "--format", description = "Format, e.g. \"VGC 2026 - Regulation M-B\".")
    private String tourFormat;

    @Option(names = "--date", description = "Date, e.g. \"03/07/2026\".")
    private String date;

    @Option(names = "--tour-type", defaultValue = "WEEKLY", description = "Tournament type (default: WEEKLY).")
    private String tourType;

    @Option(names = "--division", description = "junior, senior, or master.")
    private String divisionArg;

    @Option(names = "--logo", description = "Logo image drawn before (to the left of) the tournament name.")
    private File logoFile;

    @Option(names = "--transparent-background", description = "Leave the background transparent instead of filling it with the bundled blue background.")
    private boolean transparentBackground;

    @Option(names = "--scale", defaultValue = "1", description = "Output scale factor (default: 1). 2 or 3 renders at double/triple resolution.")
    private int scale;

    @Option(names = {"--output", "-o"}, description = "Output PNG path (default: <tour-name>-top-cut.png).")
    private File outputPath;

    /**
     * Runs the command: resolves standings (from the given source), matches each row to a PDF team,
     * renders the top-cut image, and prints where it was written.
     *
     * @return process exit code: {@code 0} on success, {@code 1} on a validation or matching failure
     * @throws Exception propagated from parsing/rendering (e.g. malformed .tdf, unreadable image)
     */
    @Override
    public Integer call() throws Exception {
        if (prefetchAllSprites) {
            Resources.prefetchAllSprites();
            return 0;
        }

        require(pdfsDir, "--pdfs-dir");
        require(standings, "--standings");
        require(tourName, "--tour-name");
        require(tourFormat, "--format");
        require(date, "--date");

        if (divisionArg != null && !Set.of("junior", "senior", "master").contains(divisionArg)) {
            System.err.println(Messages.get("cli.error.invalidDivision"));
            return 1;
        }

        Map<String, List<MonSet>> teams = BatchStandings.loadTeamsOrExit(pdfsDir);
        Resolution resolution = BatchStandings.resolve(standings, standingsJsonArg, divisionArg, teams);
        List<StandingsEntry> rows = resolution.getRows();
        String divisionUsed = resolution.getDivisionUsed();

        List<Player> rankedPlayers = new ArrayList<>();
        try {
            for (StandingsEntry row : rows) {
                String teamName = Teams.matchTeam(row.getName(), teams);
                rankedPlayers.add(new Player(row.getName(), row.getRecord(), teams.get(teamName)));
            }
        } catch (TeamMatchException e) {
            System.err.println(e.getMessage());
            return 1;
        }

        Map<String, Integer> divisions = new HashMap<>();
        divisions.put("junior", 0);
        divisions.put("senior", 0);
        divisions.put("master", 0);
        divisions.put(divisionUsed, rankedPlayers.size());

        File output = outputPath != null ? outputPath : new File(tourName + "-top-cut.png");

        LocalRender.renderTopcut(tourName, tourType, date, tourFormat, divisions, rankedPlayers, logoFile, transparentBackground, scale, output);
        System.out.println(Messages.get("cli.log.wroteOutput", output));
        return 0;
    }

    private void require(String value, String optionName) {
        if (value == null || value.isEmpty()) {
            throw new CommandLine.ParameterException(spec.commandLine(), "Missing required option: '" + optionName + "'");
        }
    }

    private void require(File value, String optionName) {
        if (value == null) {
            throw new CommandLine.ParameterException(spec.commandLine(), "Missing required option: '" + optionName + "'");
        }
    }
}
