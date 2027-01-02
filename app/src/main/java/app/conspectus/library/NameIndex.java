package app.conspectus.library;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowInsets;
import android.widget.ListView;
import app.conspectus.R;
import app.conspectus.reels.ListedReel;
import app.conspectus.ui.LetterBar;
import java.util.List;

/** The letters under a list of reels. Touching one sorts the list by name and goes there, until the user asks for newest first again. */
final class NameIndex {
    private static final String ON = "by_name";
    private static final int NONE = -1;
    private final ListView list;
    private final ReelCards cards;
    private final LetterBar bar;
    private final View newestFirst;
    private final Runnable refresh;
    private ReelOrder shown;
    private boolean on, useful;
    private int wanted = NONE; // a letter to go to once the list is sorted

    /** @param cards what the list shows  @param refresh reads the reels again and ends in show() */
    NameIndex(Activity a, ReelCards cards, Bundle state, Runnable refresh) {
        this.cards = cards;
        list = a.findViewById(R.id.list); bar = a.findViewById(R.id.letters); newestFirst = a.findViewById(R.id.newestFirst);
        this.refresh = refresh;
        on = state != null && state.getBoolean(ON);
        bar.onPick(this::goTo);
        newestFirst.setOnClickListener(v -> leave());
        list.getViewTreeObserver().addOnGlobalLayoutListener(this::showBar); // opening the keyboard changes the layout
    }

    void save(Bundle out) { out.putBoolean(ON, on); }
    boolean on() { return on; }

    /** May be slow in a large library, so not for the main thread. */
    static ReelOrder arrange(List<ListedReel> newestFirst, boolean byName) { return byName ? ReelOrder.byName(newestFirst) : ReelOrder.newestFirst(newestFirst); }

    /** Call after the list has the reels. Search results are few, so they need no letters. */
    void show(ReelOrder order, boolean searching) {
        shown = order;
        if (order.byName && order.reels.isEmpty()) on = false; // nothing left to sort
        bar.show(order.letters());
        useful = !searching && !order.reels.isEmpty();
        showBar();
        newestFirst.setVisibility(order.byName && on ? View.VISIBLE : View.GONE);
        if (order.byName && wanted != NONE) onceLaidOut(() -> { if (wanted != NONE) goTo(wanted); });
    }

    /** The keyboard leaves too little room for the letters, above all on a phone held sideways. */
    private void showBar() {
        WindowInsets window = list.getRootWindowInsets();
        boolean typing = window != null && window.isVisible(WindowInsets.Type.ime());
        bar.setVisibility(useful && !typing ? View.VISIBLE : View.GONE);
    }

    void leave() {
        on = false;
        wanted = NONE;
        list.setSelection(0);
        refresh.run();
    }

    /** A list that gets a new size at the same time, because the room above it changes, would forget where to go. */
    private void onceLaidOut(Runnable then) {
        list.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override public boolean onPreDraw() {
                list.getViewTreeObserver().removeOnPreDrawListener(this);
                then.run();
                return false; // draws only once it is there
            }
        });
        list.invalidate();
    }

    private void goTo(int letter) {
        wanted = letter;
        if (!on) { on = true; refresh.run(); }
        if (!shown.byName) return; // still being sorted
        wanted = NONE;
        int place = shown.first(letter);
        if (place < 0) return; // its last reel has just gone
        list.smoothScrollBy(0, 0); // stops a list that is still rolling
        list.setSelectionFromTop(list.getHeaderViewsCount() + cards.row(place), list.getVerticalFadingEdgeLength()); // below where the list fades
    }
}
