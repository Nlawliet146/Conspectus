package app.conspectus.ui;

import java.text.Normalizer;
import java.util.Locale;

/** The index that names are filed under: A to Z, then # for everything else. */
public final class Letters {
    private static final String LABELS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ#";
    public static final int COUNT = LABELS.length(), OTHER = COUNT - 1;
    private Letters() {}

    public static String label(int letter) { return LABELS.substring(letter, letter + 1); }

    /** Where the readable part of a name begins, after emoji, quotes and the like. The end of the name if there is none. */
    public static int start(String name) {
        int i = 0;
        while (i < name.length() && !Character.isLetterOrDigit(name.codePointAt(i))) i += Character.charCount(name.codePointAt(i));
        return i;
    }

    /** An accented or decorated letter counts as the plain one. */
    public static int of(String name) {
        int start = start(name);
        if (start == name.length()) return OTHER;
        String first = name.substring(start, name.offsetByCodePoints(start, 1));
        char plain = Normalizer.normalize(first, Normalizer.Form.NFKD).toUpperCase(Locale.ROOT).charAt(0);
        return plain >= 'A' && plain <= 'Z' ? plain - 'A' : OTHER;
    }
}
