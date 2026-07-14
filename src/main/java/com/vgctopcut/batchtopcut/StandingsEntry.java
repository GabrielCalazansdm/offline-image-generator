package com.vgctopcut.batchtopcut;

/** A single standings row: a player's display name and their W-L(-T) record string. */
public class StandingsEntry {

    private final String name;
    private final String record;

    /**
     * @param name   player display name
     * @param record W-L or W-L-T record string, e.g. "3-2" (may be {@code null} if not yet known)
     */
    public StandingsEntry(String name, String record)
    {
        this.name = name;
        this.record = record;
    }

    /** @return player display name */
    public String getName() {
        return name;
    }

    /** @return W-L or W-L-T record string, or {@code null} if not yet known */
    public String getRecord() {
        return record;
    }
}
