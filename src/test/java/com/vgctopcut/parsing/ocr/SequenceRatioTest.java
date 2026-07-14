package com.vgctopcut.parsing.ocr;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class SequenceRatioTest {

    @Test
    void matchesPythonDifflibReferenceValues() {
        assertEquals(0.9091, SequenceRatio.ratio("tiago", "thiago"), 0.001);
        assertEquals(0.9091, SequenceRatio.ratio("hiago", "thiago"), 0.001);
        assertEquals(0.9412, SequenceRatio.ratio("erissimo", "verissimo"), 0.001);
        assertEquals(0.6667, SequenceRatio.ratio("pedroalves", "pedro"), 0.001);
        assertEquals(0.5, SequenceRatio.ratio("raulteotonio", "raul"), 0.001);
        assertEquals(0.0, SequenceRatio.ratio("", "abc"), 0.001);
        assertEquals(1.0, SequenceRatio.ratio("abc", "abc"), 0.001);
    }
}
