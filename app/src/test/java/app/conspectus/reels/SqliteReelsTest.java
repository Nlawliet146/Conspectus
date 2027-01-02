package app.conspectus.reels;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SqliteReelsTest {
    private SqliteReels store;

    @Before public void empty() {
        store = SqliteReels.get(RuntimeEnvironment.getApplication());
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        for (String g : store.allGroups()) store.deleteGroup(g);
    }
    private Reel reel(String code, String group, String word) {
        Reel r = new Reel();
        r.url = "https://www.instagram.com/reel/" + code + "/"; r.group = group; r.name = word;
        store.saveAndLearn(r, Collections.singleton(word));
        return r;
    }

    @Test public void aWholeTextPastedIntoSearchIsNoProblem() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 2000; i++) text.append("word").append(i).append(' ');
        assertTrue(store.find(null, text.toString()).isEmpty());
    }

    @Test public void searchFindsWhatTheAiFound() {
        ReelFiler filer = new ReelFiler(store);
        Reel r = filer.share(null, "https://www.instagram.com/reel/Dhaf1qstdEX/", "Reel").reel;
        filer.captionRead(r.id, "Cartoon Network", true);
        filer.analysed(r.id, new app.conspectus.ai.Analysis("Anime", "Doraemon vs Saitama", "fight mashup", "define aura", false), null);
        reel("other_1", "Food", "Momos");
        for (String typed : new String[]{"MASHUP", "mash", "saitama", "anime", "aura", "network", "fight doraemon"}) {
            assertEquals(typed, 1, store.find(null, typed).size());
            assertEquals(typed, r.id, store.find(null, typed).get(0).id);
        }
        assertTrue(store.find(null, "fight momos").isEmpty());
    }

    @Test public void olderLibrariesGetRoomForSummaries() {
        String v4 = "CREATE TABLE reels(id INTEGER PRIMARY KEY, url TEXT UNIQUE, video TEXT, picture TEXT, name TEXT NOT NULL, grp TEXT NOT NULL, note TEXT NOT NULL, tags TEXT NOT NULL, cover_text TEXT NOT NULL, doubtful INTEGER NOT NULL, tries INTEGER NOT NULL, saved_at INTEGER NOT NULL, ai_later INTEGER NOT NULL DEFAULT 0, edited_at INTEGER NOT NULL DEFAULT 0";
        for (int from : new int[]{4, 5}) try (android.database.sqlite.SQLiteDatabase db = android.database.sqlite.SQLiteDatabase.create(null)) {
            db.execSQL(v4 + (from == 5 ? ", code TEXT)" : ")"));
            for (String link : from == 5 ? new String[]{REEL} : new String[]{REEL, POST})
                db.execSQL("INSERT INTO reels(url,name,grp,note,tags,cover_text,doubtful,tries,saved_at) VALUES(?,'Momos','Food','','','',0,-1,5)", new Object[]{link});
            store.onUpgrade(db, from, 6);
            assertEquals("1 Momos", android.database.DatabaseUtils.stringForQuery(db, "SELECT count(*) || ' ' || name || summary FROM reels", null));
        }
    }
    @Test public void joiningKeepsTheSummary() {
        for (boolean onTheShared : new boolean[]{true, false}) {
            empty();
            Reel shared = entry(SHARED, "Hills", "First", "", "", 5, 50), found = entry(REEL, "Hills", "Second", "", "", 9, 60);
            store.save(shared); store.save(found);
            assertTrue(store.setSummary(onTheShared ? shared : found, "A snowy trip."));
            assertEquals("A snowy trip.", store.byId(store.linkFound(shared.id, REEL).id).summary);
        }
    }
    @Test public void theSummaryStaysWhenOnlyTheFormOfTheLinkChanges() {
        Reel r = entry(SHARED, "Hills", "First", "", "", 5, 0);
        store.save(r);
        store.setSummary(r, "A snowy trip.");
        r = store.linkFound(r.id, REEL);
        r.url = POST;
        store.save(r);
        assertEquals("A snowy trip.", store.byId(r.id).summary);
    }
    @Test public void aSummaryIsKeptUntilTheLinkChanges() {
        Reel r = reel("a", "Food", "Momos"); // still without a summary in memory, like an open screen
        store.setSummary(r, "Steamed dumplings in Delhi.");
        r.name = "Best momos";
        store.saveAndLearn(r, Collections.singleton("momos"));
        assertEquals("Steamed dumplings in Delhi.", store.byId(r.id).summary);
        assertEquals(1, store.find(null, "dumplings").size());
        r.url = "https://www.instagram.com/reel/b/";
        store.saveAndLearn(r, Collections.singleton("momos"));
        assertEquals("", store.byId(r.id).summary);
    }
    @Test public void aLateSummaryIsNotPutOnAnotherReel() {
        Reel asked = reel("a", "Food", "Momos"), now = store.byId(asked.id);
        now.url = "https://www.instagram.com/reel/b/";
        store.saveAndLearn(now, Collections.singleton("momos"));
        store.setSummary(asked, "Old reel.");
        assertEquals("", store.byId(asked.id).summary);
    }
    @Test public void restoringFillsInSummariesButReplacesNone() {
        Reel a = reel("a", "Food", "Momos"), b = reel("b", "Food", "Cake");
        store.setSummary(b, "Mine.");
        Saved s = new Saved();
        for (String code : new String[]{"a", "b", "c"}) {
            Reel r = new Reel();
            r.url = "https://www.instagram.com/reel/" + code + "/"; r.group = "Food"; r.name = "x"; r.summary = "From backup.";
            s.reels.add(r);
        }
        store.restore(s, new HashMap<>());
        assertEquals("From backup.", store.byId(a.id).summary);
        assertEquals("Mine.", store.byId(b.id).summary);
        assertEquals(3, store.find(null, "").size());
        assertEquals(2, store.find(null, "from backup").size());
    }

    @Test public void startsWithoutGroups() { assertTrue(store.groups().isEmpty()); }

    @Test public void renamingCarriesEverythingOver() {
        reel("a", "Travel", "snow");
        assertEquals("Trips", store.renameGroup("Travel", " trips "));
        assertEquals(Collections.singletonList("Trips"), store.allGroups());
        assertEquals(Collections.singletonMap("Trips", 1), store.learned().get("snow"));
        assertEquals("Trips", store.groupNames().fit("travel"));
        assertEquals("Wander", store.renameGroup("Trips", "Wander"));
        assertEquals("Wander", store.groupNames().fit("travel"));
        assertEquals("Travel", store.renameGroup("Wander", "Travel"));
        assertEquals("Travel", store.groupNames().fit("trips"));
        assertNull(store.renameGroup("Travel", " "));
        assertEquals("TRAVEL", store.renameGroup("Travel", "TRAVEL"));
        assertEquals(Collections.singletonList("TRAVEL"), store.allGroups());
    }
    @Test public void mergingAndDeleting() {
        reel("a", "Meme", "cat"); reel("b", "Funny", "cat");
        store.addGroup("Empty");
        assertEquals("Meme", store.renameGroup("Funny", "meme"));
        assertEquals(2, store.find("Meme", "").size());
        assertEquals(Collections.singletonMap("Meme", 2), store.learned().get("cat"));
        store.renameGroup("Empty", "Meme");
        assertEquals(Collections.singletonList("Meme"), store.allGroups());
        store.deleteGroup("Meme");
        assertTrue(store.allGroups().isEmpty());
        assertEquals(2, store.find("To sort", "").size());
        assertTrue(store.learned().isEmpty());
        assertEquals("Funny", store.groupNames().fit("funny"));
    }

    @Test public void theFirstVersionsLibraryUpgradesWhole() {
        java.io.File file = new java.io.File(store.getReadableDatabase().getPath()); // the store outlives one test's folders
        store.close();
        android.database.sqlite.SQLiteDatabase.deleteDatabase(file);
        try (android.database.sqlite.SQLiteDatabase old = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(file, null)) {
            old.execSQL("CREATE TABLE reels(id INTEGER PRIMARY KEY, url TEXT UNIQUE, video TEXT, picture TEXT, name TEXT NOT NULL, grp TEXT NOT NULL, note TEXT NOT NULL, tags TEXT NOT NULL, cover_text TEXT NOT NULL, doubtful INTEGER NOT NULL, tries INTEGER NOT NULL, saved_at INTEGER NOT NULL)");
            old.execSQL("CREATE TABLE learned(word TEXT NOT NULL, grp TEXT NOT NULL, votes INTEGER NOT NULL, PRIMARY KEY(word, grp))");
            old.execSQL("INSERT INTO reels VALUES(7, 'https://www.instagram.com/reel/DAbc12345/', NULL, NULL, 'Shimla Trip', 'Travel', 'note', 'snow', 'cover', 0, -1, 5)");
            old.execSQL("INSERT INTO learned VALUES('snow', 'Travel', 2)");
            old.setVersion(1);
        }
        Reel r = store.byId(7);
        assertEquals("Shimla Trip|Travel|note|snow|cover|5", String.join("|", r.name, r.group, r.note, r.tags, r.coverText, "" + r.savedAt));
        assertEquals(Collections.singletonMap("Travel", 2), store.learned().get("snow"));
        assertFalse(store.damaged());
        store.deleteGroup("Travel"); // forgets its words too
    }

    private static final String REEL = "https://www.instagram.com/reel/DAbc12345/", POST = "https://www.instagram.com/p/DAbc12345/", SHARED = "https://www.instagram.com/share/reel/BAtoken99/";

    private static Reel entry(String url, String group, String name, String tags, String note, long savedAt, long editedAt) {
        Reel r = new Reel();
        r.url = url; r.group = group; r.name = name; r.tags = tags; r.note = note; r.savedAt = savedAt; r.editedAt = editedAt;
        return r;
    }
    private static String all(Reel r) { return String.join("|", r.url, r.group, r.name, r.tags, r.note, "" + r.savedAt, "" + r.editedAt, r.video, r.picture); }
    private java.io.File touch(java.io.File f) { try { f.createNewFile(); } catch (java.io.IOException e) { throw new AssertionError(e); } return f; }

    @Test public void joiningTwoEntriesLosesNothing() {
        Reel old = entry(SHARED, "Hills", "My trip", "snow mine", "my own words", 5, 50);
        old.video = "v.mp4"; old.picture = "old.jpg"; store.save(old);
        Reel later = entry(REEL, "Travel", "Shimla Trip", "Snow shimla", "the caption", 9, 0);
        later.picture = "later.jpg"; store.save(later);
        java.io.File video = touch(store.videoFile("v.mp4")), kept = touch(store.pictureFile("old.jpg")), unused = touch(store.pictureFile("later.jpg"));
        assertTrue(store.linksDue());
        Reel left = store.linkFound(old.id, REEL);
        assertEquals(1, store.find(null, "").size());
        assertEquals(REEL + "|Hills|My trip|snow mine shimla|my own words|5|50|v.mp4|old.jpg", all(store.byId(left.id)));
        assertTrue(video.exists() && kept.exists());
        assertFalse(unused.exists());
    }
    @Test public void joiningDeletesNoVideo() {
        Reel a = entry(SHARED, "Hills", "First", "", "", 5, 50), b = entry(REEL, "Hills", "Second", "", "", 9, 60);
        a.video = "a.mp4"; b.video = "b.mp4";
        store.save(a); store.save(b);
        java.io.File one = touch(store.videoFile("a.mp4")), two = touch(store.videoFile("b.mp4"));
        assertEquals("b.mp4", store.linkFound(a.id, REEL).video);
        assertTrue(one.exists() && two.exists());
        assertEquals("a.mp4", store.byId(a.id).video);
        assertNull(store.byId(a.id).url);
        assertEquals("it still opens as itself", a.id, store.byIdOrJoined(a.id).id);
    }
    @Test public void entriesThatTookEachOtherInCanBothBeDeleted() {
        Reel a = entry(SHARED, "Hills", "First", "", "", 5, 50), b = entry(REEL, "Hills", "Second", "", "", 9, 60);
        a.video = "a.mp4"; b.video = "b.mp4";
        store.save(a); store.save(b);
        store.linkFound(a.id, REEL);
        a = store.byId(a.id);
        a.url = SHARED; a.editedAt = 70;
        store.save(a);
        assertEquals(a.id, store.linkFound(a.id, REEL).id);
        store.delete(a);
        store.delete(b);
        assertNull(store.byIdOrJoined(a.id));
        assertNull(store.byIdOrJoined(b.id));
    }
    @Test public void deletingAnEntryThatWasJoinedLeavesTheOtherWhole() {
        Reel a = entry(SHARED, "Hills", "First", "", "", 5, 0), b = entry(REEL, "Hills", "Second", "", "", 9, 60);
        a.video = "a.mp4";
        store.save(a); store.save(b);
        java.io.File video = touch(store.videoFile("a.mp4"));
        assertEquals("a.mp4", store.linkFound(a.id, REEL).video);
        store.delete(a); // from a screen that was open since before
        assertTrue(video.exists());
        assertEquals(b.id, store.byIdOrJoined(a.id).id);
    }
    @Test public void aNewReelNeverGetsTheIdOfADeletedOne() {
        Reel a = entry(REEL, "Food", "Momos", "", "", 5, 0), b = entry(SHARED, "Food", "Cake", "", "", 9, 0);
        store.save(a);
        store.delete(a);
        store.save(b);
        assertNotEquals(a.id, b.id);
        assertNull(store.byId(a.id));
    }
    @Test public void bothEditedKeepsBothNotesAndTheLastChoice() {
        Reel a = entry(SHARED, "Hills", "First", "one", "first note", 5, 50), b = entry(REEL, "To sort", "Second", "two", "second note", 9, 60);
        a.video = "a.mp4";
        store.save(a); store.save(b);
        Reel left = store.linkFound(a.id, REEL);
        assertEquals(REEL + "|Hills|Second|two one|second note\nfirst note|5|60|a.mp4|null", all(store.byId(left.id)));
    }
    @Test public void aNewShareOfAnEditedReelChangesNothing() {
        Reel mine = entry(REEL, "Hills", "My trip", "snow", "words", 5, 50);
        store.save(mine);
        Reel again = new ReelFiler(store).share(null, SHARED, "Reel").reel;
        assertEquals(2, store.find(null, "").size()); // nobody can know yet
        assertEquals(mine.id, store.linkFound(again.id, POST).id);
        assertEquals(REEL + "|Hills|My trip|snow|words|5|50|null|null", all(store.byId(mine.id)));
        assertNull(store.byId(again.id));
        assertNull("deleted meanwhile", store.linkFound(again.id, POST));
    }
    @Test public void aPostLinkAndAReelLinkAreOneReel() {
        ReelFiler filer = new ReelFiler(store);
        filer.share(null, POST, "Reel");
        assertEquals(ReelFiler.Outcome.ALREADY_SAVED, filer.share(null, REEL + "?igsh=1", "Reel").outcome);
        assertEquals(1, store.find(null, "").size());
    }
    @Test public void aBackupWithDoubleEntriesComesBackAsOne() {
        Saved s = new Saved();
        s.reels.add(entry(REEL, "Travel", "Shimla Trip", "shimla", "caption", 9, 0));
        s.reels.add(entry(POST, "Hills", "Mine", "snow", "mine", 5, 50));
        assertEquals(1, store.restore(s, new HashMap<>()));
        assertEquals(POST + "|Hills|Mine|snow shimla|mine|5|50|null|null", all(store.byUrl(REEL)));
        assertEquals(0, store.restore(s, new HashMap<>()));
        assertEquals(1, store.find(null, "").size());
    }

    @Test public void theUpgradeJoinsDoubleEntries() {
        java.io.File file = new java.io.File(store.getReadableDatabase().getPath()), unused = touch(store.pictureFile("gone.jpg")), kept = touch(store.pictureFile("kept.jpg"));
        store.close();
        android.database.sqlite.SQLiteDatabase.deleteDatabase(file);
        try (android.database.sqlite.SQLiteDatabase old = android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(file, null)) {
            old.execSQL("CREATE TABLE reels(id INTEGER PRIMARY KEY, url TEXT UNIQUE, video TEXT, picture TEXT, name TEXT NOT NULL, grp TEXT NOT NULL, note TEXT NOT NULL, tags TEXT NOT NULL, cover_text TEXT NOT NULL, doubtful INTEGER NOT NULL, tries INTEGER NOT NULL, saved_at INTEGER NOT NULL, ai_later INTEGER NOT NULL DEFAULT 0, edited_at INTEGER NOT NULL DEFAULT 0)");
            old.execSQL("CREATE TABLE learned(word TEXT NOT NULL, grp TEXT NOT NULL, votes INTEGER NOT NULL, PRIMARY KEY(word, grp))");
            old.execSQL("CREATE TABLE groups(name TEXT PRIMARY KEY COLLATE NOCASE)");
            old.execSQL("CREATE TABLE renamed(was TEXT PRIMARY KEY COLLATE NOCASE, now TEXT NOT NULL)");
            String into = "INSERT INTO reels VALUES(";
            old.execSQL(into + "1, '" + REEL + "', NULL, 'kept.jpg', 'Mine', 'Hills', 'my note', 'snow', '', 0, -1, 5, 0, 50)");
            old.execSQL(into + "2, '" + POST + "', 'v.mp4', 'gone.jpg', 'Shimla Trip', 'Travel', 'caption', 'shimla', 'cover', 0, -1, 9, 0, 0)");
            old.execSQL(into + "3, 'https://www.instagram.com/tv/DAbc12345/', NULL, NULL, 'Reel', 'To sort', '', '', '', 0, 0, 10, 0, 0)");
            old.execSQL(into + "4, NULL, 'own1.mp4', NULL, 'Film', 'Travel', '', '', '', 0, -1, 11, 0, 0)");
            old.execSQL(into + "5, NULL, 'own2.mp4', NULL, 'Film', 'Travel', '', '', '', 0, -1, 12, 0, 0)");
            old.execSQL(into + "6, '" + SHARED + "', NULL, NULL, 'Other', 'Travel', '', '', '', 0, -1, 13, 0, 0)");
            old.setVersion(4);
        }
        assertEquals(4, store.find(null, "").size());
        assertEquals(REEL + "|Hills|Mine|snow shimla|my note|5|50|v.mp4|kept.jpg", all(store.byId(1)));
        assertEquals("cover", store.byId(1).coverText);
        assertTrue(kept.exists());
        assertFalse(unused.exists());
        assertTrue("share links are still to be looked up", store.linksDue());
    }

    @Test public void twoThreadsThatFindTheSameDamageSetItAsideOnce() {
        android.content.Context app = RuntimeEnvironment.getApplication();
        android.database.sqlite.SQLiteDatabase damaged = store.getWritableDatabase();
        SqliteReels.setAside(app, damaged);
        reel("savedAfterwards", "Travel", "snow");
        SqliteReels.setAside(app, damaged); // the other thread comes late
        store.close();
        assertEquals("the new list stays", 1, store.find(null, "").size());
        store.deleteGroup("Travel");
        store.damageSettled();
    }
}
