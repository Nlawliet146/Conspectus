package app.conspectus.sorting;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Picks a group and a short name from a few words, on the phone, with word lists. */
public final class Sorter {
    private static final int MAX_NAME_WORDS = 5, MAX_HEADLINE_WORDS = 6, MAX_OPENING_WORDS = 6, MIN_KNOWN_START = 6, MAX_TAGS = 6, CAPTION_WORDS = 12, CAPTION_NAME_WORDS = 4;
    private static final int HASHTAG_SCORE = 1, PLACE_SCORE = 2, GROUP_WORD_SCORE = 3, OWN_NAME_SCORE = 4, LEARNED_SCORE = 4, RELEARNED_SCORE = 2, MAX_LEARNED_VOTES = 3;
    /** People mark where a reel was filmed with this emoji. */
    private static final String PIN = "\uD83D\uDCCD";
    private static final Pattern HASHTAG = Pattern.compile("#([\\p{L}\\p{M}\\p{N}_]+)");
    private static final Pattern LINK = Pattern.compile("https?://\\S+"), ACCOUNT = Pattern.compile("@[\\w.]+"), APOSTROPHE = Pattern.compile("(?<=\\p{L})['\u2019](?=\\p{L})"),
        SRI_LANKA = Pattern.compile("\\bsri lanka\\b"), ROAD_TRIP = Pattern.compile("\\broad trip\\b"), BETWEEN_WORDS = Pattern.compile("[^\\p{L}\\p{M}\\p{N}]+");
    /** Everyday phrases whose words would point to a topic that they have nothing to do with. */
    private static final Pattern PHRASE = Pattern.compile("\\b(?:running late|run your own race|of course|sweet dreams|(?:price|prices|fee|fees) (?:hike|hiked)|(?:for|dm) credits?)\\b");
    /** Someone's own year: "2026 recap", "2026 in one minute". */
    private static final Pattern YEAR_BACK = Pattern.compile("20\\d\\d ?(?:in )?(?:recap|rewind|dump|one minute|review)\\b|\\byear in review\\b|\\bphoto dump\\b"), YEAR = Pattern.compile("20\\d\\d");
    /** Captions in "fancy fonts" use signs made for mathematics, and full-width letters, which no word list or search would know. */
    private static final Pattern STYLED = Pattern.compile("[\\x{1D400}-\\x{1D7FF}\\uFF01-\\uFF5E]+");
    private static final int MIN_PLACE_START = 5, LONGEST_PLACE = longest(Groups.PLACES), LONGEST_WORD = longest(Groups.WORD_GROUP.keySet());
    private Sorter() {}

    private static int longest(Collection<String> words) { int n = 0; for (String w : words) n = Math.max(n, w.length()); return n; }

    public static final class Guess {
        public final String group, name, tags;
        Guess(String group, String name, String tags) { this.group = group; this.name = name; this.tags = tags; }
        boolean sorted() { return !group.equals(Groups.UNSORTED); }
    }

    /** @param learned word -> (group -> times the user filed that word there) */
    public static Guess guess(String styled, Map<String, Map<String, Integer>> learned, GroupNames groups) {
        String text = plainLetters(styled);
        List<String> words = words(text);
        Map<String, Integer> score = new HashMap<String, Integer>();
        boolean place = false, personal = YEAR_BACK.matcher(text.toLowerCase(Locale.ROOT)).find();
        // Hashtags are often stuffed with popular words, so what the caption says counts for more.
        Set<String> spoken = new HashSet<String>(topicWords(HASHTAG.matcher(text).replaceAll(" ")));
        for (String w : new HashSet<String>(topicWords(text))) {
            boolean heard = spoken.contains(w);
            if (Groups.PLACES.contains(w)) { place = true; add(score, "Travel", heard ? PLACE_SCORE : HASHTAG_SCORE); }
            String g = Groups.WORD_GROUP.get(w);
            if (Groups.PERSONAL.equals(g)) personal = true;
            else if (g != null) add(score, g, heard ? GROUP_WORD_SCORE : HASHTAG_SCORE);
            // One moved reel must not turn every "dance" reel into travel, so known words take two corrections.
            Map<String, Integer> votes = learned == null ? null : learned.get(w);
            if (votes != null) for (Map.Entry<String, Integer> v : votes.entrySet())
                add(score, known(v.getKey(), groups), (g == null ? LEARNED_SCORE : RELEARNED_SCORE) * Math.min(MAX_LEARNED_VOTES, v.getValue()));
        }
        if (place && text.contains(PIN)) add(score, "Travel", PLACE_SCORE);
        // A group the phone has no word list for is still found when its name is mentioned.
        Set<String> all = keys(words), said = keys(spoken);
        for (String g : groups.own()) {
            Set<String> name = keys(words(g));
            if (!name.isEmpty() && all.containsAll(name)) add(score, g, said.containsAll(name) ? OWN_NAME_SCORE : HASHTAG_SCORE);
        }
        String best = Groups.UNSORTED;
        int top = 0;
        // Sorted so that a tie always gives the same answer.
        List<String> names = new ArrayList<String>(score.keySet());
        Collections.sort(names);
        for (String g : names) if (score.get(g) > top) { top = score.get(g); best = g; }
        if (top == 0 && personal) best = Groups.PERSONAL;
        List<String> signals = signals(words, best);
        // A caption is long and chatty, so name it by its key words, not by how it starts.
        boolean caption = words.size() > CAPTION_WORDS && signals.size() >= 2;
        String headline = headline(text);
        String name = !headline.isEmpty() ? headline : caption ? title(captionName(words, signals)) : name(words, best, place);
        return new Guess(best.equals(Groups.UNSORTED) ? best : groups.ofTopic(best), name, tags(text, signals));
    }

