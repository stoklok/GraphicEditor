package ua.kpi.graphedit.ui;

import ua.kpi.graphedit.soa.EventBus;

import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public class BackgroundRunner {
    private final EventBus bus;
    private final Consumer<Boolean> busyListener;
    private volatile boolean busy;

    public BackgroundRunner(EventBus bus, Consumer<Boolean> busyListener) {
        this.bus = bus;
        this.busyListener = busyListener;
    }

    public boolean isBusy() { return busy; }

    public <T> boolean run(Callable<T> work, Consumer<T> onDone) {
        if (busy) {
            return false;
        }
        setBusy(true);
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override protected void done() {
                setBusy(false);
                try {
                    onDone.accept(get());
                } catch (ExecutionException e) {
                    report(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException e) {
                    report(e);
                }
            }
        }.execute();
        return true;
    }

    private void setBusy(boolean value) {
        busy = value;
        busyListener.accept(value);
    }

    private void report(Throwable error) {
        String message = error.getMessage();
        bus.publish("error", message != null ? message : error.getClass().getSimpleName());
    }
}
