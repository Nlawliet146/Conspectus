package app.conspectus.reels;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What a backup holds, apart from the covers. */
public final class Saved {
    public final List<Reel> reels = new ArrayList<>();
    /** Groups the user made, also empty ones. */
    public final List<String> groups = new ArrayList<>();
    /** old name -> what the user calls that group now */
    public final Map<String, String> renamed = new LinkedHashMap<>();
    /** word -> (group -> times the user filed that word there) */
    public final Map<String, Map<String, Integer>> learned = new LinkedHashMap<>();
}
