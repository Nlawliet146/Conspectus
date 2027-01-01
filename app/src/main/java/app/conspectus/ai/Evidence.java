package app.conspectus.ai;

import java.util.List;

/** Everything known about a reel that an AI may look at. */
public final class Evidence {
    final String caption;
    final byte[] coverJpeg; // null when there is none
    final List<String> groups;
    final List<String> corrections;

    /**
     * @param groups      the only groups the answer may use
     * @param corrections how the user filed earlier reels, e.g. "zumba: Evening class"
     */
    public Evidence(String caption, byte[] coverJpeg, List<String> groups, List<String> corrections) {
        this.caption = caption; this.coverJpeg = coverJpeg; this.groups = groups; this.corrections = corrections;
    }
}
