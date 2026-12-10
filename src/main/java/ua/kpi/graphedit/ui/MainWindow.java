package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.db.ProjectRepository.ProjectInfo;
import ua.kpi.graphedit.effects.EffectType;
import ua.kpi.graphedit.format.IImageFormat;
import ua.kpi.graphedit.model.Project;
import ua.kpi.graphedit.model.RasterLayer;
import ua.kpi.graphedit.service.DrawingService;
import ua.kpi.graphedit.service.EffectService;
import ua.kpi.graphedit.service.FileService;
import ua.kpi.graphedit.service.LayerService;
import ua.kpi.graphedit.service.ProjectService;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.ServiceRegistry;

import javax.swing.AbstractAction;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.ListSelectionModel;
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
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.image.BufferedImage;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class MainWindow extends JFrame {
    private static final String TITLE = "Графічний редактор";

    private final ServiceRegistry registry;
    private final ProjectService projects;
    private final LayerService layers;
    private final DrawingService drawing;
    private final EffectService effects;
    private final FileService files;
    private final EventBus bus;
    private final Runnable onClose;

    private final CanvasView canvas;
    private final ToolPanel tools;
    private final JScrollPane scroll;
    private final JLabel message = new JLabel(" ");
    private final JLabel position = new JLabel(" ");
    private final JLabel info = new JLabel(" ");

    private final JMenuItem saveItem = new JMenuItem();
    private final JMenuItem closeItem = new JMenuItem();
    private final JMenuItem importItem = new JMenuItem();
    private final JMenuItem exportItem = new JMenuItem();
    private final JMenuItem undoItem = new JMenuItem();
    private final JMenuItem redoItem = new JMenuItem();
    private final JMenuItem journalItem = new JMenuItem();
    private final JMenu effectsMenu = new JMenu("Ефекти");
    private final JMenu layerMenu = new JMenu("Шар");
    private final ColorPalette palette;
    private final LayerPanel layerPanel;
    private final BackgroundRunner runner;
    private int untitledCounter;
    private boolean dirty;

    public MainWindow(ServiceRegistry registry, EventBus bus, Runnable onClose) {
        super(TITLE);
        this.registry = registry;
        this.bus = bus;
        this.onClose = onClose;
        this.projects = registry.get("ProjectService", ProjectService.class);
        this.layers = registry.get("LayerService", LayerService.class);
        this.drawing = registry.get("DrawingService", DrawingService.class);
        this.effects = registry.get("EffectService", EffectService.class);
        this.files = registry.get("FileService", FileService.class);

        runner = new BackgroundRunner(bus, this::setBusy);
        canvas = new CanvasView(projects, layers, drawing, bus);
        tools = new ToolPanel(canvas, drawing);
        palette = new ColorPalette(drawing);
        layerPanel = new LayerPanel(layers, projects, bus);
        scroll = new JScrollPane(canvas);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getHorizontalScrollBar().setUnitIncrement(24);

        setJMenuBar(buildMenuBar());
        add(scroll, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);

        JPanel west = new JPanel(new BorderLayout());
        west.add(tools, BorderLayout.NORTH);
        west.add(palette, BorderLayout.CENTER);
        add(west, BorderLayout.WEST);
        add(layerPanel, BorderLayout.EAST);

        setGlassPane(buildGlassPane());
        tools.installHotkeys(getRootPane());
        subscribe();
        refresh();

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { requestExit(); }
        });
        setIconImages(Icons.appIcons());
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
        file.add(item("Створити проєкт…", KeyStroke.getKeyStroke(KeyEvent.VK_N, mask), () -> guardUnsaved(this::newProject)));
        file.add(item("Відкрити…", KeyStroke.getKeyStroke(KeyEvent.VK_O, mask), () -> guardUnsaved(this::openProject)));
        configure(saveItem, "Зберегти", KeyStroke.getKeyStroke(KeyEvent.VK_S, mask), this::save);
        file.add(saveItem);
        file.add(item("Видалити проєкт…", null, this::deleteProject));
        configure(closeItem, "Закрити проєкт", KeyStroke.getKeyStroke(KeyEvent.VK_W, mask),
                () -> guardUnsaved(projects::close));
        file.add(closeItem);
        file.addSeparator();
        file.add(item("Відкрити зображення як проєкт…", KeyStroke.getKeyStroke(KeyEvent.VK_O, mask | InputEvent.SHIFT_DOWN_MASK),
                () -> guardUnsaved(this::openImageAsProject)));
        configure(importItem, "Імпорт зображення як шар…", KeyStroke.getKeyStroke(KeyEvent.VK_I, mask), this::importAsLayer);
        file.add(importItem);
        configure(exportItem, "Експорт…", KeyStroke.getKeyStroke(KeyEvent.VK_E, mask), this::export);
        file.add(exportItem);
        file.addSeparator();
        file.add(item("Вийти", KeyStroke.getKeyStroke(KeyEvent.VK_Q, mask), this::requestExit));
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
        edit.addSeparator();
        configure(journalItem, "Журнал дій…", null, this::showJournal);
        edit.add(journalItem);
        bar.add(edit);

        layerMenu.add(item("Додати шар", null, layerPanel::addRaster));
        layerMenu.add(item("Дублювати", KeyStroke.getKeyStroke(KeyEvent.VK_D, mask), layerPanel::duplicate));
        layerMenu.add(item("Злити з нижнім", KeyStroke.getKeyStroke(KeyEvent.VK_E, mask | InputEvent.SHIFT_DOWN_MASK),
                layerPanel::mergeDown));
        layerMenu.add(item("Перейменувати…", null, layerPanel::rename));
        layerMenu.add(item("Видалити", null, layerPanel::delete));
        layerMenu.addSeparator();
        layerMenu.add(item("Редагувати текст…", null, layerPanel::editText));
        layerMenu.add(item("Растеризувати текстовий шар", null, layerPanel::rasterize));
        layerMenu.addSeparator();
        layerMenu.add(item("Перемістити вище", KeyStroke.getKeyStroke(KeyEvent.VK_CLOSE_BRACKET, mask), () -> layerPanel.move(1)));
        layerMenu.add(item("Перемістити нижче", KeyStroke.getKeyStroke(KeyEvent.VK_OPEN_BRACKET, mask), () -> layerPanel.move(-1)));
        bar.add(layerMenu);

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

        JMenu help = new JMenu("Довідка");
        help.add(item("Про програму…", null, this::about));
        bar.add(help);
        return bar;
    }

    private JMenuItem item(String text, KeyStroke key, Runnable action) {
        JMenuItem item = new JMenuItem();
        configure(item, text, key, action);
        return item;
    }

    private void configure(JMenuItem item, String text, KeyStroke key, Runnable action) {
        item.setAction(new AbstractAction(text) {
            @Override public void actionPerformed(ActionEvent e) {
                if (!runner.isBusy()) {
                    action.run();
                }
            }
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

    private void about() {
        JOptionPane.showMessageDialog(this, """
                Графічний редактор
                Курсова робота з дисципліни «Технології розроблення програмного забезпечення»

                Інструменти: P олівець, E гумка, L лінія, R прямокутник, O еліпс,
                F заливка, I піпетка, T текст. Esc скасовує жест малювання.
                Ctrl+Z / Ctrl+Y — скасувати / повторити, Ctrl+колесо — масштаб.

                Java 17, Swing, SQLite""", "Про програму", JOptionPane.INFORMATION_MESSAGE);
    }

    private void newProject() {
        NewProjectDialog.ask(this, freeProjectName()).ifPresent(r ->
                run(() -> projects.createProject(r.name(), r.width(), r.height(), r.background())));
    }

    private String freeProjectName() {
        Set<String> taken = new HashSet<>();
        try {
            projects.list().forEach(info -> taken.add(info.name()));
        } catch (RuntimeException e) {
        }
        String candidate;
        do {
            untitledCounter++;
            candidate = "Без назви " + untitledCounter;
        } while (taken.contains(candidate));
        return candidate;
    }

    private void openProject() {
        run(() -> chooseProject("Відкрити проєкт").ifPresent(info ->
                background("Відкриття проєкту «" + info.name() + "»", () -> projects.open(info.id()), opened -> {
                    if (opened.isEmpty()) {
                        show("Проєкт «" + info.name() + "» не знайдено", true);
                    }
                })));
    }

    private void deleteProject() {
        run(() -> chooseProject("Видалити проєкт").ifPresent(info -> {
            int answer = JOptionPane.showConfirmDialog(this, "Видалити проєкт «" + info.name() + "» безповоротно?",
                    "Видалення", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (answer == JOptionPane.YES_OPTION) {
                projects.delete(info.id());
                show("Проєкт «" + info.name() + "» видалено", false);
            }
        }));
    }

    private Optional<ProjectInfo> chooseProject(String title) {
        List<ProjectInfo> all = projects.list();
        if (all.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Збережених проєктів ще немає", title, JOptionPane.INFORMATION_MESSAGE);
            return Optional.empty();
        }
        JList<ProjectInfo> list = new JList<>(all.toArray(new ProjectInfo[0]));
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object value, int i, boolean sel, boolean foc) {
                super.getListCellRendererComponent(l, value, i, sel, foc);
                ProjectInfo p = (ProjectInfo) value;
                setText(p.name() + "  —  " + p.width() + " × " + p.height() + "  (" + p.updatedAt() + ")");
                return this;
            }
        });
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setSelectedIndex(0);
        JScrollPane pane = new JScrollPane(list);
        pane.setPreferredSize(new Dimension(420, 220));
        int answer = JOptionPane.showConfirmDialog(this, pane, title, JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return answer == JOptionPane.OK_OPTION ? Optional.ofNullable(list.getSelectedValue()) : Optional.empty();
    }

    private void openImageAsProject() {
        ExportDialog.chooseImage(this, "Відкрити зображення").ifPresent(file ->
                background("Читання зображення", () -> readImage(file),
                        image -> run(() -> files.createProjectFromImage(image))));
    }

    private void importAsLayer() {
        ExportDialog.chooseImage(this, "Імпорт зображення як шар").ifPresent(file ->
                background("Читання зображення", () -> readImage(file), image -> run(() -> {
                    files.addImportedLayer(image);
                    show("Зображення додано як новий шар", false);
                })));
    }

    private RasterLayer readImage(Path file) {
        try {
            return files.readImage(file);
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося відкрити зображення: " + e.getMessage(), e);
        }
    }

    private void export() {
        String defaultName = projects.requireCurrent().getName();
        ExportDialog.ask(this, defaultName).ifPresent(r -> {
            int layerIndex = layers.activeIndex();
            IImageFormat format = files.exportFormat(r.format(), r.jpegQuality());
            if (!"PNG".equals(format.name()) && files.exportHasTransparency(r.layerOnly(), layerIndex)) {
                String background = projects.requireCurrent().getBackground();
                int answer = JOptionPane.showConfirmDialog(this,
                        "Формат " + format.name() + " не підтримує прозорість: прозорі області буде заповнено "
                                + "кольором тла проєкту (" + background + ").\nПродовжити?",
                        "Експорт", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (answer != JOptionPane.YES_OPTION) {
                    return;
                }
            }
            background("Експорт", () -> {
                try {
                    if (r.layerOnly()) {
                        files.exportLayer(r.file(), layerIndex, format);
                    } else {
                        files.exportProject(r.file(), format);
                    }
                    return r.file();
                } catch (IOException e) {
                    throw new IllegalStateException("Не вдалося записати файл: " + e.getMessage(), e);
                }
            }, file -> show("Експортовано: " + file, false));
        });
    }

    private void save() {
        saveThen(() -> { });
    }

    private void saveThen(Runnable next) {
        background("Збереження", () -> projects.save(), id -> {
            show("Проєкт збережено", false);
            next.run();
        });
    }

    private void guardUnsaved(Runnable action) {
        if (!projects.hasCurrent() || !dirty) {
            action.run();
            return;
        }
        Object[] options = {"Зберегти", "Не зберігати", "Скасувати"};
        int answer = JOptionPane.showOptionDialog(this,
                "У проєкті «" + projects.requireCurrent().getName() + "» є незбережені зміни.",
                "Незбережені зміни", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                null, options, options[0]);
        if (answer == 0) {
            saveThen(action);
        } else if (answer == 1) {
            action.run();
        }
    }

    private <T> void background(String label, Callable<T> work, Consumer<T> onDone) {
        if (runner.run(work, onDone)) {
            show(label + "…", false);
        }
    }

    private void setBusy(boolean busy) {
        getGlassPane().setVisible(busy);
        refresh();
    }

    private JPanel buildGlassPane() {
        JPanel glass = new JPanel();
        glass.setOpaque(false);
        glass.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        MouseAdapter swallow = new MouseAdapter() { };
        glass.addMouseListener(swallow);
        glass.addMouseMotionListener(swallow);
        glass.addMouseWheelListener(swallow);
        return glass;
    }

    private void applyEffect(EffectType type) {
        try {
            BufferedImage[] images = effects.preview(type, 220);
            if (EffectPreviewDialog.confirm(this, type.label(), images[0], images[1])) {
                effects.apply(type);
            }
        } catch (RuntimeException e) {
            bus.publish("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
        }
    }

    private void showJournal() {
        Project p = projects.requireCurrent();
        JournalDialog.show(this, p.getName(), p.getJournal());
    }

    private void requestExit() {
        if (runner.isBusy()) {
            show("Дочекайтеся завершення поточної операції", true);
            return;
        }
        guardUnsaved(this::exit);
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
            dirty = false;
            drawing.clearHistory();
            show("Відкрито проєкт «" + name + "»", false);
            refresh();
        });
        bus.subscribe("project.saved", name -> {
            dirty = false;
            refresh();
        });
        bus.subscribe("project.closed", name -> {
            dirty = false;
            drawing.clearHistory();
            refresh();
        });
        bus.subscribe("layer.changed", name -> {
            dirty = true;
            refresh();
        });
        bus.subscribe("error", text -> show(String.valueOf(text), true));
        canvas.setViewListener(this::refresh);
        canvas.setHoverListener(p -> position.setText(p.x + ", " + p.y));
        canvas.setPickListener(argb -> {
            palette.pickArgb(argb);
            show(String.format("Піпетка: #%06X", argb & 0xFFFFFF), false);
        });
        canvas.setMessageListener(text -> show(text, false));
    }

    private void show(String text, boolean error) {
        message.setForeground(error ? new Color(0xB00020) : Color.DARK_GRAY);
        message.setText(text);
    }

    private static String withDescription(String title, String description) {
        if (description.isEmpty()) {
            return title;
        }
        String shortText = description.length() > 40 ? description.substring(0, 37) + "…" : description;
        return title + ": " + shortText;
    }

    private void refresh() {
        boolean open = projects.hasCurrent();
        saveItem.setEnabled(open);
        closeItem.setEnabled(open);
        importItem.setEnabled(open);
        exportItem.setEnabled(open);
        effectsMenu.setEnabled(open);
        layerMenu.setEnabled(open);
        undoItem.setEnabled(drawing.canUndo());
        redoItem.setEnabled(drawing.canRedo());
        undoItem.setText(withDescription("Скасувати", open ? layers.history().undoDescription() : ""));
        redoItem.setText(withDescription("Повторити", open ? layers.history().redoDescription() : ""));
        journalItem.setEnabled(open);
        if (open) {
            Project p = projects.requireCurrent();
            setTitle((dirty ? "* " : "") + p.getName() + " — " + TITLE);
            info.setText(p.getWidth() + " × " + p.getHeight() + "   " + Math.round(canvas.getZoom() * 100) + "%");
        } else {
            setTitle(TITLE);
            info.setText(" ");
            position.setText(" ");
        }
    }
}
