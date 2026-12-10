package ua.kpi.graphedit;

import ua.kpi.graphedit.db.DatabaseContext;
import ua.kpi.graphedit.service.DrawingService;
import ua.kpi.graphedit.service.EffectService;
import ua.kpi.graphedit.service.FileService;
import ua.kpi.graphedit.service.LayerService;
import ua.kpi.graphedit.service.ProjectService;
import ua.kpi.graphedit.service.StorageService;
import ua.kpi.graphedit.soa.EventBus;
import ua.kpi.graphedit.soa.ServiceRegistry;
import ua.kpi.graphedit.style.StyleFactory;
import ua.kpi.graphedit.ui.MainWindow;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::start);
    }

    private static void start() {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) ->
                JOptionPane.showMessageDialog(null, "Непередбачена помилка:\n" + error,
                        "Графічний редактор", JOptionPane.ERROR_MESSAGE));
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }
        try {
            Path dir = Path.of(System.getProperty("user.home"), ".graphedit");
            Files.createDirectories(dir);
            DatabaseContext db = new DatabaseContext(dir.resolve("graphedit.db").toString());

            EventBus bus = new EventBus();
            bus.setDispatcher(task -> {
                if (SwingUtilities.isEventDispatchThread()) {
                    task.run();
                } else {
                    SwingUtilities.invokeLater(task);
                }
            });
            ServiceRegistry registry = new ServiceRegistry();
            StorageService storage = new StorageService(db, bus);
            ProjectService projects = new ProjectService(storage, bus);
            LayerService layers = new LayerService(projects, bus);
            registry.register(storage);
            registry.register(projects);
            registry.register(layers);
            registry.register(new DrawingService(layers, new StyleFactory()));
            registry.register(new EffectService(layers));
            registry.register(new FileService(projects, layers, bus));

            new MainWindow(registry, bus, () -> {
                try {
                    db.close();
                } catch (Exception ignored) {
                }
            }).setVisible(true);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Не вдалося запустити програму:\n" + e.getMessage(),
                    "Графічний редактор", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
