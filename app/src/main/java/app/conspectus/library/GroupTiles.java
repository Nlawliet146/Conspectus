package app.conspectus.library;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.reels.GroupSummary;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.GroupColors;
import java.util.ArrayList;
import java.util.List;

/** The coloured tiles that stand for groups, on the home screen and under All groups. */
final class GroupTiles {
    private GroupTiles() {}

    /** To sort always comes second, next to the largest group, wherever its size would put it. */
    static List<GroupSummary> arrange(List<GroupSummary> bySize) {
        List<GroupSummary> out = new ArrayList<>(bySize);
        for (GroupSummary g : bySize) if (g.name.equals(Groups.UNSORTED)) { out.remove(g); out.add(Math.min(1, out.size()), g); }
        return out;
    }

    static void show(Activity a, View tile, GroupSummary g, boolean big) {
        tile.setBackground(GroupColors.tile(a, g.name));
        tile.setClipToOutline(true); // keeps the touch ripple inside the round corners
        ((TextView) tile.findViewById(R.id.name)).setText(g.name);
        TextView count = tile.findViewById(R.id.count);
        count.setText(String.valueOf(g.count));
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

    private static String line(Activity a, GroupSummary g, boolean big) {
        boolean unsorted = g.name.equals(Groups.UNSORTED);
        if (g.count == 0) return a.getString(unsorted ? R.string.all_sorted : R.string.no_reels);
        if (unsorted) return a.getString(R.string.needs_group);
        String newest = big ? a.getString(R.string.latest, g.newestReel) : g.newestReel;
        if (g.toCheck == 0) return newest;
        String check = a.getString(R.string.to_check, g.toCheck);
        return big ? a.getString(R.string.check_and_latest, check, newest) : check;
    }
}
