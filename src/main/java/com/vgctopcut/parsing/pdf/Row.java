package com.vgctopcut.parsing.pdf;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** A line of {@link Word}s on a team PDF page, grouped by vertical position. Natural order is by top-coordinate. */
public class Row implements Comparable<Row>, Comparator<Row> {
    private double top;
    private final List<Word> words = new ArrayList<>();

    /** Creates an empty row; use {@link #setTop} and {@link #getWords()} to populate it. */
    public Row() {
    }

    /** @param top distance from the top of the page */
    public void setTop(double top) {
        this.top = top;
    }

    /** @return distance from the top of the page */
    public double getTop() {
        return top;
    }

    /** @return the words placed on this row, in insertion order */
    public List<Word> getWords() {
        return words;
    }

    /** Orders by top-coordinate (top to bottom). */
    @Override
    public int compareTo(Row o) {
        if (this.top - o.top > 0)
            return 1;
        if (this.top - o.top < 0)
            return -1;
        return 0;
    }

    @Override
    public int compare(Row o1, Row o2) {
        return o1.compareTo(o2);
    }
}
