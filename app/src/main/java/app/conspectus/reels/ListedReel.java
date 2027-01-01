package app.conspectus.reels;

import app.conspectus.sorting.Groups;

/** What a list shows of a reel. Without its long texts, so that a large library stays quick to read and small in memory. */
public final class ListedReel {
    public final long id, savedAt;
    public final String url, video; // as in Reel
    public final String name, group, tags;
    public final boolean check;
    /** Its caption is still being read, and nothing is known about it yet. */
    public final boolean reading;

    ListedReel(Reel r) {
        id = r.id; savedAt = r.savedAt; url = r.url; video = r.video; name = r.name; group = r.group; tags = r.tags; check = r.check;
        reading = r.waiting() && r.group.equals(Groups.UNSORTED);
    }
}
