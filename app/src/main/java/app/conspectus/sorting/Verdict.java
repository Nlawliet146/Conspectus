package app.conspectus.sorting;

/** Where a reel goes. */
public final class Verdict {
    public final String group, name, tags;
    /** The clues disagree or look like spam, so the user should have a look. */
    public final boolean check;
    Verdict(Sorter.Guess from, boolean check) { this(from.group, from.name, from.tags, check); }
    Verdict(String group, String name, String tags, boolean check) { this.group = group; this.name = name; this.tags = tags; this.check = check; }
}
