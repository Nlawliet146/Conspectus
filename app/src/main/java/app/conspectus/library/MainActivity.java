package app.conspectus.library;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.lookup.LookupJob;
import app.conspectus.lookup.ReelInbox;
import app.conspectus.reels.GroupSummary;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettings;
import app.conspectus.settings.BackupActions;
import app.conspectus.settings.SettingsActivity;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;
import java.util.List;

/** The home screen: paste a link, search, groups, and what was just saved. */
public final class MainActivity extends Activity {
    /** Shorter screens than this one scroll as a whole. Larger text needs a taller screen. */
    private static final int PINNED_FROM_DP = 740;
    private final ReelCards cards = new ReelCards(this, false);
    private final BackupActions backup = new BackupActions(this, this::refresh);
    private SqliteReels store;
    private LimitBox limitBox;
    private EditText link, search;
    private TextView linkMessage;
    private MosaicLayout mosaic;
    private boolean toldDamaged;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.home);
        Ui.prepare(this);
        store = SqliteReels.get(this);
        limitBox = new LimitBox(this);
        View top = addTop();
        Ui.wrapTyping(top);
        link = top.findViewById(R.id.link); search = top.findViewById(R.id.search);
        linkMessage = top.findViewById(R.id.linkMessage);
        mosaic = top.findViewById(R.id.mosaic);
        // In the middle it would run into Settings.
        if (Ui.largeText(this)) ((FrameLayout.LayoutParams) findViewById(R.id.appName).getLayoutParams()).gravity = Gravity.START | Gravity.CENTER_VERTICAL;
        findViewById(R.id.settings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        top.findViewById(R.id.saveLink).setOnClickListener(v -> saveLink());
        link.setOnEditorActionListener((v, action, key) -> { saveLink(); return true; });
        link.addTextChangedListener(new TextChange(() -> linkMessage.setVisibility(View.GONE)));
        search.addTextChangedListener(new TextChange(this::refresh));
        top.findViewById(R.id.instagram).setOnClickListener(v -> Instagram.open(this, Instagram.HOME));
        top.findViewById(R.id.restore).setOnClickListener(v -> backup.pickWhatToRestore());
        if (state == null && new AiSettings(this).introDue()) startActivity(new Intent(this, WelcomeActivity.class));
    }

    /** Shown at every start until it is settled, because automatic backups wait for it. */
    private void tellDamaged() {
        toldDamaged = true;
        new AlertDialog.Builder(this).setTitle(R.string.damaged_title).setMessage(R.string.damaged_body)
            .setPositiveButton(R.string.restore, (d, w) -> backup.pickWhatToRestore())
            .setNegativeButton(R.string.not_now, null).show();
    }

    /** Everything above the list stays still, unless that would leave too little room for the reels. */
    private View addTop() {
        ListView list = findViewById(R.id.list);
        ViewGroup pinned = findViewById(R.id.pinnedTop);
        Configuration screen = getResources().getConfiguration();
        boolean pin = screen.screenHeightDp >= PINNED_FROM_DP * Math.max(1, screen.fontScale);
        View top = getLayoutInflater().inflate(R.layout.home_top, pin ? pinned : list, false);
        if (pin) pinned.addView(top); else list.addHeaderView(top, null, false);
        list.setAdapter(cards);
        return top;
    }

    @Override protected void onResume() {
        super.onResume();
        LookupJob.onChange(() -> { linkMessage.setVisibility(View.GONE); refresh(); limitBox.update(); });
        refresh();
        if (store.damaged() && !toldDamaged) tellDamaged(); // found by reading, so not before refresh
        limitBox.update();
        if (!store.waiting().isEmpty()) LookupJob.start(this);
    }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }
    @Override protected void onDestroy() { super.onDestroy(); limitBox.hide(); }

    @Override protected void onActivityResult(int request, int result, Intent data) { backup.picked(request, result, data); }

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
        boolean nothingSaved = reels.isEmpty() && !searching, nothingFound = reels.isEmpty() && searching;
        // While searching, the results get the room.
        show(R.id.banner, !searching);
        show(R.id.search, !nothingSaved);
        show(R.id.mosaic, !searching && !nothingSaved);
        show(R.id.heading, !reels.isEmpty());
        show(R.id.firstReel, nothingSaved);
        show(R.id.empty, nothingFound);
        ((TextView) findViewById(R.id.heading)).setText(searching ? R.string.found : R.string.just_saved);
        if (!searching) showGroups(GroupTiles.arrange(store.groups()));
    }

    private void show(int view, boolean visible) { findViewById(view).setVisibility(visible ? View.VISIBLE : View.GONE); }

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
        View tile = GroupTiles.inflate(this, mosaic);
        mosaic.addView(tile);
        return tile;
    }
}
