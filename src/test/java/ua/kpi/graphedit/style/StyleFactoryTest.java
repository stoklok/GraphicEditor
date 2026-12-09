package ua.kpi.graphedit.style;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StyleFactoryTest {

    @Test
    void sameParametersGiveSameInstance() {
        StyleFactory factory = new StyleFactory();
        DrawStyle a = factory.getStyle(0xFFFF0000, 2, false, "SansSerif");
        DrawStyle b = factory.getStyle(0xFFFF0000, 2, false, "SansSerif");
        assertSame(a, b);
        assertEquals(1, factory.size());
    }

    @Test
    void differentParametersGiveDifferentInstances() {
        StyleFactory factory = new StyleFactory();
        DrawStyle a = factory.getStyle(0xFFFF0000, 2, false, "SansSerif");
        DrawStyle b = factory.getStyle(0xFF00FF00, 2, false, "SansSerif");
        DrawStyle c = factory.getStyle(0xFFFF0000, 5, false, "SansSerif");
        assertNotSame(a, b);
        assertNotSame(a, c);
        assertEquals(3, factory.size());
    }

    @Test
    void manyCommandsShareFewStyles() {
        StyleFactory factory = new StyleFactory();
        int[] colors = {0xFFFF0000, 0xFF00AA00, 0xFF0000FF};
        List<DrawCommand> history = new ArrayList<>();
        for (int i = 0; i < 10_000; i++) {
            DrawStyle style = factory.getStyle(colors[i % 3], 2, false, "SansSerif");
            history.add(new DrawCommand("Лінія", i, 0, i + 10, 5, style));
        }
        assertEquals(10_000, history.size());
        assertEquals(3, factory.size());
        assertSame(history.get(0).style(), history.get(3).style());
    }
}
