package com.vgctopcut.parsing.pdf;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URISyntaxException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class PdfTeamParserTest {

    private static File resource(String name) throws URISyntaxException {
        return new File(PdfTeamParserTest.class.getResource("/pdf/" + name).toURI());
    }

    @Test
    void parsesLanguageGridLayoutPickingTheEnglishColumn() throws Exception {
        List<MonSet> sets = PdfTeamParser.parseSets(resource("language-grid-team.pdf"));

        assertEquals(6, sets.size());

        MonSet first = sets.get(0);
        assertEquals("Blaziken", first.get("species"));
        assertEquals("Adamant", first.get("nature"));
        assertEquals("Speed Boost", first.get("ability"));
        assertEquals("Blazikenite", first.get("item"));
        assertEquals("Close Combat", first.get("move1"));
        assertEquals("Flare Blitz", first.get("move2"));
        assertEquals("Rock Slide", first.get("move3"));
        assertEquals("Detect", first.get("move4"));

        MonSet second = sets.get(1);
        assertEquals("Lycanroc (Dusk Form)", second.get("species"));
        assertEquals("Focus Sash", second.get("item"));
    }

    @Test
    void extractPlayerNameReadsTheHeaderLine() throws Exception {
        assertEquals("Gabriel Calazans", PdfTeamParser.extractPlayerName(resource("language-grid-team.pdf")));
    }
}
