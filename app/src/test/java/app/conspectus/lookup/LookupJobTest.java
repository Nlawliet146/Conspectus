package app.conspectus.lookup;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.SettingsActivity;
import java.util.HashSet;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowToast;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LookupJobTest {
    private static final String REEL = "https://www.instagram.com/reel/DAbc12345/", SHARED = "https://www.instagram.com/share/reel/BAtoken99/";
    private final android.app.Application app = RuntimeEnvironment.getApplication();
    private final android.app.NotificationManager notes = app.getSystemService(android.app.NotificationManager.class);
    private SqliteReels store;

    @Before public void empty() {
        store = SqliteReels.get(app);
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        store.linksSettled();
        org.robolectric.util.ReflectionHelpers.setStaticField(app.conspectus.ConspectusApp.class, "visible", 0); // other tests leave screens open
    }
    private void run(app.conspectus.instagram.LinkResolver links) throws Exception {
        LookupJob job = Robolectric.buildService(LookupJob.class).create().get();
        job.source = url -> { throw new java.io.IOException("offline"); };
        job.links = links;
        job.work(null, new HashSet<>()).join();
        shadowOf(android.os.Looper.getMainLooper()).idle();
    }
    private void copiedThenShared() throws Exception {
        ReelFiler filer = new ReelFiler(store);
        filer.share(null, REEL, "Reel");
        assertEquals(ReelFiler.Outcome.SAVED, filer.share(null, SHARED, "Reel").outcome);
        run(url -> REEL);
        assertEquals(1, store.find(null, "").size());
    }

    @Test public void aSharedLinkToASavedReelIsNotifiedOnce() throws Exception {
        copiedThenShared();
        assertEquals(1, notes.getActiveNotifications().length);
        assertEquals("Reel already there", notes.getActiveNotifications()[0].getNotification().extras.getString("android.title"));
        assertEquals(0, ShadowToast.shownToastCount());
        assertNull(DuplicateNotice.takeMissed(app));
    }
    @Test public void withTheAppOpenItIsOnlyAMessage() throws Exception {
        ActivityController<SettingsActivity> open = Robolectric.buildActivity(SettingsActivity.class).setup();
        copiedThenShared();
        open.pause().stop().destroy();
        assertEquals(0, notes.getActiveNotifications().length);
        assertEquals(1, ShadowToast.shownToastCount());
        assertTrue(ShadowToast.getTextOfLatestToast().startsWith("Reel already there"));
        assertNull(DuplicateNotice.takeMissed(app));
    }
    @Test public void withoutPermissionTheAppSaysItWhenItIsOpened() throws Exception {
        shadowOf(notes).setNotificationsEnabled(false);
        copiedThenShared();
        assertEquals(0, notes.getActiveNotifications().length);
        assertEquals(0, ShadowToast.shownToastCount());
        assertTrue(DuplicateNotice.takeMissed(app).startsWith("Reel already there"));
        assertNull("only once", DuplicateNotice.takeMissed(app));
    }
    @Test public void sharingASavedReelAgainSaysItOnce() {
        new ReelFiler(store).share(null, REEL, "Reel");
        android.content.Intent share = new android.content.Intent(android.content.Intent.ACTION_SEND).putExtra(android.content.Intent.EXTRA_TEXT, REEL + "?igsh=1");
        Robolectric.buildActivity(app.conspectus.capture.ShareActivity.class, share).create();
        assertEquals(1, notes.getActiveNotifications().length);
        assertEquals(0, ShadowToast.shownToastCount());
        notes.cancelAll();
        shadowOf(notes).setNotificationsEnabled(false);
        Robolectric.buildActivity(app.conspectus.capture.ShareActivity.class, share).create();
        assertEquals(0, notes.getActiveNotifications().length);
        assertEquals(1, ShadowToast.shownToastCount());
    }
    @Test public void oldShareLinksBecomeOneQuietlyAndAreRetriedWhenOffline() throws Exception {
        for (String url : new String[]{REEL, SHARED}) {
            Reel r = new Reel();
            r.url = url; r.name = url.equals(SHARED) ? "Mine" : "Caption"; r.editedAt = url.equals(SHARED) ? 7 : 0;
            store.save(r);
        }
        run(url -> { throw new java.io.IOException("offline"); });
        assertEquals(2, store.find(null, "").size());
        assertTrue(store.lookupDue());
        run(url -> REEL);
        assertEquals("Mine", store.find(null, "").get(0).name);
        assertEquals(1, store.find(null, "").size());
        assertFalse(store.lookupDue());
        assertEquals(0, notes.getActiveNotifications().length);
    }
    @Test public void aShareLinkThatLeadsNowhereIsKeptAndNotAskedForEver() throws Exception {
        new ReelFiler(store).share(null, SHARED, "Reel");
        for (int i = 0; i < 4; i++) run(url -> null);
        assertEquals(1, store.find(null, "").size());
        assertFalse(store.lookupDue());
    }

    @Test public void anOddReelDoesNotCrashTheAppForEver() throws Exception {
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
