package com.vgctopcut.render;

import com.vgctopcut.parsing.pdf.MonSet;

import java.util.List;

/** A ranked entry ready for rendering: a player's display name, W-L(-T) record, and parsed Pokemon team. */
public class Player {
    private String name;
    private String record;
    private List<MonSet> monSets;

    /**
     * @param name    player display name
     * @param record  W-L or W-L-T record string, e.g. "3-2"
     * @param monSets the player's parsed team, in team-sheet order
     */
    public Player(String name, String record, List<MonSet> monSets) {
        this.name = name;
        this.record = record;
        this.monSets = monSets;
    }

    /** @return player display name */
    public String getName() {
        return name;
    }

    /** @return W-L or W-L-T record string, e.g. "3-2" */
    public String getRecord() {
        return record;
    }

    /** @return the player's parsed team, in team-sheet order */
    public List<MonSet> getMonSets() {
        return monSets;
    }
}
