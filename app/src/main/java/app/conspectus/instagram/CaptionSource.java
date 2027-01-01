package app.conspectus.instagram;

import java.io.IOException;

/** Where a reel's caption comes from. Kept behind an interface because it is the part most likely to change. */
public interface CaptionSource {
    /**
     * Blocks while it reads.
     * @return the caption, or "" when the reel has none that can be seen signed out
     * @throws IOException when it is worth trying again later
     */
    String captionOf(String reelUrl) throws IOException;
}
