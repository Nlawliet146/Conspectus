package app.conspectus.reels;

import app.conspectus.sorting.Groups;

/** One saved reel. */
public final class Reel {
    private static final int NO_LOOKUP = -1, MAX_TRIES = 3;

    public long id;       // 0 until it is stored
    public String url;    // null when only a video file was shared
    public String video;  // file name in the app's private folder, or null
    public String picture; // file name of a small cover picture, or null
    public String name = "";
    public String group = Groups.UNSORTED;
    public String tags = "";   // separated by spaces, without #
    public String note = "";   // the caption, or what the user wrote
    public String coverText = ""; // words found on the cover
    /** The clues disagree or look like spam, so the user should have a look. */
    public boolean check;
    public long savedAt;
    /** Sorted by the phone only because the AI limit was reached, so the AI should still have a look. */
    boolean askAiLater;
    /** How often reading the caption was tried, or NO_LOOKUP when there is nothing left to read. */
    int tries = NO_LOOKUP;

    /** True while the app still means to read this reel's caption. */
    public boolean waiting() { return url != null && tries >= 0 && tries < MAX_TRIES; }
    /** True when there is no further try after this one. */
    public boolean lastTry() { return tries >= MAX_TRIES - 1; }
    void wantCaption() { tries = 0; }
    void lookupFailed() { tries++; }
    void noCaptionNeeded() { tries = NO_LOOKUP; }
}
