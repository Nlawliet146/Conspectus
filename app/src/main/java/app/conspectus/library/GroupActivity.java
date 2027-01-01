package app.conspectus.library;

import android.app.Activity;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.GroupColors;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;
import java.util.List;

/** The reels of one group. */
public final class GroupActivity extends Activity {
    static final String GROUP = "group";
    private final ReelCards cards = new ReelCards(this, true);
    private SqliteReels store;
    private String group;
    private EditText search;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.group);
        Ui.prepare(this);
        store = SqliteReels.get(this);
        group = getIntent().getStringExtra(GROUP);
        search = findViewById(R.id.search);
        search.setHint(getString(R.string.search_in, group));
        search.addTextChangedListener(new TextChange(this::refresh));
        ((ListView) findViewById(R.id.list)).setAdapter(cards);
        findViewById(R.id.remove).setOnClickListener(v -> { store.removeGroup(group); finish(); });
    }

    @Override protected void onResume() { super.onResume(); LookupJob.onChange(this::refresh); refresh(); }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }

    private void refresh() {
        String words = search.getText().toString().trim();
        List<Reel> reels = store.find(group, words);
        cards.show(reels);
        boolean nothing = reels.isEmpty(), searching = !words.isEmpty();
        // The title counts the whole group, not the search results.
        if (!searching) showTitle(reels.size());
        findViewById(R.id.empty).setVisibility(nothing ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.emptyTitle)).setText(searching ? R.string.none_title : R.string.no_reels);
        ((TextView) findViewById(R.id.emptyBody)).setText(searching ? R.string.none_body : R.string.group_empty_body);
        boolean own = !Groups.builtIn().contains(group) && !group.equals(Groups.UNSORTED);
        findViewById(R.id.remove).setVisibility(nothing && !searching && own ? View.VISIBLE : View.GONE);
    }

    private void showTitle(int count) {
        SpannableString s = new SpannableString(group + " " + count);
        s.setSpan(new ForegroundColorSpan(GroupColors.tint(this, group)), group.length() + 1, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ((TextView) findViewById(R.id.title)).setText(s);
    }
}
