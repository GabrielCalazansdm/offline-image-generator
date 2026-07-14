package com.vgctopcut.parsing.tdf;

import org.junit.jupiter.api.Test;

import java.io.File;

import static org.junit.jupiter.api.Assertions.*;

public class TdfParserTest {

    @Test
    void seedsMasterDivisionCorrectingForPlayoffUpsets() throws Exception {
        File tdf = new File("C:/Users/Usuário/Downloads/Nova pasta/Sharp League VGC 2026.5_26-06-015483 FINAL.tdf");
        TdfParser.ParseResult result = TdfParser.parseTdf(tdf, null);

        assertEquals("master", result.divisionUsed());
        assertEquals(8, result.rows().size(), "should be limited to the file's cut size (8)");

        String[] expectedNames = {
            "Tiago Barros", "Gustavo Melo", "Gabriel Calazans", "André Soares",
            "Yuri Falcão", "Thiago Barbosa", "Alvaro Akillys", "Renato Fernandes"
        };
        String[] expectedRecords = {"5-0", "4-1", "3-2", "3-2", "3-2", "3-2", "3-2", "3-2"};

        for (int i = 0; i < expectedNames.length; i++) {
            assertEquals(expectedNames[i], result.rows().get(i).name(), "name at rank " + (i + 1));
            assertEquals(expectedRecords[i], result.rows().get(i).record(), "record at rank " + (i + 1));
        }
    }
}
