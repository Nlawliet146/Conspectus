package app.conspectus.reels;

import java.util.Objects;

/** One group as the home screen shows it. */
public final class GroupSummary {
    public final String name;
    public final String newestReel; // null when the group is empty
    public final int count, toCheck;
    GroupSummary(String name, int count, int toCheck, String newestReel) {
        this.name = name; this.count = count; this.toCheck = toCheck; this.newestReel = newestReel;
    }

    @Override public boolean equals(Object o) {
        if (!(o instanceof GroupSummary)) return false;
        GroupSummary g = (GroupSummary) o;
        return count == g.count && toCheck == g.toCheck && name.equals(g.name) && Objects.equals(newestReel, g.newestReel);
    }
    @Override public int hashCode() { return Objects.hash(name, count, toCheck, newestReel); }
}
