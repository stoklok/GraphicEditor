package ua.kpi.graphedit.soa;

import java.util.LinkedHashMap;
import java.util.Map;

public class ServiceRegistry {
    private final Map<String, IService> services = new LinkedHashMap<>();

    public void register(IService service) {
        services.put(service.name(), service);
        service.start();
    }

    public <T extends IService> T get(String name, Class<T> type) {
        IService s = services.get(name);
        if (s == null) {
            throw new IllegalStateException("Сервіс не зареєстровано: " + name);
        }
        return type.cast(s);
    }

    public Iterable<String> names() {
        return services.keySet();
    }

    public void stopAll() {
        services.values().forEach(IService::stop);
    }
}
