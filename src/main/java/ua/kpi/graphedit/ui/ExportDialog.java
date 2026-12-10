package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.service.FileService;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSlider;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.File;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

public class ExportDialog {

    public record Result(Path file, String format, boolean layerOnly, int jpegQuality) {
        public Result(Path file, String format, boolean layerOnly) {
            this(file, format, layerOnly, 90);
        }
    }

    private static File lastDirectory;

    private ExportDialog() { }

    public static Optional<Result> ask(Component parent, String defaultName) {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle("Експорт зображення");
        chooser.setAcceptAllFileFilterUsed(false);
        FileNameExtensionFilter png = new FileNameExtensionFilter("PNG (*.png)", "png");
        chooser.addChoosableFileFilter(png);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("JPEG (*.jpg)", "jpg", "jpeg"));
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("BMP (*.bmp)", "bmp"));
        chooser.setFileFilter(png);
        chooser.setSelectedFile(new File(defaultName));

        JRadioButton whole = new JRadioButton("Весь проєкт (видимі шари)", true);
        JRadioButton layer = new JRadioButton("Лише активний шар");
        ButtonGroup group = new ButtonGroup();
        group.add(whole);
        group.add(layer);
        JPanel accessory = new JPanel();
        accessory.setLayout(new BoxLayout(accessory, BoxLayout.Y_AXIS));
        accessory.add(new JLabel("Що експортувати:"));
        accessory.add(whole);
        accessory.add(layer);
        JLabel qualityLabel = new JLabel("Якість JPG: 90%");
        JSlider quality = new JSlider(10, 100, 90);
        quality.addChangeListener(e -> qualityLabel.setText("Якість JPG: " + quality.getValue() + "%"));
        accessory.add(Box.createVerticalStrut(10));
        accessory.add(qualityLabel);
        accessory.add(quality);
        chooser.setAccessory(accessory);

        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        lastDirectory = chooser.getCurrentDirectory();
        Result base = resolve(chooser.getSelectedFile(), filterFormat(chooser.getFileFilter()), layer.isSelected());
        Result result = new Result(base.file(), base.format(), base.layerOnly(), quality.getValue());
        if (result.file().toFile().exists() && JOptionPane.showConfirmDialog(parent,
                "Файл «" + result.file().getFileName() + "» уже існує. Замінити його?",
                "Експорт", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return Optional.empty();
        }
        return Optional.of(result);
    }

    public static Optional<Path> chooseImage(Component parent, String title) {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setDialogTitle(title);
        chooser.setFileFilter(new FileNameExtensionFilter("Зображення (*.png, *.jpg, *.jpeg, *.bmp)",
                "png", "jpg", "jpeg", "bmp"));
        if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return Optional.empty();
        }
        lastDirectory = chooser.getCurrentDirectory();
        return Optional.of(chooser.getSelectedFile().toPath());
    }

    static Result resolve(File selected, String filterFormat, boolean layerOnly) {
        String fileName = selected.getName();
        int dot = fileName.lastIndexOf('.');
        if (dot > 0) {
            try {
                String format = FileService.formatByName(fileName.substring(dot + 1)).name();
                return new Result(selected.toPath(), format, layerOnly);
            } catch (IllegalArgumentException unknownExtension) {
            }
        }
        Path file = selected.toPath().resolveSibling(fileName + "." + filterFormat.toLowerCase(Locale.ROOT));
        return new Result(file, filterFormat, layerOnly);
    }

    private static String filterFormat(javax.swing.filechooser.FileFilter filter) {
        String description = filter.getDescription();
        return description.startsWith("JPEG") ? "JPG" : description.substring(0, 3);
    }
}