    /** A year is what sets one look back apart from the next, so it is never left out. */
    private static List<String> captionName(List<String> words, List<String> signals) {
        List<String> out = new ArrayList<String>(signals.subList(0, Math.min(CAPTION_NAME_WORDS, signals.size())));
        for (String w : words) if (YEAR.matcher(w).matches()) { out.add(0, w); break; }
        return out;
    }

    /** Words learned for "Fashion" count together with the phone's own words for Style. */
    private static String known(String group, GroupNames groups) { String topic = groups.topicOf(group); return topic != null ? topic : group; }

    private static Set<String> keys(Collection<String> words) {
        Set<String> out = new HashSet<String>();
        for (String w : words) out.add(GroupNames.key(w));
        return out;
    }

    /** The first line of a longer caption, when the writer made it short enough to be a title. Empty otherwise. */
    private static String headline(String text) {
        String[] lines = text == null ? new String[0] : text.trim().split("\\R+", 2);
        if (lines.length < 2 || lines[0].indexOf('#') >= 0) return "";
        List<String> words = words(lines[0]);
        int telling = 0;
        for (String w : words) if (!Groups.FILLER.contains(w)) telling++;
        return telling >= 2 && words.size() <= MAX_HEADLINE_WORDS ? title(words) : "";
    }

    /** The opening of the words on a meme, as written: "POV: you tell your home boys that ..." gives "You tell your home boys". */
    static String opening(String text) {
        // The cover reader sometimes takes a round letter for a digit of another script.
        String said = text.replaceAll("(?<=[A-Za-z])[\\p{Nd}&&[^0-9]](?=[A-Za-z])", "").replaceAll("(?<=[a-z]{3})(?=[0-9])", " ").replaceAll("\\s+", " ").trim().replaceFirst("(?i)^\\W*pov\\W*", "");
        List<String> kept = new ArrayList<String>(Arrays.asList(said.split(" ")));
        if (kept.size() > MAX_OPENING_WORDS) kept = kept.subList(0, MAX_OPENING_WORDS);
        while (kept.size() > 2 && Groups.FILLER.contains(kept.get(kept.size() - 1).toLowerCase(Locale.ROOT))) kept.remove(kept.size() - 1);
        String out = String.join(" ", kept).replaceAll("[\\s.,:;!?\"]+$", "");
        return out.isEmpty() ? "" : out.substring(0, 1).toUpperCase(Locale.ROOT) + out.substring(1);
    }

    /** Places first, then words that belong to the group, in the order they appear. */
    private static List<String> signals(List<String> words, String group) {
        Set<String> places = new LinkedHashSet<String>(), others = new LinkedHashSet<String>();
        for (String w : words) {
            if (Groups.PLACES.contains(w)) places.add(w);
            else if (group.equals(Groups.WORD_GROUP.get(w)) && !Groups.GENERIC.contains(w)) others.add(w);
        }
        List<String> out = new ArrayList<String>(places);
        if (out.size() > 2) out = new ArrayList<String>(out.subList(0, 2));
        for (String w : others) {
            // "recipe" and "recipes" say the same thing.
            boolean same = false;
            for (String o : out) if (w.equals(o + "s") || o.equals(w + "s")) same = true;
            if (!same) out.add(w);
        }
        return out;
    }

    private static String tags(String text, List<String> signals) {
        Set<String> out = new LinkedHashSet<String>(signals);
        if (text != null) {
            Matcher m = HASHTAG.matcher(text.toLowerCase(Locale.ROOT));
            while (m.find()) if (!Groups.FILLER.contains(m.group(1)) && m.group(1).length() > 1) out.add(m.group(1));
        }
        List<String> l = new ArrayList<String>(out);
        return String.join(" ", l.subList(0, Math.min(MAX_TAGS, l.size())));
    }

