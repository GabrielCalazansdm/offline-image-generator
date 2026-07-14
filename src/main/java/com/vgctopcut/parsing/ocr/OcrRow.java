package com.vgctopcut.parsing.ocr;

import java.util.ArrayList;
import java.util.List;

/** One clustered table row of OCR'd words, grouped by vertical position. */
public class OcrRow {
    private final List<OcrWord> words;
    private final double top;
    private final double maxTop;

    /**
     * @param top    vertical position of the topmost word in the row
     * @param maxTop vertical position of the bottommost word in the row (used to test whether the next word still belongs to it)
     */
    public OcrRow(double top, double maxTop){
        this.top = top;
        this.maxTop = maxTop;
        this.words = new ArrayList<>();
    }

    /** @return the words placed in this row; mutable, populated after construction */
    public List<OcrWord> getWords() {
        return words;
    }

    /** @return vertical position of the topmost word in the row */
    public double getTop() {
        return top;
    }

    /** @return vertical position of the bottommost word in the row */
    public double getMaxTop() {
        return maxTop;
    }
}
