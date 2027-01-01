package app.conspectus.ui;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.os.Looper;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BackgroundTest {
    private final Background background = new Background();
    private final List<String> made = new ArrayList<>(), shown = new ArrayList<>();

    /** Runs what was asked for on other threads, and then what that left for the main thread. */
    public static void settle() {
        while (!Background.idle()) Thread.yield();
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test public void onlyTheNewestIsShownAndTheOnesBetweenAreNotEvenMade() {
        CountDownLatch started = new CountDownLatch(1), typed = new CountDownLatch(1);
        background.latest(() -> { started.countDown(); await(typed); return make("s"); }, shown::add);
        await(started); // or the first one is skipped too, and nothing holds up the second
        background.latest(() -> make("sh"), shown::add);
        background.latest(() -> make("shi"), shown::add);
        typed.countDown();
        settle();
        assertEquals(Arrays.asList("shi"), shown);
        assertFalse(made.contains("sh"));
    }

    @Test public void nothingReachesAClosedScreen() {
        background.latest(() -> make("late"), shown::add);
        background.cancel();
        settle();
        assertTrue(shown.isEmpty());
    }

    private String make(String s) { made.add(s); return s; }
    private static void await(CountDownLatch l) { try { l.await(); } catch (InterruptedException e) { throw new AssertionError(e); } }
}
