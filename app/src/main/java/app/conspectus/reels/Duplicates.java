package app.conspectus.reels;

import app.conspectus.sorting.Groups;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Makes one reel out of two entries for it, without losing what the user did to either. */
final class Duplicates {
    private Duplicates() {}

    /** @return a or b, which now holds everything worth keeping from both */
    static Reel join(Reel a, Reel b) {
        Reel keep = knowsMore(a, b) ? a : b, gone = keep == a ? b : a;
        if (keep.group.equals(Groups.UNSORTED)) keep.group = gone.group;
        keep.tags = cut(together(keep.tags, gone.tags));
        if (keep.note.isEmpty()) keep.note = gone.note;
        // Two captions of one reel say the same, but what the user wrote must stay.
        else if (gone.editedAt != 0 && !keep.note.contains(gone.note)) keep.note = cut(keep.note + "\n" + gone.note);
        if (keep.coverText.isEmpty()) keep.coverText = gone.coverText;
        if (keep.summary.isEmpty()) keep.summary = gone.summary;
        if (keep.picture == null) keep.picture = gone.picture;
        if (keep.video == null) keep.video = gone.video;
        keep.savedAt = Math.min(keep.savedAt, gone.savedAt);
        return keep;
    }

    /** The latest edit wins, then a reel that was already looked up, then the older one. */
    private static boolean knowsMore(Reel a, Reel b) {
        if (a.editedAt != b.editedAt) return a.editedAt > b.editedAt;
        if (a.waiting() != b.waiting()) return b.waiting();
        return a.savedAt <= b.savedAt;
    }

    private static String together(String first, String second) {
        Map<String, String> tags = new LinkedHashMap<>();
        for (String t : Arrays.asList((first + " " + second).trim().split("\\s+"))) tags.putIfAbsent(t.toLowerCase(Locale.ROOT), t);
        return String.join(" ", tags.values());
    }

    private static String cut(String s) { return s.length() > Reel.MAX_TEXT ? s.substring(0, Reel.MAX_TEXT) : s; }
}
