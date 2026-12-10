package ua.kpi.graphedit.ui;

import org.junit.jupiter.api.Test;
import ua.kpi.graphedit.soa.EventBus;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class BackgroundRunnerTest {

    private final List<String> log = Collections.synchronizedList(new ArrayList<>());
    private final EventBus bus = new EventBus();
    private final BackgroundRunner runner = new BackgroundRunner(bus, busy -> log.add(busy ? "busy" : "idle"));

    @Test
    void resultIsDeliveredInSwingThreadAfterIdle() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        boolean[] onEdt = new boolean[1];
        runner.run(() -> 42, value -> {
            log.add("result " + value);
            onEdt[0] = SwingUtilities.isEventDispatchThread();
            done.countDown();
        });
        assertTrue(done.await(5, TimeUnit.SECONDS));
        assertTrue(onEdt[0]);
        assertEquals(List.of("busy", "idle", "result 42"), log);
        assertFalse(runner.isBusy());
    }

    @Test
    void failureIsPublishedAsErrorAndResultIsNotDelivered() throws Exception {
        CountDownLatch error = new CountDownLatch(1);
        bus.subscribe("error", text -> {
            log.add("error " + text);
            error.countDown();
        });
        runner.run(() -> {
            throw new IllegalStateException("диск заповнений");
        }, value -> log.add("result"));
        assertTrue(error.await(5, TimeUnit.SECONDS));
        assertEquals(List.of("busy", "idle", "error диск заповнений"), log);
    }

    @Test
    void secondTaskIsRejectedWhileFirstRuns() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);
        assertTrue(runner.run(() -> {
            release.await(5, TimeUnit.SECONDS);
            return "перша";
        }, value -> done.countDown()));
        assertTrue(runner.isBusy());
        assertFalse(runner.run(() -> "друга", value -> log.add("друга виконалась")));
        release.countDown();
        assertTrue(done.await(5, TimeUnit.SECONDS));
        assertFalse(log.contains("друга виконалась"));
    }

    @Test
    void runnerAcceptsNewTaskAfterFinishing() throws Exception {
        CountDownLatch first = new CountDownLatch(1);
        runner.run(() -> 1, v -> first.countDown());
        assertTrue(first.await(5, TimeUnit.SECONDS));
        CountDownLatch second = new CountDownLatch(1);
        assertTrue(runner.run(() -> 2, v -> second.countDown()));
        assertTrue(second.await(5, TimeUnit.SECONDS));
    }
}
