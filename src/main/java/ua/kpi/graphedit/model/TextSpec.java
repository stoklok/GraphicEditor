package ua.kpi.graphedit.model;

public record TextSpec(String text, String fontName, int size, boolean bold, boolean italic,
                       int color, int x, int y) {
    public static final String DEFAULT_FONT = "SansSerif";

    public TextSpec {
        if (text == null) {
            throw new IllegalArgumentException("Текст не може бути порожнім");
        }
        if (size < 1 || size > 1000) {
            throw new IllegalArgumentException("Розмір шрифту має бути від 1 до 1000");
        }
        if (fontName == null || fontName.isBlank() || fontName.contains("|")) {
            throw new IllegalArgumentException("Некоректна назва шрифту");
        }
    }

    public static TextSpec of(String text) {
        return new TextSpec(text, DEFAULT_FONT, 24, false, false, 0xFF000000, 0, 0);
    }

    public TextSpec withText(String value) { return new TextSpec(value, fontName, size, bold, italic, color, x, y); }

    public TextSpec at(int px, int py) { return new TextSpec(text, fontName, size, bold, italic, color, px, py); }

    public String encodeFont() {
        int style = (bold ? 1 : 0) | (italic ? 2 : 0);
        return fontName + "|" + size + "|" + style + "|" + color + "|" + x + "|" + y;
    }

    public static TextSpec decode(String text, String encoded) {
        TextSpec base = of(text == null ? "" : text);
        if (encoded == null || encoded.isBlank()) {
            return base;
        }
        String[] p = encoded.split("\\|");
        if (p.length != 6) {
            return base;
        }
        try {
            int style = Integer.parseInt(p[2]);
            return new TextSpec(base.text(), p[0], Integer.parseInt(p[1]), (style & 1) != 0, (style & 2) != 0,
                    Integer.parseInt(p[3]), Integer.parseInt(p[4]), Integer.parseInt(p[5]));
        } catch (IllegalArgumentException e) {
            return base;
        }
    }
}
