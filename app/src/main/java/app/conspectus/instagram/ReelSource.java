package app.conspectus.instagram;

import java.io.IOException;

/** Where the public clues about a reel come from. Kept behind an interface because it is the part most likely to change. */
public interface ReelSource {
    /**
     * Blocks while it reads.
     * @return empty clues when the reel cannot be seen signed out
     * @throws IOException when it is worth trying again later
     */
    ReelClues cluesFor(String reelUrl) throws IOException;
}
