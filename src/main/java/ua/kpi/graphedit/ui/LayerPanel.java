package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.model.ILayer;
import ua.kpi.graphedit.model.TextLayer;
import ua.kpi.graphedit.model.TextLayer;
import ua.kpi.graphedit.service.LayerService;
import ua.kpi.graphedit.service.ProjectService;
import ua.kpi.graphedit.soa.EventBus;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

public class LayerPanel extends JPanel {
    private final LayerService layers;
    private final ProjectService projects;
    private final EventBus bus;

    private final DefaultListModel<ILayer> model = new DefaultListModel<>();
    private final JList<ILayer> list = new JList<>(model);
    private final JCheckBox visible = new JCheckBox("Видимий");
    private final JCheckBox locked = new JCheckBox("Заблокований");
    private final JSlider opacity = new JSlider(0, 100, 100);
    private final JLabel opacityLabel = new JLabel("Непрозорість: 100%");
    private final List<JButton> buttons;
    private boolean updating;

    public LayerPanel(LayerService layers, ProjectService projects, EventBus bus) {
        this.layers = layers;
        this.projects = projects;
        this.bus = bus;
        setLayout(new BorderLayout(0, 6));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        add(new JLabel("Шари"), BorderLayout.NORTH);

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new LayerRenderer());
        list.addListSelectionListener(e -> {
            if (!updating && !e.getValueIsAdjusting() && list.getSelectedIndex() >= 0) {
                run(() -> layers.select(layerIndex(list.getSelectedIndex())));
            }
        });
        list.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && list.getSelectedIndex() >= 0) rename();
            }
        });
        add(new JScrollPane(list), BorderLayout.CENTER);

        JButton add = button("+ Шар", this::addRaster);
        JButton renameButton = button("Назва…", this::rename);
        JButton copy = button("Дублювати", this::duplicate);
        JButton merge = button("Злити вниз", this::mergeDown);
        JButton delete = button("Видалити", this::delete);
        JButton up = button("▲ Вище", () -> move(1));
        JButton down = button("▼ Нижче", () -> move(-1));
        buttons = List.of(add, renameButton, copy, merge, delete, up, down);

        JPanel buttonGrid = new JPanel(new GridLayout(0, 2, 4, 4));
        buttons.forEach(buttonGrid::add);

        visible.addActionListener(e -> { if (!updating) run(() -> layers.setVisible(layers.activeIndex(), visible.isSelected())); });
        locked.addActionListener(e -> { if (!updating) run(() -> layers.setLocked(layers.activeIndex(), locked.isSelected())); });
        opacity.addChangeListener(e -> {
            opacityLabel.setText("Непрозорість: " + opacity.getValue() + "%");
            if (!updating) run(() -> layers.setOpacity(layers.activeIndex(), opacity.getValue()));
        });

        JPanel south = new JPanel();
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        for (javax.swing.JComponent c : new javax.swing.JComponent[]{visible, locked, opacityLabel, opacity, buttonGrid}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        south.add(visible);
        south.add(locked);
        south.add(opacityLabel);
        south.add(opacity);
        south.add(javax.swing.Box.createRigidArea(new Dimension(0, 6)));
        south.add(buttonGrid);
        add(south, BorderLayout.SOUTH);

        bus.subscribe("layer.changed", p -> refresh());
        bus.subscribe("layer.selected", p -> refresh());
        bus.subscribe("project.opened", p -> refresh());
        bus.subscribe("project.closed", p -> refresh());
        refresh();
        setPreferredSize(new Dimension(230, 400));
    }

    public void addRaster() {
        run(() -> layers.addRaster("Шар " + (layers.layers().size() + 1)));
    }

    public void duplicate() {
        run(() -> layers.duplicate(layers.activeIndex()));
    }

    public void mergeDown() {
        run(() -> layers.mergeDown(layers.activeIndex()));
    }

    public void editText() {
        run(() -> {
            int index = layers.activeIndex();
            if (!(layers.layers().get(index) instanceof TextLayer text)) {
                throw new IllegalStateException("Активний шар не текстовий");
            }
            TextDialog.ask(this, "Редагувати текст", text.spec()).ifPresent(spec -> layers.updateText(index, spec));
        });
    }

    public void rasterize() {
        run(() -> layers.rasterize(layers.activeIndex()));
    }

    public void delete() {
        run(() -> layers.remove(layers.activeIndex()));
    }

    public void move(int direction) {
        run(() -> {
            int from = layers.activeIndex();
            int to = from + direction;
            if (to >= 0 && to < layers.layers().size()) {
                layers.move(from, to);
            }
        });
    }

    public void rename() {
        run(() -> {
            int index = layers.activeIndex();
            String name = (String) JOptionPane.showInputDialog(this, "Нова назва шару:", "Перейменувати шар",
                    JOptionPane.PLAIN_MESSAGE, null, null, layers.layers().get(index).getName());
            if (name != null) {
                layers.rename(index, name);
            }
        });
    }

    private void refresh() {
        updating = true;
        try {
            model.clear();
            boolean open = projects.hasCurrent();
            if (open) {
                List<ILayer> all = layers.layers();
                for (int i = all.size() - 1; i >= 0; i--) {
                    model.addElement(all.get(i));
                }
                ILayer active = layers.active();
                list.setSelectedIndex(model.indexOf(active));
                visible.setSelected(active.isVisible());
                locked.setSelected(active.isLocked());
                opacity.setValue(active.getOpacity());
                opacityLabel.setText("Непрозорість: " + active.getOpacity() + "%");
            }
            list.setEnabled(open);
            visible.setEnabled(open);
            locked.setEnabled(open);
            opacity.setEnabled(open);
            buttons.forEach(b -> b.setEnabled(open));
        } finally {
            updating = false;
        }
    }

    private int layerIndex(int row) { return model.size() - 1 - row; }

    public List<String> shownNames() {
        return java.util.Collections.list(model.elements()).stream().map(ILayer::getName).toList();
    }

    private JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void run(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            bus.publish("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        }
    }

    private static final class LayerRenderer extends DefaultListCellRenderer {
        @Override public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                                boolean selected, boolean focus) {
            super.getListCellRendererComponent(list, value, index, selected, focus);
            ILayer layer = (ILayer) value;
            StringBuilder text = new StringBuilder();
            if (layer instanceof TextLayer) text.append("[T] ");
            text.append(layer.getName());
            if (!layer.isVisible()) text.append("  (прихований)");
            if (layer.isLocked()) text.append("  (заблокований)");
            if (layer.getOpacity() < 100) text.append("  ").append(layer.getOpacity()).append('%');
            setText(text.toString());
            if (!layer.isVisible() && !selected) {
                setForeground(Color.GRAY);
            }
            return this;
        }
    }
}
