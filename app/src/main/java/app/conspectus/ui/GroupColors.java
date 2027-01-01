package app.conspectus.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import app.conspectus.R;
import java.util.Arrays;
import java.util.List;

/** Every group has its own colour, listed in res/values/group_colors.xml. */
public final class GroupColors {
    private static final String FILE = "group_colors";
    private static final int ROW_ANGLE = 100, TILE_ANGLE = 150, ROW_RADIUS = 14, TILE_RADIUS = 16;
    private GroupColors() {}

    /** For words on the group's own fill. */
    public static int tint(Context c, String group) { return color(c, R.array.group_tints, group); }
    public static int fill(Context c, String group) { return color(c, R.array.group_fills, group); }

    public static Drawable row(Context c, String group) { return rowOf(c, fill(c, group)); }
    public static Drawable tile(Context c, String group) { return tileOf(c, fill(c, group)); }

    /** For a fill that no saved group has, such as in the tutorial. */
    public static Drawable rowOf(Context c, int fill) { return new FadingFill(fill, c.getColor(R.color.bg), ROW_ANGLE, Ui.dp(c, ROW_RADIUS)); }
    public static Drawable tileOf(Context c, int fill) { return new FadingFill(fill, c.getColor(R.color.bg), TILE_ANGLE, Ui.dp(c, TILE_RADIUS)); }

    /** A renamed group keeps its colour. One that became part of another group gets that group's colour. */
    public static void renamed(Context c, String from, String to) {
        if (from.equals(to)) return;
        SharedPreferences given = given(c);
        int place = given.contains(to) ? given.getInt(to, 0) : place(c, from);
        given.edit().remove(from).putInt(to, place).apply();
    }
    public static void deleted(Context c, String group) { given(c).edit().remove(group).apply(); }

    private static SharedPreferences given(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    private static int color(Context c, int list, String group) {
        TypedArray colors = c.getResources().obtainTypedArray(list);
        try { return colors.getColor(place(c, group), 0); } finally { colors.recycle(); }
    }

    /** A group keeps the place in the lists that it got when it was first shown. */
    private static int place(Context c, String group) {
        List<String> names = Arrays.asList(c.getResources().getStringArray(R.array.group_names));
        int unsorted = names.size() - 1;
        if (group.equals(names.get(unsorted))) return unsorted;
        SharedPreferences given = given(c);
        int place = given.getInt(group, -1);
        if (place >= 0 && place < unsorted) return place;
        int liked = names.indexOf(group);
        place = leastUsed(given, unsorted, liked >= 0 ? liked : Math.floorMod(group.hashCode(), unsorted));
        given.edit().putInt(group, place).apply();
        return place;
    }

    /** Two groups share a colour only when there are more groups than colours. */
    private static int leastUsed(SharedPreferences given, int places, int from) {
        int[] uses = new int[places];
        for (Object place : given.getAll().values()) if ((Integer) place < places) uses[(Integer) place]++;
        int best = from;
        for (int i = 1; i < places; i++) { int next = (from + i) % places; if (uses[next] < uses[best]) best = next; }
        return best;
    }
}
