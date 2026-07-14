package com.vgctopcut.parsing.ocr;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

public class StandingsOcrTest {

    @Test
    void extractsFromCleanScreenshot() throws Exception {
        File img = new File("C:/Users/Usuário/Downloads/Nova pasta/WhatsApp Image 2026-07-10 at 21.48.03.jpeg");
        List<String> names = List.of(
            "Edinaldo Verissimo", "Gabriel Calazans", "Guilherme Lucio", "Hiago Santos",
            "Italo Tabosa", "Jose Jonas", "Raul", "Tiago"
        );
        StandingsOcr.ExtractResult result = StandingsOcr.extractStandings(img, names);
        System.out.println("--- rows ---");
        for (var r : result.rows()) {
            System.out.println(r.name() + " -> " + r.record() + " (top=" + r.top() + ", confident=" + r.confident() + ")");
        }
        System.out.println("--- warnings (" + result.warnings().size() + ") ---");
        for (String w : result.warnings()) System.out.println(w);
    }
}
