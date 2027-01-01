package app.conspectus.reels;

import static app.conspectus.reels.ReelFiler.Outcome.*;
import static org.junit.Assert.*;

import app.conspectus.ai.Analysis;
import app.conspectus.sorting.GroupNames;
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
        filer.captionRead(s.reel.id, "Snow in Shimla #shimla", false);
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
        filer.captionRead(r.id, "", false);
        assertEquals("Reel, 1 Jan", r.name);
        assertEquals("To sort", r.group);
        assertFalse(r.waiting());
    }
    @Test public void givesUpAfterThreeFailures() {
        Reel r = filer.share(null, LINK, "x").reel;
        for (int i = 0; i < 3; i++) { assertTrue(r.waiting()); filer.lookupFailed(r.id); }
        assertFalse(r.waiting());
    }
    @Test public void aLateCaptionNeverReplacesTheUsersEdit() {
        Reel r = filer.share(null, LINK, "x").reel;
        r.name = "Mine"; r.group = "Food";
        filer.saveEdited(r, true, false);
        filer.captionRead(r.id, "Snow in Shimla", false);
        assertEquals("Mine", r.name);
        assertEquals("Food", r.group);
        filer.captionRead(99, "deleted meanwhile", false);
    }

    @Test public void theCoverCorrectsASpamCaption() {
        Reel r = filer.share(null, LINK, "Reel, 1 Jan").reel;
        filer.captionRead(r.id, "Japan makes electricity from footsteps", true);
        assertEquals("To sort | Reel, 1 Jan | true", r.group + " | " + r.name + " | " + r.check);
        assertTrue(r.waiting());
        assertTrue(filer.coverRead(r.id, "Paneer recipe", Collections.emptyList(), "a.jpg", false));
        assertEquals("Food | Paneer Recipe | true | a.jpg", r.group + " | " + r.name + " | " + r.check + " | " + r.picture);
        assertFalse(r.waiting());
        filer.saveEdited(r, false, false);
        assertFalse(r.check);
    }
    @Test public void aFailedCoverKeepsTheNameFromTheCaption() {
        Reel r = filer.share(null, LINK, "x").reel;
        filer.captionRead(r.id, "Snow in Shimla", true);
        for (int i = 0; i < 3; i++) filer.lookupFailed(r.id);
        assertEquals("Snow Shimla Trip", r.name);
        assertFalse(r.waiting());
        assertFalse(filer.coverRead(r.id, "late", Collections.emptyList(), "a.jpg", false));
    }

    @Test public void aSecondLookWithoutTheCoverKeepsTheFirst() {
        Reel r = filer.share(null, "https://www.instagram.com/reel/DAbc12345/", "Reel").reel;
        filer.coverRead(r.id, "Paneer recipe", Collections.emptyList(), "a.jpg", true);
        Reel again = reels.byId(r.id);
        again.wantCaption();
        reels.save(again);
        filer.coverRead(r.id, "", Collections.emptyList(), null, false);
        assertEquals("Paneer recipe", reels.byId(r.id).coverText);
        assertEquals("a.jpg", reels.byId(r.id).picture);
    }
    @Test public void onlyDoubtfulReelsGoToTheAiAfterItsLimit() {
        Reel clear = filer.share(null, LINK, "x").reel;
        filer.captionRead(clear.id, "Snow in Shimla", true);
        filer.coverRead(clear.id, "", Collections.emptyList(), null, true);
        assertFalse(clear.askAiLater);
        Reel vague = filer.share(null, "https://www.instagram.com/reel/other_1/", "x").reel;
        filer.captionRead(vague.id, "wow", true);
        filer.coverRead(vague.id, "", Collections.emptyList(), null, true);
        assertTrue(vague.askAiLater);
        filer.saveEdited(vague, false, false);
        assertFalse(vague.askAiLater);
    }
    @Test public void groupsAppearOnlyWhenAReelIsDone() {
        Reel r = filer.share(null, LINK, "x").reel;
        filer.captionRead(r.id, "Snow in Shimla", true);
        assertEquals("To sort", r.group); // the AI may still say something else
        filer.analysed(r.id, new Analysis("meme", "Snow Fail", "", "", false), null);
        assertEquals("Meme", r.group);
        Reel next = filer.share(null, "https://www.instagram.com/reel/other_1/", "x").reel;
        filer.captionRead(next.id, "hi", true);
        filer.analysed(next.id, new Analysis("Funny memes", "Other Fail", "", "", false), null);
        assertEquals("Meme", next.group);
    }
    @Test public void theUsersAiDecidesWhenItAnswers() {
        Reel r = filer.share(null, LINK, "x").reel;
        filer.captionRead(r.id, "Japan makes electricity from footsteps", true);
        assertTrue(filer.analysed(r.id, new Analysis("Food", "Maggi In Snow", "maggi snow", "", false), "a.jpg"));
        assertEquals("Food | Maggi In Snow | maggi snow | false", r.group + " | " + r.name + " | " + r.tags + " | " + r.check);
        assertFalse(r.waiting());
        assertFalse(filer.analysed(r.id, new Analysis("Tech", "Late", "", "", false), null));
    }

    private static final class Memory implements ReelRepository {
        final Map<Long, Reel> rows = new LinkedHashMap<>();
        @Override public GroupNames groupNames() {
            Set<String> all = new LinkedHashSet<>();
            for (Reel r : rows.values()) all.add(r.group);
            return new GroupNames(new ArrayList<>(all), new HashMap<>());
        }
        @Override public Reel byId(long id) { return rows.get(id); }
        @Override public Reel saveIfNew(Reel n) { for (Reel r : rows.values()) if (r.url.equals(n.url)) return r; save(n); return null; }
        @Override public List<Reel> waiting() { return new ArrayList<>(); }
        @Override public void save(Reel r) { if (r.id == 0) r.id = rows.size() + 1; rows.put(r.id, r); }
        @Override public boolean saveIfWaiting(Reel r) { save(r); return true; }
        @Override public void saveAndLearn(Reel r, Set<String> words) { save(r); }
        @Override public Map<String, Map<String, Integer>> learned() { return new HashMap<>(); }
    }
}
