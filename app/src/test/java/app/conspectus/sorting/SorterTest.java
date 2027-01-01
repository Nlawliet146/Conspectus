package app.conspectus.sorting;

import static org.junit.Assert.*;

import java.util.*;
import org.junit.Test;

public class SorterTest {
    private static void sorts(String text, String group, String name) {
        Sorter.Guess g = Sorter.guess(text, null, GroupNames.NONE);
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
        assertTrue(Sorter.guess("day one of our long awaited plan finally reaching snowy quiet manali", null, GroupNames.NONE).name.contains("Manali"));
    }
    @Test public void captionsGetNameGroupAndTags() {
        Sorter.Guess g = Sorter.guess("POV: you finally escaped to the mountains and Shimla in December hits different 🏔️ Save this itinerary for later! #shimladiaries #himachal #travel #reels", null, GroupNames.NONE);
        assertEquals("Travel | Shimla Himachal Mountains Itinerary", g.group + " | " + g.name);
        assertEquals("shimla himachal mountains itinerary shimladiaries travel", g.tags);
        g = Sorter.guess("The softest paneer you will ever make at home 😍 Full recipe below, save it for dinner tonight. Ingredients: 200g paneer, curd, spices #paneerrecipe #indianfood", null, GroupNames.NONE);
        assertEquals("Food | Paneer Recipe Dinner", g.group + " | " + g.name);
        g = Sorter.guess("wait for it 😂😂", null, GroupNames.NONE);
        assertEquals("To sort | ", g.group + " | " + g.name);
        assertEquals("shimla snow", Sorter.cleanTags("#Shimla, snow  #shimla"));
    }
    @Test public void learnsFromCorrections() {
        Map<String, Map<String, Integer>> l = new HashMap<>();
        l.put("zumba", Collections.singletonMap("Evening class", 1));
        assertEquals("Evening class", Sorter.guess("zumba steps", l, GroupNames.NONE).group);
        l.put("momos", Collections.singletonMap("Street food", 1));
        assertEquals("Food", Sorter.guess("momos stall", l, GroupNames.NONE).group);
        l.put("momos", Collections.singletonMap("Street food", 2));
        assertEquals("Street food", Sorter.guess("momos stall", l, GroupNames.NONE).group);
    }
    @Test public void captionTextBeatsStuffedHashtags() {
        assertEquals("Food", Sorter.guess("Butter chicken recipe #travel #trip #beach #mountains", null, GroupNames.NONE).group);
        assertEquals("Travel", Sorter.guess("The best memories 📍 Atal Tunnel, Himachal Pradesh. A traffic jam became a dance party", null, GroupNames.NONE).group);
    }
}
