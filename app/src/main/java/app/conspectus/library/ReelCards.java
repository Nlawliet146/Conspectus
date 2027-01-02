package app.conspectus.library;

import android.app.Activity;
import android.content.Intent;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.capture.SaveActivity;
import app.conspectus.reels.ListedReel;
import app.conspectus.ui.CardRow;
import app.conspectus.ui.GroupColors;
import app.conspectus.ui.Ui;
import java.util.ArrayList;
import java.util.List;

/** The list of saved reels. Tapping a reel opens it, and Edit changes it. */
final class ReelCards extends BaseAdapter {
    private static final int HEIGHT_DP = 64, GROUP_HEIGHT_DP = 72;
    private final Activity activity;
    private final boolean inGroup;
    private int columns = 1;
    private List<ListedReel> reels = new ArrayList<>();

    /** @param inGroup true when the screen already names the group, so that cards show tags instead */
    ReelCards(Activity activity, boolean inGroup) { this.activity = activity; this.inGroup = inGroup; }

    void show(List<ListedReel> reels) {
        this.reels = reels;
        columns = CardRow.columns(activity); // not known yet when the screen is constructed
        notifyDataSetChanged();
    }

    /** The row with the reel at this place in the order. */
    int row(int place) { return place / columns; }

    @Override public int getCount() { return (reels.size() + columns - 1) / columns; }
    /** The first reel of the row. */
    @Override public ListedReel getItem(int i) { return reels.get(i * columns); }
    @Override public long getItemId(int i) { return getItem(i).id; }

    @Override public View getView(int i, View v, ViewGroup parent) {
        CardRow row = v == null ? newRow() : (CardRow) v;
        int first = i * columns, cards = Math.min(columns, reels.size() - first);
        for (int c = 0; c < cards; c++) fill(row.getChildAt(c), reels.get(first + c));
        row.use(cards);
        return row;
    }

    private CardRow newRow() {
        CardRow row = new CardRow(activity);
        for (int c = 0; c < row.getChildCount(); c++) {
            View card = row.getChildAt(c).findViewById(R.id.card);
            card.setClipToOutline(true); // keeps the touch ripple inside the round corners
            card.setMinimumHeight(Ui.dp(activity, inGroup ? GROUP_HEIGHT_DP : HEIGHT_DP));
        }
        return row;
    }

    private void fill(View v, ListedReel r) {
        color(v, r.group);
        ((TextView) v.findViewById(R.id.name)).setText(r.name);
        TextView group = v.findViewById(R.id.group);
        set(group, inGroup || r.reading ? "" : r.group);
        boolean roomForDate = !(r.check && Ui.largeText(activity));
        set(v.findViewById(R.id.date), r.reading ? activity.getString(R.string.looking)
            : roomForDate ? DateUtils.formatDateTime(activity, r.savedAt, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH) : "");
        set(v.findViewById(R.id.tags), inGroup && !r.tags.isEmpty() ? "#" + r.tags.replace(" ", " #") : "");
        v.findViewById(R.id.check).setVisibility(r.check ? View.VISIBLE : View.GONE);
        v.findViewById(R.id.open).setOnClickListener(b -> open(r));
        TextView edit = v.findViewById(R.id.edit);
        edit.setContentDescription(activity.getString(R.string.edit) + " " + r.name);
        edit.setOnClickListener(b -> activity.startActivity(new Intent(activity, SaveActivity.class).putExtra(SaveActivity.REEL_ID, r.id)));
    }

    /** Skipped when a card that scrolled away had the same colours, because making them takes the most time. */
    private void color(View v, String group) {
        if (group.equals(v.getTag())) return;
        v.setTag(group);
        int tint = GroupColors.tint(activity, group);
        v.findViewById(R.id.card).setBackground(GroupColors.row(activity, group));
        ((TextView) v.findViewById(R.id.group)).setTextColor(tint);
        ((TextView) v.findViewById(R.id.edit)).setTextColor(tint);
    }

    private static void set(TextView t, String text) { t.setText(text); t.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE); }

    private void open(ListedReel r) {
        if (r.url != null) Instagram.open(activity, r.url);
        else activity.startActivity(new Intent(activity, PlayerActivity.class).putExtra(PlayerActivity.VIDEO, r.video));
    }
}
