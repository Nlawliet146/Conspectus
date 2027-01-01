package app.conspectus.sorting;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Spots captions that often have nothing to do with the video: copied "amazing fact" texts and piles of hashtags.
 * It only raises a doubt. It never decides what the reel is about.
 */
final class SpamCheck {
    private static final int MANY_HASHTAGS = 15, LONG_CAPTION_WORDS = 40, FACT_SIGNS = 2;
    private static final Pattern HASHTAG = Pattern.compile("#[\\p{L}\\p{M}\\p{N}_]+");
    private static final Pattern FACT = Pattern.compile("\\b(did you know|scientists?|researchers?|according to|engineers?|invented|developed|generates?|electricity|kilowatt|technology|innovation"
        + "|in (?:japan|china|dubai|germany|russia)|(?:japan|china|dubai|germany|russia) (?:has|is|makes?|built|uses?|turns?)|billion|percent|world'?s (?:first|largest|smallest)|ancient|nasa|psychology says|studies show)\\b");

    private SpamCheck() {}

    static boolean suspicious(String caption) {
        Matcher tags = HASHTAG.matcher(caption);
        int count = 0;
        while (tags.find()) count++;
        if (count >= MANY_HASHTAGS) return true;

        String said = HASHTAG.matcher(caption).replaceAll(" ").toLowerCase(Locale.ROOT).replace('\u2019', '\'');
        java.util.Set<String> signs = new java.util.HashSet<>();
        Matcher f = FACT.matcher(said);
        while (f.find()) signs.add(f.group());
        // Someone may really be telling a short fact, so a long one needs fewer signs.
        return signs.size() >= (said.trim().split("\\s+").length >= LONG_CAPTION_WORDS ? FACT_SIGNS : FACT_SIGNS + 1)
            || said.matches("(?s).*\\b(japan|china|dubai|germany|russia)\\b.*\\b(electricity|technology|engineers?|scientists?)\\b.*");
    }
}
