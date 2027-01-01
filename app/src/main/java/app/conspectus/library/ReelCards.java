package app.conspectus.library;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.capture.SaveActivity;
import app.conspectus.reels.Reel;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.GroupColors;
import app.conspectus.ui.Ui;
import java.util.ArrayList;
import java.util.List;

/** The list of saved reels. Tapping a reel opens it, and Edit changes it. */
final class ReelCards extends BaseAdapter {
    private static final String INSTAGRAM = "com.instagram.android";
    private static final int HEIGHT_DP = 64, GROUP_HEIGHT_DP = 72;
    private final Activity activity;
    private final boolean inGroup;
    private List<Reel> reels = new ArrayList<>();

    /** @param inGroup true when the screen already names the group, so that cards show tags instead */
    ReelCards(Activity activity, boolean inGroup) { this.activity = activity; this.inGroup = inGroup; }

    void show(List<Reel> reels) { this.reels = reels; notifyDataSetChanged(); }

    @Override public int getCount() { return reels.size(); }
    @Override public Object getItem(int i) { return reels.get(i); }
    @Override public long getItemId(int i) { return reels.get(i).id; }

    @Override public View getView(int i, View v, ViewGroup parent) {
        if (v == null) {
            v = activity.getLayoutInflater().inflate(R.layout.row, parent, false);
            v.findViewById(R.id.card).setClipToOutline(true); // keeps the touch ripple inside the round corners
            v.findViewById(R.id.card).setMinimumHeight(Ui.dp(activity, inGroup ? GROUP_HEIGHT_DP : HEIGHT_DP));
        }
        Reel r = reels.get(i);
        int tint = GroupColors.tint(activity, r.group);
        v.findViewById(R.id.card).setBackground(GroupColors.row(activity, r.group));
        ((TextView) v.findViewById(R.id.name)).setText(r.name);
        TextView group = v.findViewById(R.id.group);
        group.setTextColor(tint);
        set(group, inGroup ? "" : r.group);
        boolean reading = r.waiting() && r.group.equals(Groups.UNSORTED);
        ((TextView) v.findViewById(R.id.date)).setText(reading ? activity.getString(R.string.looking)
            : DateUtils.formatDateTime(activity, r.savedAt, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH));
        set(v.findViewById(R.id.tags), inGroup && !r.tags.isEmpty() ? "#" + r.tags.replace(" ", " #") : "");
        v.findViewById(R.id.check).setVisibility(r.check ? View.VISIBLE : View.GONE);
        v.findViewById(R.id.open).setOnClickListener(b -> open(r));
        TextView edit = v.findViewById(R.id.edit);
        edit.setTextColor(tint);
        edit.setContentDescription(activity.getString(R.string.edit) + " " + r.name);
        edit.setOnClickListener(b -> activity.startActivity(new Intent(activity, SaveActivity.class).putExtra(SaveActivity.REEL_ID, r.id)));
        return v;
    }

    private static void set(TextView t, String text) { t.setText(text); t.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE); }

    private void open(Reel r) {
        if (r.url == null) {
            activity.startActivity(new Intent(activity, PlayerActivity.class).putExtra(PlayerActivity.VIDEO, r.video));
            return;
        }
        Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(r.url));
        try {
            activity.startActivity(new Intent(view).setPackage(INSTAGRAM));
        } catch (ActivityNotFoundException noInstagram) {
            try { activity.startActivity(view); }
            catch (ActivityNotFoundException none) { Toast.makeText(activity, R.string.no_open, Toast.LENGTH_LONG).show(); }
        }
    }
}
