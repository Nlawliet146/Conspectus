package app.conspectus.reels;

import app.conspectus.instagram.ReelLink;
import app.conspectus.sorting.Groups;
import app.conspectus.sorting.Sorter;

/** The rules for saving a reel: from a share, from its caption, or as the user edited it. */
public final class ReelFiler {
    private static final int MAX_NOTE = 2000;
    private final ReelRepository reels;

    public ReelFiler(ReelRepository reels) { this.reels = reels; }

    public enum Outcome { NOT_A_REEL, ALREADY_SAVED, SAVED }

    public static final class Shared {
        public final Outcome outcome;
        public final Reel reel; // null for NOT_A_REEL
        Shared(Outcome outcome, Reel reel) { this.outcome = outcome; this.reel = reel; }
    }

    /** @param fallbackName used until something better is known */
    public Shared share(String subject, String text, String fallbackName) {
        String url = ReelLink.find(text);
        if (url == null) return new Shared(Outcome.NOT_A_REEL, null);
        Reel old = reels.byUrl(url);
        if (old != null) return new Shared(Outcome.ALREADY_SAVED, old);
        Reel r = new Reel();
        r.url = url;
        r.name = fallbackName;
        describe(r, ReelLink.textWithoutLinks((subject == null ? "" : subject + " ") + text));
        // Instagram may share only a link. Then the caption has to be read from the page.
        if (r.group.equals(Groups.UNSORTED)) r.wantCaption();
        reels.save(r);
        return new Shared(Outcome.SAVED, r);
    }

    /** @param caption "" when the reel has none that can be seen */
    public void captionRead(long id, String caption) {
        Reel r = reels.byId(id);
        if (r == null || !r.waiting()) return;
        if (!caption.isEmpty()) describe(r, caption);
        r.noCaptionNeeded();
        reels.saveIfWaiting(r);
    }

    public void captionFailed(long id) {
        Reel r = reels.byId(id);
        if (r == null || !r.waiting()) return;
        r.lookupFailed();
        reels.saveIfWaiting(r);
    }

    /**
     * @param groupChosen the user picked the group, so its words are worth remembering
     * @param bare        the user filled in nothing but the link, so the caption is still wanted
     */
    public void saveEdited(Reel r, boolean groupChosen, boolean bare) {
        if (bare && r.url != null) r.wantCaption(); else r.noCaptionNeeded();
        if (groupChosen && !r.group.equals(Groups.UNSORTED))
            reels.saveAndLearn(r, Sorter.learnable(r.tags.isEmpty() ? r.name : r.tags + " " + r.name));
        else reels.save(r);
    }

    private void describe(Reel r, String words) {
        Sorter.Guess g = Sorter.guess(words, reels.learned());
        r.note = words.length() > MAX_NOTE ? words.substring(0, MAX_NOTE) : words;
        r.group = g.group;
        r.tags = g.tags;
        if (!g.name.isEmpty()) r.name = g.name;
    }
}
