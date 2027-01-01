package app.conspectus.sorting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Keeps the app from making a second group for the same thing, such as "Memes" next to "Meme".
 * Knows which groups there are and what the user renamed.
 */
public final class GroupNames {
    public static final GroupNames NONE = new GroupNames(Collections.<String>emptyList(), Collections.<String, String>emptyMap());
    public static final int MAX_LENGTH = 30;
    private final List<String> existing;
    private final Map<String, String> renamed;

    /** @param renamed old name -> what the user calls it now */
    public GroupNames(List<String> existing, Map<String, String> renamed) { this.existing = existing; this.renamed = renamed; }

    public boolean exists(String group) { return existing.contains(group); }

    /** The existing group that a proposed name means, or else the name itself, tidied, for a new group. Never empty. */
    public String fit(String proposed) {
        String name = tidy(proposed);
        if (name.isEmpty() || same(name, Groups.UNSORTED)) return Groups.UNSORTED;
        String known = known(name);
        if (known != null) return known;
        // The last word says what the thing is: "Funny memes" are memes, but a "Home workout" is not a home.
        int space = name.lastIndexOf(' ');
        known = space < 0 ? null : known(name.substring(space + 1));
        return known != null ? known : name;
    }

    private String known(String name) {
        for (String g : existing) if (same(g, name)) return g;
        for (Map.Entry<String, String> r : renamed.entrySet()) if (same(r.getKey(), name)) return r.getValue();
        return null;
    }

    /** The group for one of the phone's own topics: one that means the same if there is one, e.g. "Fashion" for Style. */
    String ofTopic(String topic) {
        String known = known(topic);
        if (known != null) return known;
        for (String g : existing) if (topic.equals(topicOf(g))) return g;
        return topic;
    }

    /** The phone's topic that this group stands for, or null when it is something of its own. */
    String topicOf(String group) {
        for (Map.Entry<String, String> r : renamed.entrySet()) if (r.getValue().equals(group)) { String t = Groups.topicNamed(r.getKey()); if (t != null) return t; }
        return Groups.topicNamed(group);
    }

    /** Groups that are no topic of the phone's, so only their name and learned words can point to them. */
    List<String> own() {
        List<String> out = new ArrayList<String>();
        for (String g : existing) if (topicOf(g) == null && !g.equals(Groups.UNSORTED)) out.add(g);
        return out;
    }

    /** Only letters, digits and simple signs, because a name can come from an AI that read a stranger's caption. */
    public static String tidy(String typed) {
        String name = typed.replaceAll("[^\\p{L}\\p{M}\\p{N}&' -]+", " ").replaceAll("\\s+", " ").trim();
        if (name.length() > MAX_LENGTH) name = name.substring(0, MAX_LENGTH).trim();
        return name.isEmpty() ? "" : name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }

    static boolean same(String a, String b) { return key(a).equals(key(b)); }

    /** Equal for names that differ only in capitals, signs, or one and many. */
    static String key(String name) {
        String k = name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]+", "");
        if (k.length() > 3 && k.endsWith("s") && !k.endsWith("ss")) k = k.substring(0, k.length() - 1);
        return k.endsWith("ie") ? k.substring(0, k.length() - 2) + "y" : k;
    }
}