    /** What the user typed in the tags box, as plain words: "#Shimla, snow" gives "shimla snow". */
    public static String cleanTags(String typed) {
        Set<String> out = new LinkedHashSet<String>();
        for (String t : typed.toLowerCase(Locale.ROOT).split("[\\s,#]+")) if (!t.isEmpty()) out.add(t);
        return String.join(" ", out);
    }

    private static String name(List<String> words, String group, boolean place) {
        List<String> kept = new ArrayList<String>();
        boolean tripWord = false;
        int limit = MAX_NAME_WORDS;
        for (String w : words) {
            if (Groups.FILLER.contains(w) || kept.contains(w)) continue;
            if (kept.size() < limit) {
                kept.add(w);
                if (Groups.TRIP_WORDS.contains(w)) tripWord = true;
            } else if (Groups.PLACES.contains(w)) {
                // A place is what people search for, so never cut it off a long caption.
                boolean has = false;
                for (String k : kept) if (Groups.PLACES.contains(k)) has = true;
                if (!has) { kept.add(0, w); kept.remove(kept.size() - 1); }
            }
        }
        if (kept.isEmpty()) return "";
        if (place && group.equals("Travel") && !tripWord && kept.size() < limit) kept.add("trip");
        return title(kept);
    }

    private static String title(List<String> kept) {
        StringBuilder out = new StringBuilder();
        for (String w : kept) {
            if (out.length() > 0) out.append(' ');
            int first = w.codePointAt(0), n = Character.charCount(first);
            if (w.equals("ai") || w.equals("diy") || w.equals("sip") || w.equals("upsc") || w.equals("jee") || w.equals("neet") || w.equals("dj") || w.equals("pc"))
                out.append(w.toUpperCase(Locale.ROOT));
            else out.appendCodePoint(Character.toTitleCase(first)).append(w.substring(n));
        }
        return out.toString();
    }

    /** The same without the phrases that mislead about the topic. They may still be in the name. */
    private static List<String> topicWords(String text) { return words(PHRASE.matcher(text.toLowerCase(Locale.ROOT)).replaceAll(" ")); }

    private static String plainLetters(String text) {
        if (text == null) return "";
        Matcher m = STYLED.matcher(text);
        StringBuffer out = new StringBuffer();
        while (m.find()) m.appendReplacement(out, Matcher.quoteReplacement(Normalizer.normalize(m.group(), Normalizer.Form.NFKC)));
        return m.appendTail(out).toString();
    }

    /** Lower-case words; hashtags keep their text, links and emoji go. */
    static List<String> words(String text) {
        List<String> out = new ArrayList<String>();
        if (text == null) return out;
        String clean = ACCOUNT.matcher(LINK.matcher(splitHashtags(text)).replaceAll(" ")).replaceAll(" ").toLowerCase(Locale.ROOT);
        clean = APOSTROPHE.matcher(clean).replaceAll("").replace("アニメ", " アニメ ").replace("漫画", " 漫画 "); // Japanese has no spaces
        clean = ROAD_TRIP.matcher(SRI_LANKA.matcher(clean).replaceAll("srilanka")).replaceAll("roadtrip");
        for (String w : BETWEEN_WORDS.split(clean)) if (!w.isEmpty()) out.add(placeAtStart(w));
        return out;
    }

    /** Hashtags run words together: "shimladiaries" is still about Shimla. */
    private static String placeAtStart(String word) {
        for (int n = Math.min(LONGEST_PLACE, word.length() - 1); n >= MIN_PLACE_START; n--) {
            String start = word.substring(0, n);
            if (Groups.PLACES.contains(start) && !start.equals("india")) return start;
        }
        return word;
    }

    /** "#avengersdoomsday" says avengers. Only for hashtags, because "trainer" is no train. */
    private static String splitHashtags(String text) {
        Matcher m = HASHTAG.matcher(text);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(out, Matcher.quoteReplacement("#" + knownStart(m.group(1))));
        }
        return m.appendTail(out).toString();
    }

    /** The longest known word that the hashtag starts with, or the hashtag as it is. */
    private static String knownStart(String hashtag) {
        String tag = hashtag.toLowerCase(Locale.ROOT);
        if (Groups.WORD_GROUP.containsKey(tag)) return hashtag;
        for (int n = Math.min(LONGEST_WORD, tag.length() - 1); n >= MIN_KNOWN_START; n--) {
            String start = tag.substring(0, n);
            if (Groups.WORD_GROUP.containsKey(start)) return start;
        }
        return hashtag;
    }

    /** Words worth remembering when the user corrects the group. */
    public static Set<String> learnable(String text) {
        Set<String> s = new HashSet<String>();
        for (String w : words(text)) if (w.length() > 2 && !Groups.FILLER.contains(w)) s.add(w);
        return s;
    }

    private static void add(Map<String, Integer> m, String k, int v) { Integer o = m.get(k); m.put(k, (o == null ? 0 : o) + v); }
}
