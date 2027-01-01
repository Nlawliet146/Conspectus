package app.conspectus.reels;

import app.conspectus.instagram.ReelLink;
import app.conspectus.sorting.Groups;

/** One saved reel. */
public final class Reel {
    /** Longer texts are cut. A row of more than 2 MB could not be read back, and with it the whole list. */
    public static final int MAX_TEXT = 2000, MAX_NAME = 200;
    private static final int NO_LOOKUP = -1, MAX_TRIES = 3;

    public long id;       // 0 until it is stored
    public String url;    // null when only a video file was shared
    public String video;  // file name in the app's private folder, or null
    public String picture; // file name of a small cover picture, or null
    public String name = "";
    public String group = Groups.UNSORTED;
    public String tags = "";   // separated by spaces, without #
    public String note = "";   // the caption, or what the user wrote
    /** What the user's AI says the reel is about, only once the user asked for it. */
    public String summary = "";
    public String coverText = ""; // words found on the cover
    /** The clues disagree or look like spam, so the user should have a look. */
    public boolean check;
    public long savedAt;
    public long editedAt; // 0 when the user never edited it
    /** Sorted by the phone only because the AI did not answer, so the AI should still have a look. */
    boolean askAiLater;
    /** How often reading the caption was tried, or NO_LOOKUP when there is nothing left to read. */
    int tries = NO_LOOKUP;

    /** True while the app still means to read this reel's caption. */
    public boolean waiting() { return url != null && tries >= 0 && tries < MAX_TRIES; }
    /** True when there is no further try after this one. */
    public boolean lastTry() { return tries >= MAX_TRIES - 1; }
    /** Its link is a share token, so the same reel may be here under its own link too. */
    public boolean linkUnknown() { return url != null && ReelLink.isShareToken(url); }
    public void wantCaption() { tries = 0; }
    void lookupFailed() { tries++; }
    /** Whether the same reel from a backup should replace this one. */
    boolean olderThan(Reel saved) { return saved.editedAt > editedAt; }
    void noCaptionNeeded() { tries = NO_LOOKUP; }
}
