package app.conspectus.ai;

import java.util.List;

/** Everything known about a reel that an AI may look at. */
public final class Evidence {
    final String caption;
    final byte[] coverJpeg; // null when there is none
    final byte[] videoMp4;  // null when there is none
    final List<String> groups;
    final List<String> corrections;

    /**
     * @param groups      the groups there are now; the answer may propose a new one
     * @param corrections how the user filed earlier reels, e.g. "zumba: Evening class"
     */
    public Evidence(String caption, byte[] coverJpeg, byte[] videoMp4, List<String> groups, List<String> corrections) {
        this.caption = caption; this.coverJpeg = coverJpeg; this.videoMp4 = videoMp4; this.groups = groups; this.corrections = corrections;
    }

    /** The same, and now the video too. */
    public Evidence with(byte[] video) { return new Evidence(caption, coverJpeg, video, groups, corrections); }
}
