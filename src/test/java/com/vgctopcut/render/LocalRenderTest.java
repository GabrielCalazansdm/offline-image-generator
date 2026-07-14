package com.vgctopcut.render;

import com.vgctopcut.parsing.pdf.PdfTeamParser;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.*;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class LocalRenderTest {

    @Test
    void rendersAllPlayersFromFolder() throws Exception {
        File dir = new File("C:/Users/Usuário/Downloads/Nova pasta");
        File[] pdfs = dir.listFiles((d, name) -> name.toLowerCase().endsWith(".pdf"));
        Arrays.sort(pdfs);

        List<Player> players = new ArrayList<>();
        for (File pdf : pdfs) {
            String name = pdf.getName().replaceFirst("\\.pdf$", "");
            var monSets = PdfTeamParser.parseSets(pdf);
            players.add(new Player(name, "1-0", monSets));
        }

        Map<String, Integer> divisions = new HashMap<>();
        divisions.put("junior", 0);
        divisions.put("senior", 0);
        divisions.put("master", players.size());

        File out = new File("C:/Users/Usuário/AppData/Local/Temp/claude/D--Claude/4491af40-0192-4498-987b-894e0c29ac53/scratchpad/java-render-test.png");
        LocalRender.renderTopcut(
            "Items Check (Java)", "WEEKLY", "10/07/2026", "Test",
            divisions, players, out
        );
        assertTrue(out.isFile());
        System.out.println("wrote " + out + " (" + out.length() + " bytes)");
    }
}
