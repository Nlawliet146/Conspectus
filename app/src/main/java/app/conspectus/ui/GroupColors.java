package app.conspectus.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.drawable.Drawable;
import app.conspectus.R;

/** Every group has its own colour, listed in res/values/group_colors.xml. */
public final class GroupColors {
    private static final int ROW_ANGLE = 100, TILE_ANGLE = 150, ROW_RADIUS = 14, TILE_RADIUS = 16;
    private GroupColors() {}

    /** For words on the group's own fill. */
    public static int tint(Context c, String group) { return color(c, R.array.group_tints, group); }
    public static int fill(Context c, String group) { return color(c, R.array.group_fills, group); }

    public static Drawable row(Context c, String group) { return new FadingFill(fill(c, group), c.getColor(R.color.bg), ROW_ANGLE, Ui.dp(c, ROW_RADIUS)); }
    public static Drawable tile(Context c, String group) { return new FadingFill(fill(c, group), c.getColor(R.color.bg), TILE_ANGLE, Ui.dp(c, TILE_RADIUS)); }

    private static int color(Context c, int list, String group) {
        String[] names = c.getResources().getStringArray(R.array.group_names);
        int at = Math.floorMod(group.hashCode(), names.length - 1); // a group of the user's own borrows a colour, and keeps it
        for (int i = 0; i < names.length; i++) if (names[i].equals(group)) at = i;
        TypedArray colors = c.getResources().obtainTypedArray(list);
        try { return colors.getColor(at, 0); } finally { colors.recycle(); }
    }
}
