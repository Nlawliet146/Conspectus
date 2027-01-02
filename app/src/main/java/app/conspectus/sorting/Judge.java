package app.conspectus.sorting;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Compares what the caption says with what the cover shows. In doubt it says so instead of picking a random group. */
public final class Judge {
    /** How the words on a meme usually start. Other reels use them too, so it only counts when the cover names no topic. */
    private static final Pattern MEME = Pattern.compile("^\\W*(pov\\b|((me|my face|that moment|that feeling) )?when\\b|nobody\\b|no one\\s*:|me (after|trying|waiting|pretending)\\b|how it feels\\b)", Pattern.CASE_INSENSITIVE);
    private Judge() {}

    /** @param things rough things seen on the cover, e.g. "Beach" */
    public static Verdict decide(String caption, String coverText, List<String> things, Map<String, Map<String, Integer>> learned, GroupNames groups) {
        Sorter.Guess said = Sorter.guess(caption, learned, groups);
        Sorter.Guess written = Sorter.guess(coverText, learned, groups);
        String topic = Groups.ofThings(things), seen = topic == null ? null : groups.ofTopic(topic);
        boolean spam = SpamCheck.suspicious(caption), meme = MEME.matcher(coverText).find();

        // "2026 in review" on the cover does not contradict a caption that says what the review is about.
        boolean onlyLooksBack = said.sorted() && written.group.equals(groups.ofTopic(Groups.PERSONAL));
        if (written.sorted() && !onlyLooksBack) {
            // Only the cover helps, or the cover contradicts the caption: the cover is harder to fake, but not certain.
            if (!said.sorted() || !said.group.equals(written.group)) return new Verdict(written, true);
            return new Verdict(said, false);
        }
        if (said.sorted()) {
            if (said.group.equals(seen)) return new Verdict(said, false);
            if (!spam) return meme ? new Verdict(said.group, Sorter.opening(coverText), said.tags, true) : new Verdict(said, seen != null);
        }
        if (meme) return new Verdict(groups.ofTopic("Meme"), Sorter.opening(coverText), written.tags, true);
        if (seen != null) return new Verdict(seen, "", "", true);
        // A spam caption that nothing backs up must not name the reel. It stays searchable as the note.
        if (spam) return new Verdict(Groups.UNSORTED, "", "", true);
        return new Verdict(said, false);
    }
}
