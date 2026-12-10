package ua.kpi.graphedit.ui;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.model.JournalEntry;
import ua.kpi.graphedit.model.TextSpec;

import javax.swing.table.DefaultTableModel;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DialogsExtraTest {

    @Test
    void journalModelShowsNewestFirst() {
        DefaultTableModel model = JournalDialog.model(List.of(
                new JournalEntry("DRAW", "перша", "2026-01-01T10:00:00Z"),
                new JournalEntry("UNDO", "друга", "2026-01-01T10:00:05Z")));
        assertEquals(2, model.getRowCount());
        assertEquals("друга", model.getValueAt(0, 1));
        assertEquals("перша", model.getValueAt(1, 1));
        assertEquals("Час", model.getColumnName(0));
    }

    @Test
    void journalTimeIsFormattedOrKeptAsIs() {
        assertTrue(JournalDialog.formatTime("2026-01-01T10:00:00Z").matches("\\d\\d\\.\\d\\d\\.2026 \\d\\d:\\d\\d:\\d\\d"));
        assertEquals("не час", JournalDialog.formatTime("не час"));
    }

    @Test
    void textDialogReturnsEnteredValues() {
        TextSpec initial = new TextSpec("Привіт", "Serif", 30, true, false, 0xFF112233, 5, 6);
        TextDialog dialog = new TextDialog(initial);
        assertEquals(initial, dialog.spec());
    }

    @Test
    void textDialogRejectsEmptyText() {
        TextDialog dialog = new TextDialog(new TextSpec("", "SansSerif", 12, false, false, 0xFF000000, 0, 0));
        assertThrows(IllegalArgumentException.class, dialog::spec);
    }

    @Test
    void previewImagesGetCheckerboardBackground() {
        BufferedImage transparent = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        BufferedImage shown = EffectPreviewDialog.onCheckerboard(transparent);
        assertEquals(0xFFFFFF, shown.getRGB(0, 0) & 0xFFFFFF);
        assertEquals(0xCCCCCC, shown.getRGB(8, 0) & 0xFFFFFF);
    }
}
