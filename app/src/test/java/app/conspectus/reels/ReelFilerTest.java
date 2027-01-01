package app.conspectus.reels;

import static app.conspectus.reels.ReelFiler.Outcome.*;
import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class ReelFilerTest {
    private static final String LINK = "https://www.instagram.com/reel/DAbc_12-x/?igsh=abc";
    private final Memory reels = new Memory();
    private final ReelFiler filer = new ReelFiler(reels);

    @Test public void bareLinkIsSavedAtOnceThenNamedFromItsCaption() {
        ReelFiler.Shared s = filer.share(null, LINK, "Reel, 1 Jan");
        assertEquals(SAVED, s.outcome);
        assertEquals("Reel, 1 Jan", s.reel.name);
        assertTrue(s.reel.waiting());
        filer.captionRead(s.reel.id, "Snow in Shimla #shimla");
        Reel r = reels.byId(s.reel.id);
        assertEquals("Travel | Snow Shimla Trip | shimla", r.group + " | " + r.name + " | " + r.tags);
        assertFalse(r.waiting());
    }
    @Test public void sameReelIsSavedOnce() {
        filer.share(null, LINK, "x");
        assertEquals(ALREADY_SAVED, filer.share(null, "https://instagram.com/reels/DAbc_12-x", "x").outcome);
        assertEquals(1, reels.rows.size());
    }
    @Test public void otherTextIsRefused() { assertEquals(NOT_A_REEL, filer.share(null, "hello", "x").outcome); }
    @Test public void noCaptionKeepsTheFallbackName() {
        Reel r = filer.share(null, LINK, "Reel, 1 Jan").reel;
        filer.captionRead(r.id, "");
        assertEquals("Reel, 1 Jan", r.name);
        assertEquals("To sort", r.group);
        assertFalse(r.waiting());
    }
    @Test public void givesUpAfterThreeFailures() {
        Reel r = filer.share(null, LINK, "x").reel;
        for (int i = 0; i < 3; i++) { assertTrue(r.waiting()); filer.captionFailed(r.id); }
        assertFalse(r.waiting());
    }
    @Test public void aLateCaptionNeverReplacesTheUsersEdit() {
        Reel r = filer.share(null, LINK, "x").reel;
        r.name = "Mine"; r.group = "Food";
        filer.saveEdited(r, true, false);
        filer.captionRead(r.id, "Snow in Shimla");
        assertEquals("Mine", r.name);
        assertEquals("Food", r.group);
        filer.captionRead(99, "deleted meanwhile");
    }

    private static final class Memory implements ReelRepository {
        final Map<Long, Reel> rows = new LinkedHashMap<>();
        @Override public Reel byId(long id) { return rows.get(id); }
        @Override public Reel byUrl(String url) { for (Reel r : rows.values()) if (r.url.equals(url)) return r; return null; }
        @Override public List<Reel> waiting() { return new ArrayList<>(); }
        @Override public void save(Reel r) { if (r.id == 0) r.id = rows.size() + 1; rows.put(r.id, r); }
        @Override public void saveIfWaiting(Reel r) { save(r); }
        @Override public void saveAndLearn(Reel r, Set<String> words) { save(r); }
        @Override public Map<String, Map<String, Integer>> learned() { return new HashMap<>(); }
    }
}
