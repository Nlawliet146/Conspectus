package app.conspectus.instagram;

/** What Instagram shows publicly about a reel. Empty strings when something is missing. */
public final class ReelClues {
    static final ReelClues NONE = new ReelClues("", "");
    public final String caption, coverUrl;
    public ReelClues(String caption, String coverUrl) { this.caption = caption; this.coverUrl = coverUrl; }
}
