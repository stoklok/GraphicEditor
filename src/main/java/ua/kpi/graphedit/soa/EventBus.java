package ua.kpi.graphedit.soa;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class EventBus {
    private final Map<String, List<Consumer<Object>>> subscribers = new HashMap<>();

    public void subscribe(String topic, Consumer<Object> handler) {
        subscribers.computeIfAbsent(topic, t -> new ArrayList<>()).add(handler);
    }

    public void publish(String topic, Object payload) {
        for (Consumer<Object> h : subscribers.getOrDefault(topic, List.of())) {
            h.accept(payload);
        }
    }
}
