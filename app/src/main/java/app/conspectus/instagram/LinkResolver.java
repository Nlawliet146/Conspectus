package app.conspectus.instagram;

import java.io.IOException;

/** Turns a share link into the reel's own link. */
public interface LinkResolver {
    /**
     * Blocks while it asks.
     * @return a clean link, or null when the share link leads to no reel
     * @throws IOException when it is worth trying again later
     */
    String reelBehind(String shareUrl) throws IOException;
}
