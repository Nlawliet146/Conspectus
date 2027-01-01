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
