package com.vgctopcut.render;

/** A division's header-slot position on the rendered top-cut image: its data key, short label, and x-coordinate. */
public class DivisionSlot {
    private String key;
    /** Short header label drawn on the image, e.g. "JR"/"SR"/"MA". */
    public String label;
    /** X-coordinate (in image pixels) where this slot's label/count are right-aligned. */
    public int x;

    /**
     * @param key   division key used to look up the player count, e.g. "junior"/"senior"/"master"
     * @param label short header label drawn on the image
     * @param x     x-coordinate where the label/count are right-aligned
     */
    public DivisionSlot(String key, String label, int x) {
        this.key = key;
        this.label = label;
        this.x = x;
    }

    /** @return x-coordinate where this slot's label/count are right-aligned */
    public int getX() {
        return x;
    }

    /** @return division key used to look up the player count, e.g. "junior"/"senior"/"master" */
    public String getKey() {
        return key;
    }

    /** @return short header label drawn on the image, e.g. "JR"/"SR"/"MA" */
    public String getLabel() {
        return label;
    }
}
