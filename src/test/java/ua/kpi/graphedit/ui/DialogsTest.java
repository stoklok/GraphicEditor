package ua.kpi.graphedit.ui;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class DialogsTest {

    @Test
    void newProjectFormHasSensibleDefaults() {
        NewProjectDialog.Result r = new NewProjectDialog("Без назви 1").result();
        assertEquals("Без назви 1", r.name());
        assertEquals(800, r.width());
        assertEquals(600, r.height());
        assertEquals("#FFFFFF", r.background());
        assertNull(new NewProjectDialog("X").validationError());
    }

    @Test
    void presetFillsSizes() {
        NewProjectDialog form = new NewProjectDialog("X");
        form.applyPreset(3);
        assertEquals(1920, form.result().width());
        assertEquals(1080, form.result().height());
        form.applyPreset(4);
        assertEquals(1920, form.result().width());
    }

    @Test
    void backgroundIsFormattedAsHex() {
        NewProjectDialog form = new NewProjectDialog("X");
        form.setBackgroundColor(0x3C78C8);
        assertEquals("#3C78C8", form.result().background());
    }

    @Test
    void blankNameIsRejectedAndNameIsTrimmed() {
        NewProjectDialog form = new NewProjectDialog("  ");
        assertNotNull(form.validationError());
        form.setProjectName("  Малюнок  ");
        assertNull(form.validationError());
        assertEquals("Малюнок", form.result().name());
    }

    @Test
    void exportKeepsKnownExtensionAndTakesFormatFromIt() {
        ExportDialog.Result r = ExportDialog.resolve(new File("picture.JPG"), "PNG", false);
        assertEquals("JPG", r.format());
        assertEquals(Path.of("picture.JPG"), r.file());
        assertEquals("JPG", ExportDialog.resolve(new File("a.jpeg"), "PNG", false).format());
    }

    @Test
    void exportAddsFilterExtensionWhenMissingOrUnknown() {
        ExportDialog.Result noExt = ExportDialog.resolve(new File("picture"), "BMP", true);
        assertEquals(Path.of("picture.bmp"), noExt.file());
        assertEquals("BMP", noExt.format());
        assertTrue(noExt.layerOnly());
        assertEquals(Path.of("v1.2.png"), ExportDialog.resolve(new File("v1.2"), "PNG", false).file());
    }
}
