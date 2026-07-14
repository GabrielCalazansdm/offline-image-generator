package com.vgctopcut.parsing.pdf;

import java.util.Comparator;

/** A single piece of text extracted from a team PDF, with its position on the page. Natural order is by x-coordinate. */
public class Word implements Comparable<Word>, Comparator<Word> {
    private final double top;
    private final double x0;
    private final String text;

    /**
     * @param top  distance from the top of the page
     * @param x0   distance from the left of the page
     * @param text the extracted text
     */
    public Word(double top, double x0, String text) {
        this.top = top;
        this.x0 = x0;
        this.text = text;
    }

    /** @return distance from the top of the page */
    public double getTop() {
        return top;
    }

    /** @return distance from the left of the page */
    public double getX0() {
        return x0;
    }

    /** @return the extracted text */
    public String getText() {
        return text;
    }

    /** Orders by x-coordinate (left to right). */
    @Override
    public int compareTo(Word o) {
        if(this.x0 - o.x0 > 0)
            return 1;
        if(this.x0 - o.x0 < 0)
            return -1;
        return 0;
    }

    @Override
    public int compare(Word o1, Word o2) {
        return o1.compareTo(o2);
    }
}
