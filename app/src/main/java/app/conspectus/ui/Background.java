package app.conspectus.ui;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Slow work for something on the screen, done on another thread so that the screen never stutters. Use it from the main thread. */
public final class Background {
    private static final long IDLE_S = 5;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final AtomicInteger UNFINISHED = new AtomicInteger();
    private final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, IDLE_S, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), r -> new Thread(r, "for-screen"));
    private volatile int newest;

    public Background() { worker.allowCoreThreadTimeOut(true); }

    /** Makes something and shows it on the main thread, unless latest() or cancel() is called before that. */
    public <T> void latest(Supplier<T> make, Consumer<T> show) {
        int mine = ++newest;
        run(() -> {
            if (mine != newest) return; // e.g. another letter was typed
            T made = make.get();
            MAIN.post(() -> { if (mine == newest) show.accept(made); });
        });
    }

    /** Work that shows nothing. It is never skipped. */
    public void run(Runnable work) {
        UNFINISHED.incrementAndGet();
        worker.execute(() -> { try { work.run(); } finally { UNFINISHED.decrementAndGet(); } });
    }

    /** Nothing that latest() still makes will be shown. */
    public void cancel() { newest++; }

    /** Lets tests wait. */
    public static boolean idle() { return UNFINISHED.get() == 0; }
}
