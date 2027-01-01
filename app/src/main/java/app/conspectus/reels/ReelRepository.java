package app.conspectus.reels;

import app.conspectus.sorting.GroupNames;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** What the filing rules need from storage, so they can be tested without a phone. */
public interface ReelRepository {
    /** Every group there is now. */
    GroupNames groupNames();
    Reel byId(long id);
    /** Reels whose caption still has to be read, oldest first. */
    List<Reel> waiting();
    void save(Reel r);
    /**
     * Saves a new reel unless the library has it, also under another form of its link.
     * @return the one that was already there, or null when this one was saved
     */
    Reel saveIfNew(Reel r);
    /** Saves only if the user has not edited or deleted the reel meanwhile; says whether it did. */
    boolean saveIfWaiting(Reel r);
    /** Saves the reel and remembers that these words belong to its group, together. */
    void saveAndLearn(Reel r, Set<String> words);
    /** word -> (group -> times the user filed that word there) */
    Map<String, Map<String, Integer>> learned();
}
