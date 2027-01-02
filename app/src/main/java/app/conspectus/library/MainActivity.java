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
import app.conspectus.ai.AnalystException;
import app.conspectus.backup.Backup;
import app.conspectus.lookup.DuplicateNotice;
import app.conspectus.lookup.LookupJob;
import app.conspectus.lookup.ReelInbox;
import app.conspectus.reels.GroupSummary;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettings;
import app.conspectus.settings.AiSettingsActivity;
import app.conspectus.settings.BackupActions;
import app.conspectus.settings.SettingsActivity;
import app.conspectus.tutorial.TutorialActivity;
import app.conspectus.ui.Background;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;
import java.util.List;

/** The home screen: paste a link, search, groups, and what was just saved. */
public final class MainActivity extends Activity {
    /** Shorter screens than this one scroll as a whole. Larger text needs a taller screen. */
    private static final int PINNED_FROM_DP = 740;
    private static final String LINK = "link", SEARCH = "search", MESSAGE = "message";
    private final ReelCards cards = new ReelCards(this, false);
    private final BackupActions backup = new BackupActions(this, this::refresh);
    private SqliteReels store;
    private LimitBox limitBox;
    private NameIndex index;
    private EditText link, search;
    private TextView linkMessage;
    private MosaicLayout mosaic;
    private final Background background = new Background();
    private List<GroupSummary> shownGroups; // null before the first time
    private boolean toldDamaged, opened, working; // working: the message is about something still going on

    /** What the library holds for this screen at one moment. */
    private static final class Found {
        final String words;
        final ReelOrder order;
        final List<GroupSummary> groups; // null while searching or going by name, when they are not shown
        final boolean damaged;
        Found(SqliteReels store, String words, boolean byName) {
            this.words = words;
            order = NameIndex.arrange(store.find(null, words), byName);
            groups = words.isEmpty() && !byName ? GroupTiles.arrange(store.groups()) : null;
            damaged = store.damaged(); // found by reading, so last
        }
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = SqliteReels.get(this);
        read("", false); // while the screen is still being built
        setContentView(R.layout.home);
        Ui.prepare(this);
        limitBox = new LimitBox(this);
        View top = addTop();
        Ui.wrapTyping(top);
        link = top.findViewById(R.id.link); search = top.findViewById(R.id.search);
        linkMessage = top.findViewById(R.id.linkMessage);
        mosaic = top.findViewById(R.id.mosaic);
        index = new NameIndex(this, cards, state, this::refresh);
        // In the middle it would run into Settings.
        if (Ui.largeText(this)) ((FrameLayout.LayoutParams) findViewById(R.id.appName).getLayoutParams()).gravity = Gravity.START | Gravity.CENTER_VERTICAL;
        findViewById(R.id.settings).setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        top.findViewById(R.id.saveLink).setOnClickListener(v -> saveLink());
        link.setOnEditorActionListener((v, action, key) -> { saveLink(); return true; });
        link.addTextChangedListener(new TextChange(() -> linkMessage.setVisibility(View.GONE)));
        search.addTextChangedListener(new TextChange(this::refresh));
        top.findViewById(R.id.instagram).setOnClickListener(v -> Instagram.open(this, Instagram.HOME));
        top.findViewById(R.id.practise).setOnClickListener(v -> startActivity(new Intent(this, TutorialActivity.class)));
        top.findViewById(R.id.restore).setOnClickListener(v -> backup.pickWhatToRestore());
        if (state != null) { link.setText(state.getString(LINK)); search.setText(state.getString(SEARCH)); }
        if (state == null && new AiSettings(this).introDue()) startActivity(new Intent(this, WelcomeActivity.class));
    }

