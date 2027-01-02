package app.conspectus.library;

import app.conspectus.reels.ListedReel;
import app.conspectus.ui.Letters;
import java.text.CollationKey;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** The reels of a list in the order they are shown, and where each letter's names begin. */
final class ReelOrder {
    private static final int NONE = -1;
    final List<ListedReel> reels;
    final boolean byName;
    private final int[] first = new int[Letters.COUNT];

    private ReelOrder(List<ListedReel> reels, boolean byName) {
        this.reels = reels; this.byName = byName;
        Arrays.fill(first, NONE);
    }

    static ReelOrder newestFirst(List<ListedReel> reels) {
        ReelOrder out = new ReelOrder(reels, false);
        for (int i = 0; i < reels.size(); i++) out.add(Letters.of(reels.get(i).name), i);
        return out;
    }

    /** Names that are the same stay in the order they came in. */
    static ReelOrder byName(List<ListedReel> reels) {
        Collator language = Collator.getInstance();
        List<Named> named = new ArrayList<>(reels.size());
        for (ListedReel r : reels) named.add(new Named(r, language));
        named.sort(Comparator.<Named>comparingInt(n -> n.letter).thenComparing(n -> n.key));
        ReelOrder out = new ReelOrder(new ArrayList<>(reels.size()), true);
        for (Named n : named) { out.add(n.letter, out.reels.size()); out.reels.add(n.reel); }
        return out;
    }

    private void add(int letter, int place) { if (first[letter] == NONE) first[letter] = place; }

    int first(int letter) { return first[letter]; }
    boolean[] letters() {
        boolean[] out = new boolean[first.length];
        for (int i = 0; i < first.length; i++) out[i] = first[i] != NONE;
        return out;
    }

    /** What to compare, worked out once for each reel. */
    private static final class Named {
        final ListedReel reel;
        final int letter;
        final CollationKey key;
        Named(ListedReel reel, Collator language) {
            this.reel = reel;
            letter = Letters.of(reel.name);
            key = language.getCollationKey(reel.name.substring(Letters.start(reel.name)));
        }
    }
}
