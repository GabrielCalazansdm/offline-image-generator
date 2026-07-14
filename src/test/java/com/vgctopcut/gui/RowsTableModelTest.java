package com.vgctopcut.gui;

import org.junit.jupiter.api.Test;

import javax.swing.JTable;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RowsTableModelTest {

    @Test
    void startsEmpty() {
        RowsTableModel model = new RowsTableModel();
        assertEquals(0, model.getRowCount());
        assertEquals(3, model.getColumnCount());
    }

    @Test
    void addRowAppendsABlankRow() {
        RowsTableModel model = new RowsTableModel();
        model.addRow();
        assertEquals(1, model.getRowCount());
        assertEquals("", model.getValueAt(0, 1));
        assertEquals("", model.getValueAt(0, 2));
    }

    @Test
    void rankColumnIsOneIndexedAndNotEditable() {
        RowsTableModel model = new RowsTableModel();
        model.addRow();
        model.addRow();
        assertEquals(1, model.getValueAt(0, 0));
        assertEquals(2, model.getValueAt(1, 0));
        assertEquals(false, model.isCellEditable(0, 0));
        assertEquals(true, model.isCellEditable(0, 1));
        assertEquals(true, model.isCellEditable(0, 2));
    }

    @Test
    void setValueAtUpdatesNameAndRecord() {
        RowsTableModel model = new RowsTableModel();
        model.addRow();
        model.setValueAt("Gabriel Calazans", 0, 1);
        model.setValueAt("3-2", 0, 2);
        assertEquals("Gabriel Calazans", model.getValueAt(0, 1));
        assertEquals("3-2", model.getValueAt(0, 2));
    }

    @Test
    void setRowsReplacesExistingContent() {
        RowsTableModel model = new RowsTableModel();
        model.addRow();
        model.setRows(List.of(new RowData("Yuri Falcao", "5-0"), new RowData("Italo Tabosa", "4-1")));
        assertEquals(2, model.getRowCount());
        assertEquals("Yuri Falcao", model.getValueAt(0, 1));
        assertEquals("Italo Tabosa", model.getValueAt(1, 1));
    }

    @Test
    void removeSelectedDeletesTheSelectedRow() {
        RowsTableModel model = new RowsTableModel();
        model.setRows(List.of(new RowData("A", "1-0"), new RowData("B", "2-0")));
        JTable table = new JTable(model);
        table.setRowSelectionInterval(0, 0);

        model.removeSelected(table);

        assertEquals(1, model.getRowCount());
        assertEquals("B", model.getValueAt(0, 1));
    }

    @Test
    void moveSelectedSwapsRowsAndFollowsSelection() {
        RowsTableModel model = new RowsTableModel();
        model.setRows(List.of(new RowData("A", "1-0"), new RowData("B", "2-0")));
        JTable table = new JTable(model);
        table.setRowSelectionInterval(0, 0);

        model.moveSelected(table, 1);

        assertEquals("B", model.getValueAt(0, 1));
        assertEquals("A", model.getValueAt(1, 1));
        assertEquals(1, table.getSelectedRow());
    }

    @Test
    void moveSelectedPastTheEndIsANoOp() {
        RowsTableModel model = new RowsTableModel();
        model.setRows(List.of(new RowData("A", "1-0")));
        JTable table = new JTable(model);
        table.setRowSelectionInterval(0, 0);

        model.moveSelected(table, 1);

        assertEquals(1, model.getRowCount());
        assertEquals("A", model.getValueAt(0, 1));
    }
}
