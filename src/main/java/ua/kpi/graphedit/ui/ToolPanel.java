package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.service.DrawingService;
import ua.kpi.graphedit.style.FillMode;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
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
        TOOLS.put(DrawingService.FILL, "Заливка");
        TOOLS.put(DrawingService.PIPETTE, "Піпетка");
        TOOLS.put(DrawingService.TEXT, "Текст");
    }

    private static final Map<String, Integer> HOTKEYS = new LinkedHashMap<>();
    static {
        HOTKEYS.put(DrawingService.PENCIL, java.awt.event.KeyEvent.VK_P);
        HOTKEYS.put(DrawingService.ERASER, java.awt.event.KeyEvent.VK_E);
        HOTKEYS.put(DrawingService.LINE, java.awt.event.KeyEvent.VK_L);
        HOTKEYS.put(DrawingService.RECT, java.awt.event.KeyEvent.VK_R);
        HOTKEYS.put(DrawingService.ELLIPSE, java.awt.event.KeyEvent.VK_O);
        HOTKEYS.put(DrawingService.FILL, java.awt.event.KeyEvent.VK_F);
        HOTKEYS.put(DrawingService.PIPETTE, java.awt.event.KeyEvent.VK_I);
        HOTKEYS.put(DrawingService.TEXT, java.awt.event.KeyEvent.VK_T);
    }

    private static final String[] FONTS = {"SansSerif", "Serif", "Monospaced", "Arial", "Times New Roman", "Verdana"};

    private final CanvasView canvas;
    private final Map<String, JToggleButton> buttons = new LinkedHashMap<>();
    private final JSpinner width;
    private final JComboBox<FillMode> fillMode = new JComboBox<>(FillMode.values());
    private final JSpinner fontSize = new JSpinner(new SpinnerNumberModel(24, 6, 500, 2));
    private final JComboBox<String> font = new JComboBox<>(FONTS);

    public ToolPanel(CanvasView canvas, DrawingService drawing) {
        this.canvas = canvas;
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel grid = new JPanel(new GridLayout(0, 1, 0, 4));
        ButtonGroup group = new ButtonGroup();
        for (Map.Entry<String, String> tool : TOOLS.entrySet()) {
            JToggleButton button = new JToggleButton(tool.getValue(), Icons.tool(tool.getKey()));
            button.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            button.setIconTextGap(8);
            button.setToolTipText(tool.getValue() + " (" + java.awt.event.KeyEvent.getKeyText(HOTKEYS.get(tool.getKey())) + ")");
            button.addActionListener(e -> select(tool.getKey()));
            group.add(button);
            grid.add(button);
            buttons.put(tool.getKey(), button);
        }
        add(left(new JLabel("Інструменти")));
        add(left(grid));

        width = new JSpinner(new SpinnerNumberModel(drawing.style().lineWidth(), 1, 100, 1));
        width.addChangeListener(e -> drawing.setLineWidth((Integer) width.getValue()));
        fillMode.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                String text = switch ((FillMode) value) {
                    case OUTLINE -> "Лише контур";
                    case FILL -> "Лише заливка";
                    case BOTH -> "Контур і заливка";
                };
                return super.getListCellRendererComponent(list, text, index, selected, focus);
            }
        });
        fillMode.setSelectedItem(drawing.style().fillMode());
        fillMode.addActionListener(e -> drawing.setFillMode((FillMode) fillMode.getSelectedItem()));

        add(Box.vertical(12));
        add(left(new JLabel("Товщина")));
        add(left(width));
        add(Box.vertical(4));
        add(left(new JLabel("Фігури")));
        add(left(fillMode));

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
        setPreferredSize(new Dimension(184, getPreferredSize().height));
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

    public void installHotkeys(javax.swing.JComponent target) {
        javax.swing.InputMap inputs = target.getInputMap(javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        javax.swing.ActionMap actions = target.getActionMap();
        for (Map.Entry<String, Integer> hotkey : HOTKEYS.entrySet()) {
            String tool = hotkey.getKey();
            String id = "tool-" + tool;
            inputs.put(javax.swing.KeyStroke.getKeyStroke(hotkey.getValue(), 0), id);
            actions.put(id, new javax.swing.AbstractAction() {
                @Override public void actionPerformed(java.awt.event.ActionEvent e) { select(tool); }
            });
        }
    }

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
