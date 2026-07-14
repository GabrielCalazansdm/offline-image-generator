package com.vgctopcut.gui;

/** One editable row in the GUI's standings table: a player name and record string, either of which may still be blank pending user edits. */
public class RowData {
    private String name;
    private String record;

    RowData(String name, String record) {
        this.name = name;
        this.record = record;
    }

    /** @return the record string (e.g. "3-2"), or blank if not yet filled in */
    public String getRecord() {
        return record;
    }

    /** @return the player name, or blank if not yet filled in */
    public String getName() {
        return name;
    }

    /** @param name new player name */
    public void setName(String name) {
        this.name = name;
    }

    /** @param record new record string */
    public void setRecord(String record) {
        this.record = record;
    }
}