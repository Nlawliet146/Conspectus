package app.conspectus.library;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.format.DateUtils;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.capture.SaveActivity;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.GroupSummary;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettingsActivity;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.Ui;
import java.util.ArrayList;
import java.util.List;

public final class MainActivity extends Activity {
    private static final String INSTAGRAM = "com.instagram.android";
    private SqliteReels store;
    private EditText search;
    private String group; // null shows all
    private List<Reel> reels = new ArrayList<Reel>();
    private final Rows rows = new Rows();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.main);
        Ui.fitSystemBars(this);
        store = SqliteReels.get(this);
        if (state != null) group = state.getString("group");
        search = findViewById(R.id.search);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { refresh(); }
        });
        ListView list = findViewById(R.id.list);
        list.setAdapter(rows);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int pos, long id) { open(reels.get(pos)); }
        });
        findViewById(R.id.ai).setOnClickListener(v -> startActivity(new Intent(this, AiSettingsActivity.class)));
        findViewById(R.id.add).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SaveActivity.class)); }
        });
    }

    @Override protected void onResume() {
        super.onResume();
        LookupJob.onChange(new Runnable() { @Override public void run() { refresh(); } });
        refresh();
        if (!store.waiting().isEmpty()) LookupJob.start(this);
    }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }
    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); out.putString("group", group); }

    private void refresh() {
        List<GroupSummary> groups = store.groups();
        boolean stillThere = false;
        for (GroupSummary g : groups) if (g.name.equals(group)) stillThere = true;
        if (!stillThere) group = null;
        LinearLayout chips = findViewById(R.id.chips);
        chips.removeAllViews();
        int total = 0;
        for (GroupSummary g : groups) total += g.count;
        addChip(chips, getString(R.string.all) + "  " + total, null);
        for (GroupSummary g : groups) addChip(chips, Groups.emoji(g.name) + " " + g.name + "  " + g.count, g.name);
        findViewById(R.id.chipScroll).setVisibility(total == 0 ? View.GONE : View.VISIBLE);

        reels = store.find(group, search.getText().toString());
        rows.notifyDataSetChanged();
        findViewById(R.id.empty).setVisibility(reels.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.emptyTitle)).setText(total == 0 ? R.string.empty_title : R.string.none_title);
        ((TextView) findViewById(R.id.emptyBody)).setText(total == 0 ? R.string.empty_body : R.string.none_body);
    }

    private void addChip(LinearLayout chips, String label, final String value) {
        TextView t = Ui.chip(this, label, value == null ? group == null : value.equals(group));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { group = value; refresh(); }
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMarginEnd(Ui.dp(this, 8));
        chips.addView(t, p);
    }

    private void open(Reel r) {
        if (r.url == null) {
            startActivity(new Intent(this, PlayerActivity.class).putExtra(PlayerActivity.VIDEO, r.video));
            return;
        }
        Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(r.url));
        try {
            startActivity(new Intent(view).setPackage(INSTAGRAM));
        } catch (ActivityNotFoundException noInstagram) {
            try { startActivity(view); }
            catch (ActivityNotFoundException none) { Toast.makeText(this, R.string.no_open, Toast.LENGTH_LONG).show(); }
        }
    }

    private final class Rows extends BaseAdapter {
        @Override public int getCount() { return reels.size(); }
        @Override public Object getItem(int i) { return reels.get(i); }
        @Override public long getItemId(int i) { return reels.get(i).id; }
        @Override public View getView(int i, View v, ViewGroup parent) {
            if (v == null) v = getLayoutInflater().inflate(R.layout.row, parent, false);
            final Reel r = reels.get(i);
            ((TextView) v.findViewById(R.id.name)).setText(r.name);
            ((TextView) v.findViewById(R.id.meta)).setText(r.waiting() && r.group.equals(Groups.UNSORTED) ? getString(R.string.looking) : (r.check ? getString(R.string.check) + " · " : "") + r.group + " · " + DateUtils.formatDateTime(MainActivity.this, r.savedAt, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH));
            TextView tags = v.findViewById(R.id.tags);
            tags.setText(r.tags.isEmpty() ? "" : "#" + r.tags.replace(" ", " #"));
            tags.setVisibility(r.tags.isEmpty() ? View.GONE : View.VISIBLE);
            ((TextView) v.findViewById(R.id.tile)).setText(Groups.emoji(r.group));
            ImageView thumb = v.findViewById(R.id.thumb);
            boolean has = r.picture != null && store.pictureFile(r.picture).exists();
            thumb.setVisibility(has ? View.VISIBLE : View.GONE);
            thumb.setImageBitmap(has ? BitmapFactory.decodeFile(store.pictureFile(r.picture).getPath()) : null);
            View edit = v.findViewById(R.id.edit);
            edit.setContentDescription(getString(R.string.edit) + " " + r.name);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View b) { startActivity(new Intent(MainActivity.this, SaveActivity.class).putExtra(SaveActivity.REEL_ID, r.id)); }
            });
            return v;
        }
    }
}
