package app.conspectus.ui;

import static org.junit.Assert.*;

import org.junit.Test;

public class LettersTest {
    private static String letter(String name) { return Letters.label(Letters.of(name)); }

    @Test public void aNameGoesUnderItsFirstLetter() {
        assertEquals("S", letter("shimla trip"));
        assertEquals("E", letter("Élan vital"));
        assertEquals("M", letter("\uD83C\uDFD4\uFE0F \"Manali\""));
        assertEquals("F", letter("\uFF26ood")); // full width
        assertEquals("S", letter("\uD835\uDCE2now")); // mathematical script
    }

    @Test public void everythingElseGoesLast() {
        for (String name : new String[]{"10 tips", "दिल्ली", "新年", "\uD83D\uDD25", "...", ""}) assertEquals(name, "#", letter(name));
        assertEquals(Letters.COUNT - 1, Letters.OTHER);
    }
}