    /** Android forgets what was typed in a list, and on short screens both boxes are in one. */
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(LINK, link.getText().toString()); out.putString(SEARCH, search.getText().toString());
        index.save(out);
        if (linkMessage.getVisibility() == View.VISIBLE && !working) out.putString(MESSAGE, linkMessage.getText().toString());
    }

    /** Last, because filling in the boxes hides the message. */
    @Override protected void onRestoreInstanceState(Bundle state) {
        super.onRestoreInstanceState(state);
        String message = state.getString(MESSAGE);
        if (message != null) tell(message);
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
        LookupJob.onChange(() -> { linkMessage.setVisibility(View.GONE); refresh(); limitBox.update(); showNotice(); });
        if (opened) refresh(); // the first time, onCreate has asked already
        opened = true;
        String missed = DuplicateNotice.takeMissed(this);
        if (missed != null) { if (index.on()) index.leave(); tell(missed); } // going by name hides the message
        limitBox.update();
        showNotice();
        background.run(() -> { if (store.lookupDue()) LookupJob.start(getApplicationContext()); });
    }
    @Override protected void onPause() { super.onPause(); LookupJob.onChange(null); }
    @Override protected void onDestroy() { super.onDestroy(); background.cancel(); limitBox.hide(); }

    @Override protected void onActivityResult(int request, int result, Intent data) { backup.picked(request, result, data); }

    @Override public void onBackPressed() {
        if (search.length() > 0) search.setText(""); else if (index.on()) index.leave(); else super.onBackPressed();
    }

    /** Without this line, only Settings would tell that the key or the backup needs the user. */
    private void showNotice() {
        boolean refused = new AiSettings(this).problem() == AnalystException.Reason.KEY_REFUSED;
        show(R.id.notice, refused || Backup.stopped(this));
        TextView notice = findViewById(R.id.notice);
        notice.setText(refused ? R.string.notice_key : R.string.notice_backup);
        notice.setOnClickListener(v -> startActivity(new Intent(this, refused ? AiSettingsActivity.class : SettingsActivity.class)));
    }

    private void saveLink() {
        String text = link.getText().toString();
        if (text.trim().isEmpty()) { tell(getString(R.string.need_link)); return; }
        ReelFiler.Shared s = ReelInbox.add(this, null, text);
        switch (s.outcome) {
            case NOT_A_REEL: tell(getString(R.string.bad_link)); return;
            case ALREADY_SAVED: link.setText(""); tell(DuplicateNotice.text(this, s.reel)); return;
            default: link.setText(""); tell(getString(s.reel.linkUnknown() ? R.string.checking_link : R.string.naming)); working = true; refresh();
        }
    }

    private void tell(String message) { working = false; linkMessage.setText(message); linkMessage.setVisibility(View.VISIBLE); }

    private void refresh() {
        String words = search.getText().toString().trim();
        read(words, index.on() && words.isEmpty());
    }
    private void read(String words, boolean byName) { background.latest(() -> new Found(store, words, byName), this::show); }

    private void show(Found f) {
        boolean searching = !f.words.isEmpty(), nothing = f.order.reels.isEmpty(), nothingSaved = nothing && !searching, nothingFound = nothing && searching;
        boolean byName = f.order.byName && !nothing, groups = f.groups != null && !nothing;
        cards.show(f.order.reels);
        index.show(f.order, searching);
        // While searching or going by name, the list gets the room.
        show(R.id.banner, !searching && !byName);
        show(R.id.search, !nothingSaved);
        show(R.id.mosaic, groups);
        show(R.id.heading, !nothing);
        show(R.id.firstReel, nothingSaved);
        show(R.id.empty, nothingFound);
        ((TextView) findViewById(R.id.heading)).setText(searching ? R.string.found : byName ? R.string.by_name : R.string.just_saved);
        if (groups && !f.groups.equals(shownGroups)) showGroups(f.groups);
        if (!nothingSaved) DuplicateNotice.askToNotify(this);
        if (f.damaged && !toldDamaged) tellDamaged();
    }

    private void show(int view, boolean visible) { findViewById(view).setVisibility(visible ? View.VISIBLE : View.GONE); }

    private void showGroups(List<GroupSummary> groups) {
        shownGroups = groups;
        int shown = Math.min(groups.size(), MosaicLayout.MAX_TILES - 1), hidden = groups.size() - shown;
        if (mosaic.getChildCount() > shown + 1) mosaic.removeViews(shown + 1, mosaic.getChildCount() - shown - 1);
        while (mosaic.getChildCount() <= shown) mosaic.addView(Ui.tile(this, mosaic));
        for (int i = 0; i < shown; i++) GroupTiles.show(this, mosaic.getChildAt(i), groups.get(i), i == 0);
        View more = mosaic.getChildAt(shown);
        GroupTiles.showPlain(more, R.drawable.more_tile, getText(R.string.more),
            hidden == 0 ? getString(R.string.all_groups) : getResources().getQuantityString(R.plurals.more_groups, hidden, hidden));
        more.setOnClickListener(v -> startActivity(new Intent(this, GroupsActivity.class)));
    }
}
