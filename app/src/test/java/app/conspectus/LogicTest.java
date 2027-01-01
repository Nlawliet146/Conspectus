package app.conspectus;

import static org.junit.Assert.*;
import java.util.*;
import org.junit.Test;

public class LogicTest {
    private static void sorts(String text, String group, String name) {
        Sorter.Guess g = Sorter.guess(text, null);
        assertEquals(text, group + " | " + name, g.group + " | " + g.name);
    }
    @Test public void namesAndGroups() {
        sorts("someone going to shimla", "Travel", "Shimla Trip");
        sorts("Going to Shimla with friends in winter", "Travel", "Shimla Winter Trip");
        sorts("SHIMLA road trip itinerary 😍 #shimla #viral #reels @some.user", "Travel", "Shimla Roadtrip Itinerary");
        sorts("best momos in delhi", "Food", "Best Momos Delhi");
        sorts("10 min abs workout", "Fitness", "10 Min Abs Workout");
        sorts("how to invest in SIP", "Money", "Invest SIP");
        sorts("don't buy this phone", "Tech", "Dont Buy Phone");
        sorts("", "To sort", "");
        sorts("😍😍", "To sort", "");
        sorts("qwerty thing", "To sort", "Qwerty Thing");
        sorts("हिमाचल की यात्रा", "To sort", "हिमाचल की यात्रा");
        assertTrue(Sorter.guess("day one of our long awaited plan finally reaching snowy quiet manali", null).name.contains("Manali"));
    }
    @Test public void learnsFromCorrections() {
        Map<String, Map<String, Integer>> l = new HashMap<>();
        l.put("momos", Collections.singletonMap("Street food", 1));
        assertEquals("Street food", Sorter.guess("momos stall", l).group);
    }
    @Test public void links() {
        String r = "https://www.instagram.com/reel/DAbc_12-x/";
        assertEquals(r, ReelLink.find("https://www.instagram.com/reel/DAbc_12-x/?igsh=MzRlODBiNWFlZA=="));
        assertEquals(r, ReelLink.find("Look at this instagram.com/reels/DAbc_12-x now"));
        assertEquals(r, ReelLink.find("https://instagram.com/some.user/reel/DAbc_12-x"));
        assertEquals("https://www.instagram.com/p/DAbc_12-x/", ReelLink.find("https://www.instagram.com/p/DAbc_12-x/"));
        assertEquals("https://www.instagram.com/share/BAtoken99/", ReelLink.find("https://www.instagram.com/share/BAtoken99"));
        assertEquals("https://www.instagram.com/share/reel/BAtoken99/", ReelLink.find("https://www.instagram.com/share/reel/BAtoken99/?x=1"));
        for (String bad : new String[]{null, "", "hello", "https://youtube.com/shorts/abcdefg", "https://www.instagram.com/some.user/",
            "https://notinstagram.com/reel/DAbc_12-x", "https://evil.com/instagram.com/reel/DAbc_12-x", "https://www.instagram.com/reels/audio/123456789/"})
            assertNull(bad, ReelLink.find(bad));
        assertEquals("Shimla in snow", ReelLink.textWithoutLinks("Shimla in snow https://www.instagram.com/reel/DAbc/?igsh=1"));
    }
}
