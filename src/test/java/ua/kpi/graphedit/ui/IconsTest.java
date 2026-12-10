package ua.kpi.graphedit.ui;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.service.DrawingService;

import javax.swing.Icon;
import java.awt.Image;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IconsTest {

    @Test
    void everyToolHasAnIcon() {
        for (String tool : List.of(DrawingService.PENCIL, DrawingService.ERASER, DrawingService.LINE,
                DrawingService.RECT, DrawingService.ELLIPSE, DrawingService.FILL, DrawingService.PIPETTE, DrawingService.TEXT)) {
            Icon icon = Icons.tool(tool);
            assertEquals(24, icon.getIconWidth(), tool);
            assertEquals(24, icon.getIconHeight(), tool);
        }
    }

    @Test
    void appIconsComeInThreeSizes() {
        List<Image> images = Icons.appIcons();
        assertEquals(3, images.size());
        assertEquals(16, images.get(0).getWidth(null));
        assertEquals(32, images.get(1).getWidth(null));
        assertEquals(64, images.get(2).getWidth(null));
    }

    @Test
    void unknownToolIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Icons.tool("spray"));
    }
}
