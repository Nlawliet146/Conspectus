package app.conspectus.library;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.SqliteReels;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.Background;
import app.conspectus.ui.GroupColors;
import app.conspectus.ui.GroupNameDialog;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;

/** The reels of one group. */
public final class GroupActivity extends Activity {
    static final String GROUP = "group";
    private final ReelCards cards = new ReelCards(this, true);
    private final Background background = new Background();
    private SqliteReels store;
    private String group;
    private EditText search;
    private GroupNameDialog naming;
    private NameIndex index;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.group);
        Ui.prepare(this);
        store = SqliteReels.get(this);
        group = getIntent().getStringExtra(GROUP);
        search = findViewById(R.id.search);
        search.addTextChangedListener(new TextChange(this::refresh));
        ((ListView) findViewById(R.id.list)).setAdapter(cards);
        index = new NameIndex(this, cards, state, this::refresh);
        showName();
        naming = GroupNameDialog.toEdit(this, () -> group, this::rename, this::askDelete);
        showEdit();
        naming.restore(state);
    }

    @Override protected void onSaveInstanceState(Bundle out) { super.onSaveInstanceState(out); naming.save(out); index.save(out); }

    @Override protected void onResume() { super.onResume(); LookupJob.onChange(this::refresh); refresh(); }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }
    @Override protected void onDestroy() { super.onDestroy(); background.cancel(); naming.close(); }

    private void refresh() {
        String words = search.getText().toString().trim(), of = group;
        boolean searching = !words.isEmpty(), byName = index.on() && !searching;
        background.latest(() -> NameIndex.arrange(store.find(of, words), byName), reels -> show(reels, searching));
    }

    private void show(ReelOrder order, boolean searching) {
        cards.show(order.reels);
        index.show(order, searching);
        boolean nothing = order.reels.isEmpty();
        findViewById(R.id.byName).setVisibility(order.byName && !nothing ? View.VISIBLE : View.GONE);
        // The title counts the whole group, not the search results.
        if (!searching) showCount(order.reels.size());
        findViewById(R.id.empty).setVisibility(nothing ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.emptyTitle)).setText(searching ? R.string.none_title : R.string.no_reels);
        ((TextView) findViewById(R.id.emptyBody)).setText(searching ? R.string.none_body : R.string.group_empty_body);
    }

    private void showName() {
        search.setHint(getString(R.string.search_in, group));
        ((TextView) findViewById(R.id.title)).setText(group);
    }

    private void showCount(int count) {
        TextView number = findViewById(R.id.titleCount);
        number.setText(String.valueOf(count));
        number.setTextColor(GroupColors.tint(this, group));
        number.setVisibility(View.VISIBLE);
    }

    /** To sort is the app's own, so it keeps its name. */
    private void showEdit() {
        if (group.equals(Groups.UNSORTED)) return;
        TextView edit = findViewById(R.id.action);
        edit.setText(R.string.edit);
        edit.setContentDescription(getString(R.string.edit_group));
        edit.setVisibility(View.VISIBLE);
        edit.setOnClickListener(v -> naming.show());
    }

    private void rename(String typed) {
        String name = store.renameGroup(group, typed);
        if (name == null) return;
        GroupColors.renamed(this, group, name);
        group = name;
        getIntent().putExtra(GROUP, name); // for when the phone is turned
        showName();
        search.setText("");
        refresh();
    }

    private void askDelete() {
        new AlertDialog.Builder(this).setTitle(getString(R.string.delete_group_ask, group)).setMessage(R.string.delete_group_body)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete, (d, w) -> { store.deleteGroup(group); GroupColors.deleted(this, group); finish(); }).show();
    }
}
