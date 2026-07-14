package com.vgctopcut.parsing.pdf;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class PdfTeamParserTest {

    @Test
    void parsesAllSetsForEveryPdfInFolder() throws IOException {
        File dir = new File("C:/Users/Usuário/Downloads/Nova pasta");
        File[] pdfs = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".pdf"));
        assertTrue(pdfs != null && pdfs.length > 0, "no PDFs found for the smoke test");

        for (File pdf : pdfs) {
            List<MonSet> sets = PdfTeamParser.parseSets(pdf);
            assertEquals(6, sets.size(), "expected 6 Pokemon in " + pdf.getName());
            for (MonSet s : sets) {
                assertTrue(s.get("species") != null && !s.get("species").isEmpty(),
                    "missing species in " + pdf.getName());
            }
            System.out.println("=== " + pdf.getName() + " ===");
            for (MonSet s : sets) {
                System.out.println("  " + MonSet.toShowdown(s, "50", "32 HP / 32 Spe").replace("\n", " | "));
            }
        }
    }
}
