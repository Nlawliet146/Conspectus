package app.conspectus.ai;

/** What an AI made of a reel. */
public final class Analysis {
    public final String group, title, tags, coverText;
    /** The AI itself was unsure. */
    public final boolean unsure;
    public Analysis(String group, String title, String tags, String coverText, boolean unsure) {
        this.group = group; this.title = title; this.tags = tags; this.coverText = coverText; this.unsure = unsure;
    }
}
