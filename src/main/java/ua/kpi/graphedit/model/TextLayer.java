package ua.kpi.graphedit.model;

public class TextLayer extends AbstractLayer {
    private final int width, height;
    private String text;

    public TextLayer(String name, int width, int height, String text) {
        super(name);
        this.width = width;
        this.height = height;
        this.text = text;
    }

    private TextLayer(TextLayer other) {
        super(other);
        this.width = other.width;
        this.height = other.height;
        this.text = other.text;
    }

    public String getText() { return text; }
    @Override public int width() { return width; }
    @Override public int height() { return height; }
    @Override public int getPixel(int x, int y) { return 0; }

    @Override public void setPixel(int x, int y, int argb) {
        throw new UnsupportedOperationException("Текстовий шар не є растровим");
    }

    @Override public TextLayer clone() { return new TextLayer(this); }
}
