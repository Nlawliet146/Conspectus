package app.conspectus.capture;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Looper;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import java.util.Collections;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SaveActivityTest {
    private static final String LINK = "https://www.instagram.com/reel/DAbc12345/";
    private final Context app = RuntimeEnvironment.getApplication();
    private SqliteReels store;
    private ReelFiler filer;
    private Reel reel;

    @Before public void oneReelWaiting() {
        store = SqliteReels.get(app);
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        filer = new ReelFiler(store);
        reel = filer.share(null, LINK, "Reel").reel;
    }
    private ActivityController<SaveActivity> edit() {
        return Robolectric.buildActivity(SaveActivity.class, new Intent(app, SaveActivity.class).putExtra(SaveActivity.REEL_ID, reel.id)).setup();
    }
    private static TextView view(ActivityController<SaveActivity> a, int id) { return a.get().findViewById(id); }

    @Test public void aCaptionThatArrivesWhileEditingIsKept() {
        ActivityController<SaveActivity> a = edit();
        captionArrives();
        view(a, R.id.name).setText("My own name");
        view(a, R.id.save).performClick();
        assertMerged();
    }
    @Test public void alsoWhenTheScreenWasTurned() {
        ActivityController<SaveActivity> a = edit();
        captionArrives();
        view(a, R.id.name).setText("My own name");
        Bundle state = new Bundle();
        a.pause().stop().saveInstanceState(state).destroy();
        a = Robolectric.buildActivity(SaveActivity.class, a.get().getIntent()).create(state).start().restoreInstanceState(state).resume();
        view(a, R.id.save).performClick();
        assertMerged();
    }
    private void captionArrives() {
        filer.captionRead(reel.id, "Snow in Shimla this winter", true);
        filer.coverRead(reel.id, "words on the cover", Collections.emptyList(), "cover.jpg", false);
    }
    private void assertMerged() {
        Reel r = store.byId(reel.id);
        assertEquals("My own name", r.name);
        assertEquals("Snow in Shimla this winter", r.note);
        assertEquals("words on the cover", r.coverText);
        assertEquals("cover.jpg", r.picture);
    }

    @Test public void whatTheUserClearsIsCleared() {
        captionArrives();
        ActivityController<SaveActivity> a = edit();
        view(a, R.id.note).setText("");
        view(a, R.id.save).performClick();
        assertEquals("", store.byId(reel.id).note);
    }

    @Test public void addingTheLinkOfASavedReelKeepsWhatItHad() {
        captionArrives();
        String name = store.byId(reel.id).name, group = store.byId(reel.id).group;
        ActivityController<SaveActivity> a = Robolectric.buildActivity(SaveActivity.class, new Intent(app, SaveActivity.class)).setup();
        view(a, R.id.link).setText(LINK);
        view(a, R.id.save).performClick();
        Reel r = store.byId(reel.id);
        assertEquals("Snow in Shimla this winter", r.note);
        assertEquals(name, r.name);
        assertEquals(group, r.group);
    }

    @Test public void anEditOfAReelDeletedMeanwhileIsNotLost() {
        captionArrives();
        ActivityController<SaveActivity> a = edit();
        store.delete(reel);
        view(a, R.id.name).setText("Still wanted");
        view(a, R.id.save).performClick();
        assertEquals("Still wanted", store.byUrl(LINK).name);
        assertEquals("Snow in Shimla this winter", store.byUrl(LINK).note);
    }

    @Test public void anEditOfAnEntryThatBecamePartOfAnotherIsKept() {
        captionArrives();
        Reel twin = filer.share(null, "https://www.instagram.com/share/reel/BAtoken99/", "Reel").reel;
        ActivityController<SaveActivity> a = Robolectric.buildActivity(SaveActivity.class, new Intent(app, SaveActivity.class).putExtra(SaveActivity.REEL_ID, twin.id)).setup();
        view(a, R.id.link).setText(LINK);
        store.linkFound(twin.id, LINK);
        view(a, R.id.name).setText("My own name");
        view(a, R.id.save).performClick();
        assertEquals(1, store.find(null, "").size());
        assertMerged();
    }

    private ActivityController<SaveActivity> openTwin(Reel twin) {
        return Robolectric.buildActivity(SaveActivity.class, new Intent(app, SaveActivity.class).putExtra(SaveActivity.REEL_ID, twin.id)).setup();
    }
    private Reel twin() { return filer.share(null, "https://www.instagram.com/share/reel/BAtoken99/", "Reel").reel; }

    @Test public void savingAScreenOfAJoinedEntryUndoesNoEarlierEdit() {
        Reel mine = store.byId(reel.id);
        mine.name = "My trip"; mine.group = "Hills";
        filer.saveEdited(mine, true, false);
        Reel twin = twin();
        ActivityController<SaveActivity> a = openTwin(twin);
        store.linkFound(twin.id, LINK);
        view(a, R.id.note).setText("more words");
        view(a, R.id.save).performClick();
        assertEquals(1, store.find(null, "").size());
        Reel left = store.byUrl(LINK);
        assertEquals("My trip|Hills|more words", left.name + "|" + left.group + "|" + left.note);
        store.deleteGroup("Hills"); // forgets its words too
    }
    @Test public void aLinkFoundMeanwhileStays() {
        store.delete(reel);
        Reel twin = twin();
        ActivityController<SaveActivity> a = openTwin(twin);
        store.setSummary(store.linkFound(twin.id, LINK), "A snowy trip.");
        view(a, R.id.name).setText("My own name");
        view(a, R.id.save).performClick();
        Reel left = store.byId(twin.id);
        assertEquals(LINK + "|My own name|A snowy trip.", left.url + "|" + left.name + "|" + left.summary);
    }

    @Test public void endlessTextIsCutSoTheLibraryStillOpens() {
        ActivityController<SaveActivity> a = edit();
        String endless = String.join("", Collections.nCopies(3_000_000, "a"));
        view(a, R.id.name).setText(endless);
        view(a, R.id.save).performClick();
        assertEquals(200, store.find(null, "").get(0).name.length());
    }

    @Test public void anotherAppCannotOpenASavedReelForChanging() {
        Intent in = new Intent(Intent.ACTION_SEND).setClass(app, SaveActivity.class).putExtra(SaveActivity.REEL_ID, reel.id);
        ActivityController<SaveActivity> a = Robolectric.buildActivity(SaveActivity.class, in).setup();
        assertEquals(android.view.View.GONE, a.get().findViewById(R.id.delete).getVisibility());
    }

    @Test public void anEndlessVideoStops() {
        java.io.InputStream endless = new java.io.InputStream() {
            @Override public int read() { return 1; }
            @Override public int read(byte[] b, int off, int len) { return len; }
        };
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        try { SaveActivity.copy(endless, out, 1_000_000); fail(); } catch (java.io.IOException expected) { }
        assertTrue(out.size() <= 1_000_000);
    }

    @Test public void backAsksOnlyWhenSomethingWouldBeLost() {
        ActivityController<SaveActivity> a = edit();
        view(a, R.id.back).performClick();
        assertTrue("nothing changed", a.get().isFinishing());

        a = edit();
        view(a, R.id.name).setText("My own name");
        view(a, R.id.back).performClick();
        assertFalse(a.get().isFinishing());
        AlertDialog ask = (AlertDialog) ShadowDialog.getLatestDialog();
        ask.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertFalse("keep editing", a.get().isFinishing());

        a.get().onBackPressed();
        ((AlertDialog) ShadowDialog.getLatestDialog()).getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertTrue("discarded", a.get().isFinishing());
        assertEquals("Reel", store.byId(reel.id).name);
    }
}
