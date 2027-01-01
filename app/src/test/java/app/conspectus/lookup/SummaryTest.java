package app.conspectus.lookup;

import static org.junit.Assert.*;

import app.conspectus.ai.Analysis;
import app.conspectus.ai.Analyst;
import app.conspectus.ai.AnalystException;
import app.conspectus.ai.Evidence;
import app.conspectus.instagram.ReelClues;
import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import java.io.IOException;
import java.util.Collections;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SummaryTest {
    private SqliteReels store;
    private Reel reel;
    private int asked;
    private AnalystException.Reason videoFails;
    private final Analyst ai = new Analyst() {
        @Override public Analysis analyse(Evidence e) { throw new AssertionError(); }
        @Override public void checkKey() { }
        @Override public String summarise(Evidence e) throws AnalystException {
            asked++;
            if (e.hasVideo() && videoFails != null) throw new AnalystException(videoFails, "test");
            return e.hasVideo() ? "From the video." : "From the caption.";
        }
    };

    @Before public void oneReel() {
        store = SqliteReels.get(RuntimeEnvironment.getApplication());
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        reel = new Reel();
        reel.url = "https://www.instagram.com/reel/a/"; reel.group = "Food"; reel.name = "Momos";
        store.saveAndLearn(reel, Collections.<String>emptySet());
    }
    private Summary.Result make(Summary.Video video, String caption) throws Exception {
        return new Summary(video, url -> new ReelClues(caption, "")).of(reel, ai, store);
    }

    @Test public void theVideoIsEnough() throws Exception {
        assertEquals(Summary.Result.DONE, make(url -> new byte[1], "x"));
        assertEquals("From the video.", store.byId(reel.id).summary);
        assertEquals(1, asked);
    }
    @Test public void withoutAVideoTheCaptionHelps() throws Exception {
        assertEquals(Summary.Result.DONE, make(url -> { throw new IOException(); }, "x"));
        assertEquals("From the caption.", store.byId(reel.id).summary);
    }
    @Test public void aVideoTheAiCannotReadIsLeftOut() throws Exception {
        videoFails = AnalystException.Reason.UNAVAILABLE;
        assertEquals(Summary.Result.DONE, make(url -> new byte[1], "x"));
        assertEquals("From the caption.", store.byId(reel.id).summary);
    }
    @Test public void atTheLimitItAsksOnlyOnce() throws Exception {
        videoFails = AnalystException.Reason.LIMIT_REACHED;
        try { make(url -> new byte[1], "x"); fail(); } catch (AnalystException e) { assertEquals(videoFails, e.reason); }
        assertEquals(1, asked);
        assertEquals("", store.byId(reel.id).summary);
    }
    @Test public void nothingToReadIsNotSent() throws Exception {
        assertEquals(Summary.Result.NOTHING_TO_READ, make(url -> null, ""));
        reel.url = null;
        assertEquals(Summary.Result.NOTHING_TO_READ, make(url -> new byte[1], "x"));
        assertEquals(0, asked);
    }
}
