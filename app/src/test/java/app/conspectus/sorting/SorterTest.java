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
        sorts("हिमाचल की यात्रा", "Travel", "हिमाचल की यात्रा");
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
    private static void group(String expected, String text) { assertEquals(text, expected, Sorter.guess(text, null, GroupNames.NONE).group); }
    @Test public void emotionalReelsHaveTheirOwnGroups() {
        group("Relationships", "How to get over a breakup in 5 steps");
        group("Relationships", "Khud se pyaar karna seekho");
        group("Health", "It's okay to not be okay #mentalhealth #anxiety");
        group("Relationships", "Feeling lonely in a new city? How I made friends after moving to Bangalore");
    }
    @Test public void lookingBackAtAYearGoesByItsSubject() {
        sorts("2026 in one minute", "Life", "2026 Minute");
        group("Life", "Thank you all #2026recap");
        group("Movies", "2026 recap: the best movies");
        group("Sports", "2026 rewind, every cricket final");
        group("To sort", "Inception ending explained, full story recap");
        assertTrue(Sorter.guess("12 months, 12 trips. Goa, Manali, Bali, Spiti and more, which was your favourite in 2026?", null, GroupNames.NONE).name.contains("2026"));
    }
    @Test public void everydayPhrasesDoNotMislead() {
        group("To sort", "Running late again");
        group("To sort", "Of course I said yes");
        group("To sort", "Stay strong, your time will come");
        group("To sort", "DM for credit or removal");
        group("News", "Petrol price hike");
        group("Food", "Crispy puri that stays puffed");
        group("Parenting", "Sweet dreams. Bedtime routine for a 6 month old baby");
        group("Fitness", "Running plan for a marathon");
    }
    @Test public void fancyLettersAreReadAsPlainOnes() {
        sorts("\uD835\uDCE2\uD835\uDCF1\uD835\uDCF2\uD835\uDCF6\uD835\uDCF5\uD835\uDCEA in december", "Travel", "Shimla December Trip");
        sorts("\uFF27\uFF4F\uFF41 beach", "Travel", "Goa Beach");
    }
    @Test public void captionTextBeatsStuffedHashtags() {
        assertEquals("Food", Sorter.guess("Butter chicken recipe #travel #trip #beach #mountains", null, GroupNames.NONE).group);
        assertEquals("Travel", Sorter.guess("The best memories 📍 Atal Tunnel, Himachal Pradesh. A traffic jam became a dance party", null, GroupNames.NONE).group);
    }
}
