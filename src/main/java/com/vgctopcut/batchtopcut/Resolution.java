package com.vgctopcut.batchtopcut;

import java.util.List;

/** The resolved standings rows for a CLI run, plus which division they came from. */
public class Resolution {
    private final List<StandingsEntry> rows;
    private final String divisionUsed;

    /**
     * @param rows          standings rows in rank order
     * @param divisionUsed  the division ("junior"/"senior"/"master") the rows belong to
     */
    public Resolution(List<StandingsEntry> rows, String divisionUsed) {
        this.rows = rows;
        this.divisionUsed = divisionUsed;
    }

    /** @return standings rows in rank order */
    public List<StandingsEntry> getRows() {
        return rows;
    }

    /** @return the division ("junior"/"senior"/"master") the rows belong to */
    public String getDivisionUsed() {
        return divisionUsed;
    }
}
