package com.vgctopcut.parsing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class StandingsJsonTest {

    @Test
    void writeThenReadRoundTripsRows(@TempDir Path tempDir) throws Exception {
        List<StandingsJson.Row> rows = List.of(
            new StandingsJson.Row("Gabriel Calazans", "4-0"),
            new StandingsJson.Row("Yuri Falcao", "3-1")
        );
        Path path = tempDir.resolve("standings.json");

        StandingsJson.write(rows, path.toFile());
        List<StandingsJson.Row> read = StandingsJson.read(path.toFile());

        assertEquals(rows, read);
    }

    @Test
    void blankRecordRoundTripsAsNull(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("standings.json");
        StandingsJson.write(List.of(new StandingsJson.Row("Gabriel Calazans", "")), path.toFile());

        List<StandingsJson.Row> read = StandingsJson.read(path.toFile());

        assertEquals(1, read.size());
        assertNull(read.get(0).record());
    }

    @Test
    void writeSessionThenReadSessionRoundTripsEveryField(@TempDir Path tempDir) throws Exception {
        StandingsJson.Session session = new StandingsJson.Session(
            "C:/pdfs", "C:/standings.tdf", "Semanal Dragon shop", "VGC 2026 - Regulation M-B", "26/07/26",
            "WEEKLY", "master", "C:/out.png", "C:/logo.png", true, 2,
            List.of(new StandingsJson.Row("Gabriel Calazans", "4-0"))
        );
        Path path = tempDir.resolve("session.json");

        StandingsJson.writeSession(session, path.toFile());
        StandingsJson.Session read = StandingsJson.readSession(path.toFile());

        assertEquals(session, read);
    }

    @Test
    void readSessionOnAPlayersOnlyDraftFillsFieldsWithDefaults(@TempDir Path tempDir) throws Exception {
        Path path = tempDir.resolve("draft.json");
        StandingsJson.write(List.of(new StandingsJson.Row("Gabriel Calazans", "4-0")), path.toFile());

        StandingsJson.Session read = StandingsJson.readSession(path.toFile());

        assertEquals("", read.pdfsDir());
        assertEquals(1, read.scale());
        assertEquals(false, read.transparentBackground());
        assertEquals(1, read.players().size());
    }
}
