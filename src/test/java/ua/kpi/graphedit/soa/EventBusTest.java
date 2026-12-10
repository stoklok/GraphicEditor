package ua.kpi.graphedit.soa;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EventBusTest {

    @Test
    void handlersReceivePayloadOfTheirTopicOnly() {
        EventBus bus = new EventBus();
        List<Object> a = new ArrayList<>();
        List<Object> b = new ArrayList<>();
        bus.subscribe("a", a::add);
        bus.subscribe("b", b::add);
        bus.publish("a", "перше");
        bus.publish("a", "друге");
        assertEquals(List.of("перше", "друге"), a);
        assertTrue(b.isEmpty());
    }

    @Test
    void publishWithoutSubscribersIsHarmless() {
        new EventBus().publish("nobody", "x");
    }

    @Test
    void dispatcherDecidesWhenHandlersRun() {
        EventBus bus = new EventBus();
        List<Runnable> queue = new ArrayList<>();
        bus.setDispatcher(queue::add);
        List<Object> got = new ArrayList<>();
        bus.subscribe("t", got::add);
        bus.publish("t", 1);
        bus.publish("t", 2);
        assertTrue(got.isEmpty());
        queue.forEach(Runnable::run);
        assertEquals(List.of(1, 2), got);
    }

    @Test
    void subscribingFromInsideHandlerIsSafe() {
        EventBus bus = new EventBus();
        List<Object> late = new ArrayList<>();
        bus.subscribe("t", p -> bus.subscribe("t", late::add));
        bus.publish("t", "x");
        bus.publish("t", "y");
        assertEquals(List.of("y"), late);
    }
}
