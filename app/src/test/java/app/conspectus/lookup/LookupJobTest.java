package app.conspectus.lookup;

import static org.junit.Assert.*;

import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import java.util.HashSet;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LookupJobTest {
    @Test public void anOddReelDoesNotCrashTheAppForEver() throws Exception {
        SqliteReels store = SqliteReels.get(RuntimeEnvironment.getApplication());
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        new ReelFiler(store).share(null, "https://www.instagram.com/reel/DAbc12345/", "Reel");
        int lookups = 0;
        for (; !store.waiting().isEmpty() && lookups < 5; lookups++) {
            LookupJob job = Robolectric.buildService(LookupJob.class).create().get();
            job.source = url -> { throw new IllegalStateException("odd"); };
            job.work(null, new HashSet<>()).join();
        }
        assertEquals("it gives up after a few tries", 3, lookups);
        assertEquals("and keeps the reel", 1, store.find(null, "").size());
    }
}
