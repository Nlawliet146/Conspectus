package app.conspectus.library;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.GroupSummary;
import app.conspectus.reels.SqliteReels;
import app.conspectus.ui.Background;
import app.conspectus.ui.GroupNameDialog;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Every group, and the place to add one. */
public final class GroupsActivity extends Activity {
    private static final int TILE_HEIGHT_DP = 104;
    private final Tiles tiles = new Tiles();
    private final Background background = new Background();
    private SqliteReels store;
    private EditText search;
    private GroupNameDialog naming;
    private List<GroupSummary> all = new ArrayList<>(), groups = all; // groups: those that match the search

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.groups);
        Ui.prepare(this);
        ((TextView) findViewById(R.id.title)).setText(R.string.all_groups);
        store = SqliteReels.get(this);
        search = findViewById(R.id.search);
        search.addTextChangedListener(new TextChange(this::filter));
        ((GridView) findViewById(R.id.grid)).setAdapter(tiles);
        naming = GroupNameDialog.toAdd(this, this::addGroup);
        naming.restore(state);
    }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); naming.save(out); }

    @Override protected void onResume() { super.onResume(); LookupJob.onChange(this::refresh); refresh(); }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }
    @Override protected void onDestroy() { super.onDestroy(); background.cancel(); naming.close(); }

    private void refresh() { background.latest(() -> GroupTiles.arrange(store.groups()), found -> { all = found; filter(); }); }

    private void filter() {
        String words = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        groups = new ArrayList<>();
        for (GroupSummary g : all) if (g.name.toLowerCase(Locale.ROOT).contains(words)) groups.add(g);
        tiles.notifyDataSetChanged();
    }

    private void addGroup(String typed) {
        String name = store.addGroup(typed);
        if (name != null) GroupTiles.open(this, name);
    }

    /** One tile for each group, then New group. */
    private final class Tiles extends BaseAdapter {
        @Override public int getCount() { return groups.size() + 1; }
        @Override public Object getItem(int i) { return i < groups.size() ? groups.get(i) : null; }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View v, ViewGroup parent) {
            if (v == null) {
                v = Ui.tile(GroupsActivity.this, parent);
                float scale = Math.max(1, getResources().getConfiguration().fontScale);
                v.setLayoutParams(new AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(Ui.dp(GroupsActivity.this, TILE_HEIGHT_DP) * scale)));
            }
            if (i < groups.size()) { GroupTiles.show(GroupsActivity.this, v, groups.get(i), false); return v; }
            GroupTiles.showPlain(v, R.drawable.new_tile, "+ " + getString(R.string.new_group), "");
            v.setOnClickListener(b -> naming.show());
            return v;
        }
    }
}
