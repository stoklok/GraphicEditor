package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.service.DrawingService;
import ua.kpi.graphedit.service.EffectService;
import ua.kpi.graphedit.service.LayerService;
import ua.kpi.graphedit.service.ProjectService;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.ServiceRegistry;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MainWindow extends JFrame {
    private static final String TITLE = "Графічний редактор";

    private final ServiceRegistry registry;
    private final ProjectService projects;
    private final LayerService layers;
    private final DrawingService drawing;
    private final EffectService effects;
    private final EventBus bus;
    private final Runnable onClose;

    private final CanvasView canvas;
    private final ToolPanel tools;
    private final JScrollPane scroll;
    private final JLabel message = new JLabel(" ");
    private final JLabel position = new JLabel(" ");
    private final JLabel info = new JLabel(" ");

    private final JMenuItem saveItem = new JMenuItem();
    private final JMenuItem undoItem = new JMenuItem();
    private final JMenuItem redoItem = new JMenuItem();
    private final JMenu effectsMenu = new JMenu("Ефекти");
    private int untitledCounter;

    public MainWindow(ServiceRegistry registry, EventBus bus, Runnable onClose) {
        super(TITLE);
        this.registry = registry;
        this.bus = bus;
        this.onClose = onClose;
        this.projects = registry.get("ProjectService", ProjectService.class);
        this.layers = registry.get("LayerService", LayerService.class);
        this.drawing = registry.get("DrawingService", DrawingService.class);
        this.effects = registry.get("EffectService", EffectService.class);

        canvas = new CanvasView(projects, layers, drawing, bus);
        tools = new ToolPanel(canvas, drawing);
        scroll = new JScrollPane(canvas);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);

        setJMenuBar(buildMenuBar());
        add(scroll, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        JPanel west = new JPanel(new BorderLayout());
        west.add(tools, BorderLayout.NORTH);
        west.add(new ColorPalette(drawing), BorderLayout.CENTER);
        add(west, BorderLayout.WEST);
        add(new LayerPanel(layers, projects, bus), BorderLayout.EAST);

        subscribe();
        refresh();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { exit(); }
        });
        setMinimumSize(new Dimension(640, 480));
        setSize(1100, 760);
        setLocationRelativeTo(null);
    }

    public CanvasView canvas() { return canvas; }

    public ToolPanel tools() { return tools; }

    private JMenuBar buildMenuBar() {
        int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JMenuBar bar = new JMenuBar();

        JMenu file = new JMenu("Файл");
        file.add(item("Новий", KeyStroke.getKeyStroke(KeyEvent.VK_N, mask), this::newProject));
        configure(saveItem, "Зберегти", KeyStroke.getKeyStroke(KeyEvent.VK_S, mask), this::save);
        file.add(saveItem);
        file.addSeparator();
        file.add(item("Вийти", KeyStroke.getKeyStroke(KeyEvent.VK_Q, mask), this::exit));
        bar.add(file);

        JMenu edit = new JMenu("Редагування");
        configure(undoItem, "Скасувати", KeyStroke.getKeyStroke(KeyEvent.VK_Z, mask), () -> {
            if (!drawing.undo()) show("Нічого скасовувати", false);
        });
        configure(redoItem, "Повторити", KeyStroke.getKeyStroke(KeyEvent.VK_Y, mask), () -> {
            if (!drawing.redo()) show("Нічого повторювати", false);
        });
        edit.add(undoItem);
        edit.add(redoItem);
        bar.add(edit);

        for (EffectType type : effects.available()) {
            effectsMenu.add(item(type.label(), null, () -> applyEffect(type)));
        }
        effectsMenu.addSeparator();
        effectsMenu.add(item("Зняти всі ефекти", null, () -> run(effects::clear)));
        bar.add(effectsMenu);

        JMenu view = new JMenu("Вигляд");
        view.add(item("Збільшити", KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, mask), canvas::zoomIn));
        view.add(item("Зменшити", KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, mask), canvas::zoomOut));
        view.add(item("Масштаб 100%", KeyStroke.getKeyStroke(KeyEvent.VK_0, mask), () -> canvas.setZoom(1.0)));
        bar.add(view);
        return bar;
    }

    private JMenuItem item(String text, KeyStroke key, Runnable action) {
        JMenuItem item = new JMenuItem();
        configure(item, text, key, action);
        return item;
    }

    private void configure(JMenuItem item, String text, KeyStroke key, Runnable action) {
        item.setAction(new AbstractAction(text) {
            @Override public void actionPerformed(ActionEvent e) { action.run(); }
        });
        if (key != null) {
            item.setAccelerator(key);
        }
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setBorder(BorderFactory.createEmptyBorder(3, 8, 3, 8));
        JPanel right = new JPanel();
        right.add(position);
        right.add(info);
        bar.add(message, BorderLayout.CENTER);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void newProject() {
        untitledCounter++;
        run(() -> projects.createProject("Без назви " + untitledCounter, 800, 600, "#FFFFFF"));
    }

    private void save() {
        run(() -> {
            projects.save();
            show("Проєкт збережено", false);
        });
    }

    private void applyEffect(EffectType type) {
        run(() -> effects.apply(type));
    }

    private void exit() {
        registry.stopAll();
        onClose.run();
        dispose();
    }

    private void run(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            bus.publish("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        }
    }

    private void subscribe() {
        bus.subscribe("project.opened", name -> {
            drawing.clearHistory();
            show("Відкрито проєкт «" + name + "»", false);
            refresh();
        });
        bus.subscribe("project.saved", name -> refresh());
        bus.subscribe("project.closed", name -> {
            drawing.clearHistory();
            refresh();
        });
        bus.subscribe("layer.changed", name -> refresh());
        bus.subscribe("error", text -> show(String.valueOf(text), true));
        canvas.setViewListener(this::refresh);
        canvas.setHoverListener(p -> position.setText(p.x + ", " + p.y));
    }

    private void show(String text, boolean error) {
        message.setForeground(error ? new Color(0xB00020) : Color.DARK_GRAY);
        message.setText(text);
    }

    private void refresh() {
        boolean open = projects.hasCurrent();
        saveItem.setEnabled(open);
        effectsMenu.setEnabled(open);
        undoItem.setEnabled(drawing.canUndo());
        redoItem.setEnabled(drawing.canRedo());
        if (open) {
            Project p = projects.requireCurrent();
            setTitle(p.getName() + " — " + TITLE);
            info.setText(p.getWidth() + " × " + p.getHeight() + "   " + Math.round(canvas.getZoom() * 100) + "%");
        } else {
            setTitle(TITLE);
            info.setText(" ");
            position.setText(" ");
        }
    }
}
