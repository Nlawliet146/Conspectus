package app.conspectus.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

/** Lays children out in rows and wraps, for group chips. */
public final class FlowLayout extends ViewGroup {
    private final int gap;
    public FlowLayout(Context c, AttributeSet a) { super(c, a); gap = Ui.dp(c, 8); }

    @Override protected void onMeasure(int ws, int hs) {
        int width = MeasureSpec.getSize(ws);
        for (int i = 0; i < getChildCount(); i++)
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST), MeasureSpec.UNSPECIFIED);
        setMeasuredDimension(width, place(width, false));
    }
    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) { place(r - l, true); }

    private int place(int width, boolean layout) {
        int x = 0, y = 0, row = 0;
        boolean rtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
        for (int i = 0; i < getChildCount(); i++) {
            View v = getChildAt(i);
            int w = v.getMeasuredWidth(), h = v.getMeasuredHeight();
            if (x > 0 && x + w > width) { x = 0; y += row + gap; row = 0; }
            if (layout) { int left = rtl ? width - x - w : x; v.layout(left, y, left + w, y + h); }
            x += w + gap;
            row = Math.max(row, h);
        }
        return y + row;
    }
}
