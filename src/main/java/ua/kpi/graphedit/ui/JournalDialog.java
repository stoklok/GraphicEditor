package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.model.JournalEntry;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import java.awt.Component;
import java.awt.Dimension;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class JournalDialog {
    private static final DateTimeFormatter FORMAT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault());

    private JournalDialog() { }

    public static void show(Component parent, String projectName, List<JournalEntry> entries) {
        JTable table = new JTable(model(entries));
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(380);
        table.setEnabled(false);
        JScrollPane pane = new JScrollPane(table);
        pane.setPreferredSize(new Dimension(560, 320));
        JOptionPane.showMessageDialog(parent, pane, "Журнал дій — " + projectName, JOptionPane.PLAIN_MESSAGE);
    }

    static DefaultTableModel model(List<JournalEntry> entries) {
        DefaultTableModel model = new DefaultTableModel(new Object[]{"Час", "Дія"}, 0);
        for (int i = entries.size() - 1; i >= 0; i--) {
            JournalEntry e = entries.get(i);
            model.addRow(new Object[]{formatTime(e.time()), e.description()});
        }
        return model;
    }

    static String formatTime(String iso) {
        try {
            return FORMAT.format(Instant.parse(iso));
        } catch (RuntimeException ex) {
            return String.valueOf(iso);
        }
    }
}
