package app.conspectus.library;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import app.conspectus.R;
import app.conspectus.ui.Ui;

/** Three columns. The first tile takes two of them and two rows, and up to five more fill the places around it in order.
 * The last one stretches to the end of the bottom row, so that no hole is left. */
public final class MosaicLayout extends ViewGroup {
    private static final int COLUMNS = 3, GAP_DP = 8;
    private static final int[][] PLACES = {{0, 0}, {2, 0}, {2, 1}, {0, 2}, {1, 2}, {2, 2}}; // column, row
    static final int MAX_TILES = PLACES.length;
    private final int gap;
    private final float row;

    public MosaicLayout(Context c, AttributeSet a) {
        super(c, a);
        gap = Ui.dp(c, GAP_DP);
        row = c.getResources().getDimension(R.dimen.tile_row) * Math.max(1, c.getResources().getConfiguration().fontScale);
    }

    private int rows() { return getChildCount() == 0 ? 0 : Math.max(2, PLACES[getChildCount() - 1][1] + 1); }
    private int columns(int child) {
        if (child == 0) return 2;
        int[] place = PLACES[child];
        return child == getChildCount() - 1 && place[1] == 2 ? COLUMNS - place[0] : 1;
    }
    private static int rows(int child) { return child == 0 ? 2 : 1; }
    private float column(int width) { return (width - gap * (COLUMNS - 1f)) / COLUMNS; }

    @Override protected void onMeasure(int ws, int hs) {
        int width = MeasureSpec.getSize(ws), rows = rows();
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(exactly(length(column(width), columns(i))), exactly(length(row, rows(i))));
        }
        setMeasuredDimension(width, rows == 0 ? 0 : Math.round(length(row, rows)));
    }
    private float length(float one, int n) { return one * n + gap * (n - 1); }
    private static int exactly(float size) { return MeasureSpec.makeMeasureSpec(Math.round(size), MeasureSpec.EXACTLY); }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            int x = Math.round(PLACES[i][0] * (column(r - l) + gap)), y = Math.round(PLACES[i][1] * (row + gap));
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) x = r - l - x - v.getMeasuredWidth();
            v.layout(x, y, x + v.getMeasuredWidth(), y + v.getMeasuredHeight());
        }
    }
}
