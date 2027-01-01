package app.conspectus.cover;

import java.util.Collections;
import java.util.List;

/** What the phone could make out on a cover picture. */
public final class CoverClues {
    public static final CoverClues NONE = new CoverClues("", Collections.<String>emptyList());
    public final String text;
    /** Rough things in the picture, e.g. "Beach", surest first. */
    public final List<String> things;
    public CoverClues(String text, List<String> things) { this.text = text; this.things = things; }
}
