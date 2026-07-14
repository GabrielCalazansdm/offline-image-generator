package com.vgctopcut.gui;

import com.vgctopcut.resources.Messages;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Table model backing the GUI's editable standings table: rank (read-only), name, and record columns. */
public class RowsTableModel extends AbstractTableModel {
    private final List<RowData> rows = new ArrayList<>();
    private final String[] columns = {
            Messages.get("gui.column.rank"), Messages.get("gui.column.name"), Messages.get("gui.column.record")
    };

    List<RowData> getRows() {
        return rows;
    }

    /** @return the current number of standings rows */
    @Override
    public int getRowCount() {
        return rows.size();
    }

    /** @return always 3 (rank, name, record) */
    @Override
    public int getColumnCount() {
        return columns.length;
    }

    /** @return the localized column header for column {@code c} */
    @Override
    public String getColumnName(int c) {
        return columns[c];
    }

    /** @return {@code false} for the rank column (0), {@code true} for name/record */
    @Override
    public boolean isCellEditable(int r, int c) {
        return c != 0;
    }


    void setRows(List<RowData> newRows) {
        rows.clear();
        rows.addAll(newRows);
        fireTableDataChanged();
    }

    void addRow() {
        rows.add(new RowData("", ""));
        fireTableRowsInserted(rows.size() - 1, rows.size() - 1);
    }

    void removeSelected(JTable table) {
        int r = table.getSelectedRow();

        if (r < 0 || r >= rows.size())
            return;

        rows.remove(r);
        fireTableRowsDeleted(r, r);
    }

    void moveSelected(JTable table, int delta) {
        int r = table.getSelectedRow();
        int target = r + delta;
        if (r < 0 || target < 0 || target >= rows.size())
            return;

        Collections.swap(rows, r, target);
        fireTableRowsUpdated(Math.min(r, target), Math.max(r, target));
        table.setRowSelectionInterval(target, target);
    }

    /** @return the rank (1-indexed) for column 0, or the name/record string for columns 1/2 */
    @Override
    public Object getValueAt(int r, int c) {
        RowData row = rows.get(r);
        return switch (c) {
            case 0 -> r + 1;
            case 1 -> row.getName();
            case 2 -> row.getRecord();
            default -> "";
        };
    }

    /** Updates the name (column 1) or record (column 2) for row {@code r}; column 0 is not editable. */
    @Override
    public void setValueAt(Object value, int r, int c) {
        RowData row = rows.get(r);
        String v = value == null ? "" : value.toString();

        if (c == 1)
            row.setName(v);

        if (c == 2)
            row.setRecord(v);

        fireTableCellUpdated(r, c);
    }
}
