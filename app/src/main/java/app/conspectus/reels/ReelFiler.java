package app.conspectus.reels;

import app.conspectus.ai.Analysis;
import app.conspectus.instagram.ReelLink;
import app.conspectus.sorting.GroupNames;
import app.conspectus.sorting.Groups;
import app.conspectus.sorting.Judge;
import app.conspectus.sorting.Sorter;
import app.conspectus.sorting.Verdict;
import java.util.Collections;
import java.util.List;

/** The rules for saving a reel: from a share, from its caption, or as the user edited it. */
public final class ReelFiler {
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
        r.note = shorten(ReelLink.textWithoutLinks((subject == null ? "" : subject + " ") + text));
        if (!r.note.isEmpty()) judgeForNow(r);
        r.wantCaption();
        reels.save(r);
        return new Shared(Outcome.SAVED, r);
    }

    /**
     * Names the reel from its caption straight away.
     * @param more the cover is still to come
     */
    public void captionRead(long id, String caption, boolean more) {
        Reel r = waiting(id);
        if (r == null) return;
        if (!caption.isEmpty()) { r.note = shorten(caption); if (more) judgeForNow(r); else judge(r, Collections.<String>emptyList()); }
        if (!more) r.noCaptionNeeded();
        reels.saveIfWaiting(r);
    }

    /**
     * Corrects the reel once its cover has been read too.
     * @param picture        file name of the small cover, or null
     * @param aiMissed the user's AI would have decided, but did not answer; doubtful reels go to it later
     * @return false when the user edited or deleted the reel meanwhile, so the picture is not in use
     */
    public boolean coverRead(long id, String coverText, List<String> things, String picture, boolean aiMissed) {
        Reel r = waiting(id);
        if (r == null) return false;
        seeCover(r, coverText, picture);
        judge(r, things);
        r.askAiLater = aiMissed && (r.check || r.group.equals(Groups.UNSORTED));
        r.noCaptionNeeded();
        return reels.saveIfWaiting(r);
    }

    /**
     * Files the reel the way the user's own AI understood it.
     * @return false when the user edited or deleted the reel meanwhile, so the picture is not in use
     */
    public boolean analysed(long id, Analysis a, String picture) {
        Reel r = waiting(id);
        if (r == null) return false;
        seeCover(r, a.coverText, picture);
        r.group = reels.groupNames().fit(a.group);
        r.tags = shorten(a.tags);
        r.check = a.unsure;
        if (!a.title.isEmpty()) r.name = a.title;
        r.noCaptionNeeded();
        return reels.saveIfWaiting(r);
    }

    /** Something could not be read this time. What is already known stays. */
    public void lookupFailed(long id) {
        Reel r = waiting(id);
        if (r == null) return;
        r.lookupFailed();
        if (!r.waiting() && !r.note.isEmpty()) judge(r, Collections.<String>emptyList()); // the caption has to do
        reels.saveIfWaiting(r);
    }

    private Reel waiting(long id) {
        Reel r = reels.byId(id);
        return r == null || !r.waiting() ? null : r;
    }

    private void judge(Reel r, List<String> things) { judge(r, things, reels.groupNames()); }

    private void judge(Reel r, List<String> things, GroupNames groups) {
        Verdict v = Judge.decide(r.note, r.coverText, things, reels.learned(), groups);
        r.group = v.group;
        r.tags = v.tags;
        r.check = v.check;
        if (!v.name.isEmpty()) r.name = v.name;
    }

    /** More clues are still to come, so this must not make a new group yet. */
    private void judgeForNow(Reel r) {
        GroupNames now = reels.groupNames();
        judge(r, Collections.<String>emptyList(), now);
        if (!now.exists(r.group)) r.group = Groups.UNSORTED;
    }

    /** On a second look the cover may be out of reach. Then what the first look found stays. */
    private static void seeCover(Reel r, String text, String picture) {
        if (picture == null && text.isEmpty()) return;
        r.coverText = shorten(text);
        if (picture != null) r.picture = picture;
    }

    private static String shorten(String s) { return cut(s, Reel.MAX_TEXT); }
    private static String cut(String s, int max) { return s.length() > max ? s.substring(0, max) : s; }

    /**
     * @param groupChosen the user picked the group, so its words are worth remembering
     * @param bare        the user filled in nothing but the link, so the caption is still wanted
     */
    public void saveEdited(Reel r, boolean groupChosen, boolean bare) {
        r.name = cut(r.name, Reel.MAX_NAME);
        r.tags = shorten(r.tags);
        r.note = shorten(r.note);
        r.check = false; // the user has had a look
        r.editedAt = System.currentTimeMillis();
        r.askAiLater = false;
        if (bare && r.url != null) r.wantCaption(); else r.noCaptionNeeded();
        if (groupChosen && !r.group.equals(Groups.UNSORTED))
            reels.saveAndLearn(r, Sorter.learnable(r.tags.isEmpty() ? r.name : r.tags + " " + r.name));
        else reels.save(r);
    }
}
