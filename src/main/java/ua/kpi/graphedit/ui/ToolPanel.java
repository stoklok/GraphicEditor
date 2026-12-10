package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.service.DrawingService;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

public class ToolPanel extends JPanel {
    private static final Map<String, String> TOOLS = new LinkedHashMap<>();
    static {
        TOOLS.put(DrawingService.PENCIL, "Олівець");
        TOOLS.put(DrawingService.ERASER, "Гумка");
        TOOLS.put(DrawingService.LINE, "Лінія");
        TOOLS.put(DrawingService.RECT, "Прямокутник");
        TOOLS.put(DrawingService.ELLIPSE, "Еліпс");
        TOOLS.put(DrawingService.TEXT, "Текст");
    }

    private static final String[] FONTS = {"SansSerif", "Serif", "Monospaced", "Arial", "Times New Roman", "Verdana"};

    private final CanvasView canvas;
    private final Map<String, JToggleButton> buttons = new LinkedHashMap<>();
    private final JSpinner width;
    private final JCheckBox fill = new JCheckBox("Заливка");
    private final JSpinner fontSize = new JSpinner(new SpinnerNumberModel(24, 6, 500, 2));
    private final JComboBox<String> font = new JComboBox<>(FONTS);

    public ToolPanel(CanvasView canvas, DrawingService drawing) {
        this.canvas = canvas;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel grid = new JPanel(new GridLayout(0, 1, 0, 4));
        ButtonGroup group = new ButtonGroup();
        for (Map.Entry<String, String> tool : TOOLS.entrySet()) {
            JToggleButton button = new JToggleButton(tool.getValue());
            button.addActionListener(e -> select(tool.getKey()));
            group.add(button);
            grid.add(button);
            buttons.put(tool.getKey(), button);
        }
        add(left(new JLabel("Інструменти")));
        add(left(grid));

        width = new JSpinner(new SpinnerNumberModel(drawing.style().lineWidth(), 1, 100, 1));
        width.addChangeListener(e -> drawing.setLineWidth((Integer) width.getValue()));
        fill.setSelected(drawing.style().fill());
        fill.addActionListener(e -> drawing.setFill(fill.isSelected()));

        add(Box.vertical(12));
        add(left(new JLabel("Товщина")));
        add(left(width));
        add(Box.vertical(4));
        add(left(fill));

        font.setSelectedItem(drawing.style().font());
        font.addActionListener(e -> drawing.setFont((String) font.getSelectedItem()));
        fontSize.setValue(24);
        fontSize.addChangeListener(e -> canvas.setFontSize((Integer) fontSize.getValue()));
        canvas.setFontSize(24);

        add(Box.vertical(12));
        add(left(new JLabel("Текст")));
        add(left(font));
        add(Box.vertical(4));
        add(left(new JLabel("Розмір")));
        add(left(fontSize));

        select(DrawingService.PENCIL);
        setPreferredSize(new Dimension(150, getPreferredSize().height));
    }

    public void select(String tool) {
        JToggleButton button = buttons.get(tool);
        if (button == null) {
            throw new IllegalArgumentException("Невідомий інструмент: " + tool);
        }
        button.setSelected(true);
        canvas.setTool(tool);
    }

    public String selectedTool() { return canvas.getTool(); }

    private static Component left(javax.swing.JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
        return c;
    }

    private static final class Box {
        static Component vertical(int h) {
            return javax.swing.Box.createRigidArea(new Dimension(0, h));
        }
    }
}
