package ua.kpi.graphedit.effects;

import java.util.function.UnaryOperator;

public enum EffectType {
    GRAYSCALE("Чорно-біле", GrayscaleEffect::new),
    INFRARED("Інфрачервоне", InfraredEffect::new),
    NEGATIVE("Негатив", NegativeEffect::new),
    SEPIA("Сепія", SepiaEffect::new),
    BLUR("Розмиття", BlurEffect::new);

    private final String label;
    private final UnaryOperator<IRasterImage> factory;

    EffectType(String label, UnaryOperator<IRasterImage> factory) {
        this.label = label;
        this.factory = factory;
    }

    public String label() { return label; }

    public UnaryOperator<IRasterImage> factory() { return factory; }
}
