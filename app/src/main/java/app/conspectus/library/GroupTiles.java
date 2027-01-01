package app.conspectus.library;

import android.app.Activity;
import android.content.Intent;
import android.icu.text.CompactDecimalFormat;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.reels.GroupSummary;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.GroupColors;
import app.conspectus.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The coloured tiles that stand for groups, on the home screen and under All groups. */
final class GroupTiles {
    private GroupTiles() {}

    /** To sort always comes second, next to the largest group, wherever its size would put it. */
    static List<GroupSummary> arrange(List<GroupSummary> bySize) {
        List<GroupSummary> out = new ArrayList<>(bySize);
        for (GroupSummary g : bySize) if (g.name.equals(Groups.UNSORTED)) { out.remove(g); out.add(Math.min(1, out.size()), g); }
        return out;
    }

    static View inflate(Activity a, ViewGroup parent) {
        View tile = a.getLayoutInflater().inflate(R.layout.tile, parent, false);
        if (!Ui.largeText(a)) return tile;
        // The number goes under the name, which would have no room beside it.
        ((LinearLayout) tile.findViewById(R.id.tileHeading)).setOrientation(LinearLayout.VERTICAL);
        tile.findViewById(R.id.name).getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
        ((LinearLayout.LayoutParams) tile.findViewById(R.id.count).getLayoutParams()).setMarginStart(0);
        return tile;
    }

    static void show(Activity a, View tile, GroupSummary g, boolean big) {
        tile.setBackground(GroupColors.tile(a, g.name));
        tile.setClipToOutline(true); // keeps the touch ripple inside the round corners
        ((TextView) tile.findViewById(R.id.name)).setText(g.name);
        TextView count = tile.findViewById(R.id.count);
        count.setText(shortNumber(g.count));
        count.setTextColor(GroupColors.tint(a, g.name));
        String line = line(a, g, big);
        ((TextView) tile.findViewById(R.id.line)).setText(line);
        tile.setContentDescription(g.name + ", " + a.getResources().getQuantityString(R.plurals.reels, g.count, g.count) + ", " + line);
        tile.setOnClickListener(v -> open(a, g.name));
    }

    /** A plain tile, for anything that is not a group. */
    static void showPlain(View tile, int background, CharSequence name, String line) {
        tile.setBackgroundResource(background);
        ((TextView) tile.findViewById(R.id.name)).setText(name);
        ((TextView) tile.findViewById(R.id.count)).setText("");
        ((TextView) tile.findViewById(R.id.line)).setText(line);
        tile.setContentDescription(line.isEmpty() ? name : line);
    }

    static void open(Activity a, String group) { a.startActivity(new Intent(a, GroupActivity.class).putExtra(GroupActivity.GROUP, group)); }

    /** 1234 as 1.2K, to leave room for the name. */
    private static String shortNumber(int n) {
        return n < 1000 ? String.valueOf(n) : CompactDecimalFormat.getInstance(Locale.getDefault(), CompactDecimalFormat.CompactStyle.SHORT).format(n);
    }

    private static String line(Activity a, GroupSummary g, boolean big) {
        if (g.count == 0) return a.getString(R.string.no_reels);
        if (g.name.equals(Groups.UNSORTED)) return a.getString(R.string.needs_group);
        String newest = big ? a.getString(R.string.latest, g.newestReel) : g.newestReel;
        if (g.toCheck == 0) return newest;
        String check = a.getString(R.string.to_check, g.toCheck);
        return big ? a.getString(R.string.check_and_latest, check, newest) : check;
    }
}
