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
        for (Reel r : store.find(null, "")) store.delete(r);
        for (String g : store.allGroups()) store.deleteGroup(g);
    }
    private Reel reel(String code, String group, String word) {
        Reel r = new Reel();
        r.url = "https://www.instagram.com/reel/" + code + "/"; r.group = group; r.name = word;
        store.saveAndLearn(r, Collections.singleton(word));
        return r;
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
}
