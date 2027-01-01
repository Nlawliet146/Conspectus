package app.conspectus.library;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.lookup.LookupJob;
import app.conspectus.lookup.ReelInbox;
import app.conspectus.reels.GroupSummary;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettingsActivity;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;
import java.util.List;

/** The home screen: paste a link, search, groups, and what was just saved. */
public final class MainActivity extends Activity {
    private final ReelCards cards = new ReelCards(this, false);
    private SqliteReels store;
    private LimitBox limitBox;
    private EditText link, search;
    private TextView linkMessage;
    private MosaicLayout mosaic;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.home);
        Ui.prepare(this);
        store = SqliteReels.get(this);
        limitBox = new LimitBox(this);
        View top = addTop();
        link = top.findViewById(R.id.link); search = top.findViewById(R.id.search);
        linkMessage = top.findViewById(R.id.linkMessage);
        mosaic = top.findViewById(R.id.mosaic);
        findViewById(R.id.ai).setOnClickListener(v -> startActivity(new Intent(this, AiSettingsActivity.class)));
        top.findViewById(R.id.saveLink).setOnClickListener(v -> saveLink());
        link.setOnEditorActionListener((v, action, key) -> { saveLink(); return true; });
        link.addTextChangedListener(new TextChange(() -> linkMessage.setVisibility(View.GONE)));
        search.addTextChangedListener(new TextChange(this::refresh));
    }

    /** Everything above the list stays still, unless the screen is too short for that. */
    private View addTop() {
        ListView list = findViewById(R.id.list);
        ViewGroup pinned = findViewById(R.id.pinnedTop);
        boolean pin = getResources().getBoolean(R.bool.pin_home_top);
        View top = getLayoutInflater().inflate(R.layout.home_top, pin ? pinned : list, false);
        if (pin) pinned.addView(top); else list.addHeaderView(top, null, false);
        list.setAdapter(cards);
        return top;
    }

    @Override protected void onResume() {
        super.onResume();
        LookupJob.onChange(() -> { refresh(); limitBox.update(); });
        refresh();
        limitBox.update();
        if (!store.waiting().isEmpty()) LookupJob.start(this);
    }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }
    @Override protected void onDestroy() { super.onDestroy(); limitBox.hide(); }

    @Override public void onBackPressed() {
        if (search.length() > 0) search.setText(""); else super.onBackPressed();
    }

    private void saveLink() {
        String text = link.getText().toString();
        if (text.trim().isEmpty()) { tell(getString(R.string.need_link)); return; }
        ReelFiler.Shared s = ReelInbox.add(this, null, text);
        switch (s.outcome) {
            case NOT_A_REEL: tell(getString(R.string.bad_link)); return;
            case ALREADY_SAVED: link.setText(""); tell(getString(R.string.already_saved, s.reel.group, s.reel.name)); return;
            default: link.setText(""); tell(getString(R.string.naming)); refresh();
        }
    }

    private void tell(String message) { linkMessage.setText(message); linkMessage.setVisibility(View.VISIBLE); }

    private void refresh() {
        String words = search.getText().toString().trim();
        boolean searching = !words.isEmpty();
        List<Reel> reels = store.find(null, words);
        cards.show(reels);
        boolean nothingSaved = reels.isEmpty() && !searching;
        // While searching, the results get the room.
        findViewById(R.id.banner).setVisibility(searching ? View.GONE : View.VISIBLE);
        mosaic.setVisibility(searching ? View.GONE : View.VISIBLE);
        if (!searching) showGroups(GroupTiles.arrange(store.groups()));
        TextView heading = findViewById(R.id.heading);
        heading.setVisibility(reels.isEmpty() ? View.GONE : View.VISIBLE);
        heading.setText(searching ? R.string.found : R.string.just_saved);
        findViewById(R.id.empty).setVisibility(reels.isEmpty() ? View.VISIBLE : View.GONE);
        ((TextView) findViewById(R.id.emptyTitle)).setText(nothingSaved ? R.string.empty_title : R.string.none_title);
        ((TextView) findViewById(R.id.emptyBody)).setText(nothingSaved ? R.string.empty_body : R.string.none_body);
    }

    private void showGroups(List<GroupSummary> groups) {
        mosaic.removeAllViews();
        int shown = Math.min(groups.size(), MosaicLayout.MAX_TILES - 1), hidden = groups.size() - shown;
        for (int i = 0; i < shown; i++) GroupTiles.show(this, addTile(), groups.get(i), i == 0);
        View more = addTile();
        GroupTiles.showPlain(more, R.drawable.more_tile, getText(R.string.more),
            hidden == 0 ? getString(R.string.all_groups) : getResources().getQuantityString(R.plurals.more_groups, hidden, hidden));
        more.setOnClickListener(v -> startActivity(new Intent(this, GroupsActivity.class)));
    }

    private View addTile() {
        View tile = getLayoutInflater().inflate(R.layout.tile, mosaic, false);
        mosaic.addView(tile);
        return tile;
    }
}
