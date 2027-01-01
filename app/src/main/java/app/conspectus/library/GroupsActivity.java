package app.conspectus.library;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.method.LinkMovementMethod;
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
import app.conspectus.ui.NewGroupDialog;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Every group, and the place to add one. */
public final class GroupsActivity extends Activity {
    private static final int TILE_HEIGHT_DP = 104;
    private final Tiles tiles = new Tiles();
    private SqliteReels store;
    private EditText search;
    private List<GroupSummary> groups = new ArrayList<>();

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.groups);
        Ui.prepare(this);
        ((TextView) findViewById(R.id.title)).setText(R.string.all_groups);
        store = SqliteReels.get(this);
        search = findViewById(R.id.search);
        search.addTextChangedListener(new TextChange(this::refresh));
        ((GridView) findViewById(R.id.grid)).setAdapter(tiles);
        findViewById(R.id.credits).setOnClickListener(v -> showCredits());
    }

    @Override protected void onResume() { super.onResume(); LookupJob.onChange(this::refresh); refresh(); }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }

    private void refresh() {
        String words = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        groups = new ArrayList<>();
        for (GroupSummary g : GroupTiles.arrange(store.groups())) if (g.name.toLowerCase(Locale.ROOT).contains(words)) groups.add(g);
        tiles.notifyDataSetChanged();
    }

    private void addGroup(String typed) {
        String name = store.addGroup(typed);
        if (name != null) GroupTiles.open(this, name);
    }

    private void showCredits() {
        AlertDialog d = new AlertDialog.Builder(this).setTitle(R.string.credits).setMessage(getText(R.string.credits_body)).setPositiveButton(R.string.ok, null).show();
        ((TextView) d.findViewById(android.R.id.message)).setMovementMethod(LinkMovementMethod.getInstance());
    }

    /** One tile for each group, then New group. */
    private final class Tiles extends BaseAdapter {
        @Override public int getCount() { return groups.size() + 1; }
        @Override public Object getItem(int i) { return i < groups.size() ? groups.get(i) : null; }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View v, ViewGroup parent) {
            if (v == null) {
                v = getLayoutInflater().inflate(R.layout.tile, parent, false);
                float scale = Math.max(1, getResources().getConfiguration().fontScale);
                v.setLayoutParams(new AbsListView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(Ui.dp(GroupsActivity.this, TILE_HEIGHT_DP) * scale)));
            }
            if (i < groups.size()) { GroupTiles.show(GroupsActivity.this, v, groups.get(i), false); return v; }
            GroupTiles.showPlain(v, R.drawable.new_tile, "+ " + getString(R.string.new_group), "");
            v.setOnClickListener(b -> NewGroupDialog.show(GroupsActivity.this, GroupsActivity.this::addGroup));
            return v;
        }
    }
}
