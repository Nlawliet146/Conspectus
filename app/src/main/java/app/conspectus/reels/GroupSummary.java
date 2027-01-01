package app.conspectus.reels;

/** One group as the home screen shows it. */
public final class GroupSummary {
    public final String name;
    public final String newestReel; // null when the group is empty
    public final int count, toCheck;
    GroupSummary(String name, int count, int toCheck, String newestReel) {
        this.name = name; this.count = count; this.toCheck = toCheck; this.newestReel = newestReel;
    }
}
