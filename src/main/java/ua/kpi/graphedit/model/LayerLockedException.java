package ua.kpi.graphedit.model;

public class LayerLockedException extends RuntimeException {
    public LayerLockedException(String layer) {
        super("Шар «" + layer + "» заблоковано від редагування");
    }
}
