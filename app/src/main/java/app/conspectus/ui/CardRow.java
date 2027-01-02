package app.conspectus.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import app.conspectus.R;

/** One line of a list of reels: a single card on a phone, two beside each other on a tablet. */
public final class CardRow extends LinearLayout {
    private static final int HALF_GAP_DP = 4;

    public CardRow(Context c) {
        super(c);
        setBaselineAligned(false);
        int columns = columns(c), halfGap = Ui.dp(c, HALF_GAP_DP);
        for (int i = 0; i < columns; i++) {
            View card = LayoutInflater.from(c).inflate(R.layout.row, this, false);
            card.setPadding(i == 0 ? card.getPaddingLeft() : halfGap, card.getPaddingTop(), i == columns - 1 ? card.getPaddingRight() : halfGap, card.getPaddingBottom());
            addView(card, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        }
    }

    /** Large text needs the whole width. */
    public static int columns(Context c) { return Ui.largeText(c) ? 1 : c.getResources().getInteger(R.integer.reel_columns); }

    /** Keeps the places after the last reel empty, so that its card does not stretch. */
    public void use(int cards) { for (int i = 0; i < getChildCount(); i++) getChildAt(i).setVisibility(i < cards ? VISIBLE : INVISIBLE); }
}
