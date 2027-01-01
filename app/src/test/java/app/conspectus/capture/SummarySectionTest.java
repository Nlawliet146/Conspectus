package app.conspectus.capture;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.content.Context;
import android.content.Intent;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.lookup.Summary;
import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettingsActivity;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SummarySectionTest {
    private final Context app = RuntimeEnvironment.getApplication();
    private SqliteReels store;
    private Reel reel;

    @Before public void oneReel() {
        store = SqliteReels.get(app);
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        reel = new ReelFiler(store).share(null, "https://www.instagram.com/reel/DAbc12345/", "Reel").reel;
    }

    @Test public void aSummaryTakesThePlaceOfTheButton() {
        SaveActivity a = open(reel.id);
        assertTrue(shown(a, R.id.summarize));
        assertFalse(shown(a, R.id.summary));
        store.setSummary(reel, "Snow in Shimla.");
        a = open(reel.id);
        assertFalse(shown(a, R.id.summarize));
        assertEquals("Snow in Shimla.", ((TextView) a.findViewById(R.id.summary)).getText().toString());
    }

    @Test public void aNewReelHasNothingToSummarizeYet() { assertFalse(shown(open(0), R.id.summarize)); }

    @Test public void withoutAKeyTheButtonOffersToConnectOne() {
        SaveActivity a = open(reel.id);
        a.findViewById(R.id.summarize).performClick();
        assertFalse("one tap is enough", a.findViewById(R.id.summarize).isEnabled());
        while (Summary.running(reel.id)) { Thread.yield(); shadowOf(Looper.getMainLooper()).idle(); }
        assertEquals(AiSettingsActivity.class.getName(), shadowOf(a).getNextStartedActivity().getComponent().getClassName());
        assertTrue(a.findViewById(R.id.summarize).isEnabled());
    }

    private SaveActivity open(long id) {
        return Robolectric.buildActivity(SaveActivity.class, new Intent(app, SaveActivity.class).putExtra(SaveActivity.REEL_ID, id)).setup().get();
    }
    private static boolean shown(SaveActivity a, int id) { View v = a.findViewById(id); return v.isShown(); }
}
