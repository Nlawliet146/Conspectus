package app.conspectus.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.LinearLayout;
import app.conspectus.R;

/** A column that stays narrow in the middle of a tablet, where fields and buttons as wide as the screen are hard to read. */
public final class CenteredColumn extends LinearLayout {
    private static final int MAX_WIDTH_DP = 600;
    private final int start, end; // the padding from the layout

    public CenteredColumn(Context c, AttributeSet a) {
        super(c, a);
        start = getPaddingLeft(); end = getPaddingRight();
    }

    @Override protected void onMeasure(int width, int height) {
        if (getResources().getBoolean(R.bool.tablet)) {
            int spare = Math.max(0, MeasureSpec.getSize(width) - Ui.dp(getContext(), MAX_WIDTH_DP)) / 2;
            setPadding(start + spare, getPaddingTop(), end + spare, getPaddingBottom());
        }
        super.onMeasure(width, height);
    }
}
