package app.conspectus.tutorial;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import app.conspectus.R;
import app.conspectus.ui.Ui;

/** Dims everything except one part of the screen, and takes the taps so that the practice screen behind it does nothing. */
public final class Spotlight extends View {
    private static final int RADIUS_DP = 17, RING_DP = 3;
    private final RectF lit = new RectF();
    private final Path dim = new Path();
    private final Paint shade = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean ringed, letThrough;
    private Runnable missed = () -> {};

    public Spotlight(Context c, AttributeSet a) {
        super(c, a);
        shade.setColor(c.getColor(R.color.tutorial_dim));
        ring.setColor(c.getColor(R.color.tutorial_ring));
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(Ui.dp(c, RING_DP));
    }

    /** @param ringed whether the lit part asks for a tap  @param letThrough whether taps on it reach the view behind */
    void light(RectF area, boolean ringed, boolean letThrough) {
        lit.set(area);
        this.ringed = ringed; this.letThrough = letThrough;
        float r = radius();
        dim.reset();
        dim.setFillType(Path.FillType.EVEN_ODD);
        // Far larger than this view, to reach behind the system bars too.
        int beyond = getResources().getDisplayMetrics().heightPixels + getResources().getDisplayMetrics().widthPixels;
        dim.addRect(-beyond, -beyond, 2 * beyond, 2 * beyond, Path.Direction.CW);
        dim.addRoundRect(lit, r, r, Path.Direction.CW);
        invalidate();
    }
    private float radius() { return Math.min(Ui.dp(getContext(), RADIUS_DP), Math.min(lit.width(), lit.height()) / 2); }

    void onMissed(Runnable then) { missed = then; }

    @Override protected void onDraw(Canvas c) {
        c.drawPath(dim, shade);
        if (ringed) c.drawRoundRect(lit, radius(), radius(), ring);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        boolean inside = lit.contains(e.getX(), e.getY());
        if (inside && letThrough) return false;
        if (e.getActionMasked() != MotionEvent.ACTION_UP) return true;
        if (inside && ringed) performClick(); else if (ringed || letThrough) missed.run();
        return true;
    }
    @Override public boolean performClick() { return super.performClick(); }

    /** Says "not there" without words. */
    static void shake(View v) {
        float by = Ui.dp(v.getContext(), 7);
        ObjectAnimator.ofFloat(v, View.TRANSLATION_X, 0, -by, by, -by, 0).setDuration(350).start();
    }
}
