package ua.kpi.graphedit.soa;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class EventBus {
    private final Map<String, List<Consumer<Object>>> subscribers = new ConcurrentHashMap<>();
    private volatile Consumer<Runnable> dispatcher = Runnable::run;

    public void subscribe(String topic, Consumer<Object> handler) {
        subscribers.computeIfAbsent(topic, t -> new CopyOnWriteArrayList<>()).add(handler);
    }

    public void setDispatcher(Consumer<Runnable> dispatcher) {
        this.dispatcher = dispatcher;
    }

    public void publish(String topic, Object payload) {
        dispatcher.accept(() -> {
            for (Consumer<Object> h : subscribers.getOrDefault(topic, List.of())) {
                h.accept(payload);
            }
        });
    }
}
