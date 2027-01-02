package app.conspectus.sorting;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class GroupNamesTest {
    @Test public void aLongNameIsNotCutInsideALetter() {
        String letter = "\uD835\uDCE2", almostFull = new String(new char[GroupNames.MAX_LENGTH - 1]).replace('\0', 'a');
        assertEquals(GroupNames.MAX_LENGTH - 1, GroupNames.tidy(almostFull + letter).length());
    }
    private static GroupNames with(String... existing) { return new GroupNames(Arrays.asList(existing), Collections.emptyMap()); }

    @Test public void theSameThingGetsOneGroup() {
        GroupNames n = with("Meme", "Movies", "Food", "Home");
        for (String s : new String[]{"meme", "Memes", "MEMES!", "Funny memes"}) assertEquals("Meme", n.fit(s));
        assertEquals("Movies", n.fit("movie"));
        assertEquals("Food", n.fit("Street food"));
        assertEquals("Home workout", n.fit("home workout"));
    }
    @Test public void aNewThingGetsATidyNewGroup() {
        assertEquals("Anime", GroupNames.NONE.fit(" anime\n"));
        assertEquals("To sort", GroupNames.NONE.fit("to sort"));
        assertEquals("To sort", GroupNames.NONE.fit("🔥"));
        assertEquals("A b script", GroupNames.NONE.fit("<a b>\u0000 script"));
        assertEquals(30, GroupNames.NONE.fit(String.join("", Collections.nCopies(50, "x"))).length());
    }
    @Test public void aRenamedGroupKeepsItsReelsComing() {
        GroupNames n = new GroupNames(Arrays.asList("Wanderlust"), Collections.singletonMap("Travel", "Wanderlust"));
        assertEquals("Wanderlust", n.fit("travel"));
        assertEquals("Wanderlust", Sorter.guess("Snow in Shimla trip", null, n).group);
        Map<String, Map<String, Integer>> learned = Collections.singletonMap("shimla", Collections.singletonMap("Wanderlust", 1));
        assertEquals("Wanderlust", Sorter.guess("Shimla", learned, n).group);
    }
    @Test public void thePhoneMakesGroupsToo() {
        assertEquals("Meme", Sorter.guess("when the meme hits at 3am", null, GroupNames.NONE).group);
        assertEquals("Anime", Sorter.guess("Top 5 anime to binge: Naruto, One Piece", null, GroupNames.NONE).group);
        assertEquals("Anime", Sorter.guess("新年アニメエディット", null, GroupNames.NONE).group);
        assertEquals("Fashion", Sorter.guess("winter outfit ideas", null, with("Fashion")).group);
    }
    @Test public void aGroupsOwnNameCounts() {
        assertEquals("Pottery", Sorter.guess("my first pottery class", null, with("Pottery")).group);
        assertEquals("Street food", Sorter.guess("best street food in Delhi", null, with("Street food")).group);
        assertEquals("To sort", Sorter.guess("my first pottery", null, GroupNames.NONE).group);
    }
}
