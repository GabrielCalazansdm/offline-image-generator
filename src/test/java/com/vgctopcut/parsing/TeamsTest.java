package com.vgctopcut.parsing;

import com.vgctopcut.exceptions.TeamMatchException;
import com.vgctopcut.parsing.pdf.MonSet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TeamsTest {

    private static File fixturePdf() throws Exception {
        return new File(TeamsTest.class.getResource("/pdf/language-grid-team.pdf").toURI());
    }

    private static Map<String, List<MonSet>> teamsNamed(String... names) {
        Map<String, List<MonSet>> teams = new LinkedHashMap<>();
        for (String name : names) teams.put(name, List.of());
        return teams;
    }

    @Test
    void exactNameMatchReturnsAsIs() {
        Map<String, List<MonSet>> teams = teamsNamed("Gabriel Calazans", "Yuri Falcao");
        assertEquals("Gabriel Calazans", Teams.matchTeam("Gabriel Calazans", teams));
    }

    @Test
    void subsequenceOfTokensMatchesLongerTeamName() {
        Map<String, List<MonSet>> teams = teamsNamed("Gabriel Calazans", "Yuri Falcao");
        assertEquals("Gabriel Calazans", Teams.matchTeam("Gabriel", teams));
    }

    @Test
    void noMatchThrowsTeamMatchException() {
        Map<String, List<MonSet>> teams = teamsNamed("Gabriel Calazans", "Yuri Falcao");
        assertThrows(TeamMatchException.class, () -> Teams.matchTeam("Someone Else", teams));
    }

    @Test
    void ambiguousMatchAcrossMultipleTeamsThrowsTeamMatchException() {
        Map<String, List<MonSet>> teams = teamsNamed("Gabriel Calazans", "Gabriel Souza");
        assertThrows(TeamMatchException.class, () -> Teams.matchTeam("Gabriel", teams));
    }

    @Test
    void matchIsCaseAndAccentInsensitive() {
        Map<String, List<MonSet>> teams = teamsNamed("Yuri Falcão", "Italo Tabosa");
        assertEquals("Yuri Falcão", Teams.matchTeam("yuri falcao", teams));
    }

    @Test
    void renamePdfsByPlayerNameRenamesToMatchTheSheetsHeader(@TempDir Path tempDir) throws Exception {
        Path misnamed = tempDir.resolve("wrong-name.pdf");
        Files.copy(fixturePdf().toPath(), misnamed);

        List<String> log = Teams.renamePdfsByPlayerName(tempDir.toFile());

        assertTrue(tempDir.resolve("Gabriel Calazans.pdf").toFile().isFile());
        assertTrue(log.stream().anyMatch(l -> l.contains("wrong-name.pdf") && l.contains("Gabriel Calazans.pdf")));
    }

    @Test
    void renamePdfsByPlayerNameLeavesAnAlreadyCorrectlyNamedFileAlone(@TempDir Path tempDir) throws Exception {
        Path correctlyNamed = tempDir.resolve("Gabriel Calazans.pdf");
        Files.copy(fixturePdf().toPath(), correctlyNamed);

        Teams.renamePdfsByPlayerName(tempDir.toFile());

        assertTrue(correctlyNamed.toFile().isFile());
    }
}
