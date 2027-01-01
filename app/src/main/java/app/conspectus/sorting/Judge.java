package app.conspectus.sorting;

import java.util.List;
import java.util.Map;

/** Compares what the caption says with what the cover shows. In doubt it says so instead of picking a random group. */
public final class Judge {
    private Judge() {}

    /** @param things rough things seen on the cover, e.g. "Beach" */
    public static Verdict decide(String caption, String coverText, List<String> things, Map<String, Map<String, Integer>> learned) {
        Sorter.Guess said = Sorter.guess(caption, learned);
        Sorter.Guess written = Sorter.guess(coverText, learned);
        String seen = Groups.ofThings(things);
        boolean spam = SpamCheck.suspicious(caption);

        if (written.sorted()) {
            // Only the cover helps, or the cover contradicts the caption: the cover is harder to fake, but not certain.
            if (!said.sorted() || !said.group.equals(written.group)) return new Verdict(written, true);
            return new Verdict(said, false);
        }
        if (said.sorted()) {
            if (said.group.equals(seen)) return new Verdict(said, false);
            if (!spam) return new Verdict(said, seen != null);
        }
        if (seen != null) return new Verdict(seen, "", "", true);
        // A spam caption that nothing backs up must not name the reel. It stays searchable as the note.
        if (spam) return new Verdict(Groups.UNSORTED, "", "", true);
        return new Verdict(said, false);
    }
}
