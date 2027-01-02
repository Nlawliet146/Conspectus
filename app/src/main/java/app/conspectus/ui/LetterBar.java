package app.conspectus.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.SeekBar;
import android.widget.TextView;
import app.conspectus.R;
import java.util.Collections;
import java.util.function.IntConsumer;

/** A strip with every letter, to tap or to slide along. Letters that no name starts with are faint, and lead to the next one that has names. */
public final class LetterBar extends View {
    private static final int NONE = -1, MAX_TEXT_DP = 17, MAX_WIDTH_DP = 560, BUBBLE_DP = 60, BUBBLE_TEXT_DP = 32, BUBBLE_GAP_DP = 10;
    private static final float TEXT_PER_CELL = 1.25f; // the letters are narrow
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int ink, faint, accent;
    private final TextView bubble;
    private boolean[] present = new boolean[Letters.COUNT];
    private int touched = NONE, last = NONE;
    private IntConsumer picked = letter -> {};

    public LetterBar(Context c, AttributeSet a) {
        super(c, a);
        ink = c.getColor(R.color.ink); faint = c.getColor(R.color.letter_faint); accent = c.getColor(R.color.accent);
        paint.setTypeface(c.getResources().getFont(R.font.shoulders_bold));
        paint.setTextAlign(Paint.Align.CENTER);
        bubble = new TextView(c, null, 0, R.style.Tall_Title);
        bubble.setBackgroundResource(R.drawable.letter_bubble);
        bubble.setTextColor(c.getColor(R.color.on_accent));
        bubble.setTextSize(TypedValue.COMPLEX_UNIT_DIP, BUBBLE_TEXT_DP);
        bubble.setLetterSpacing(0); // would push a single letter out of the middle
        bubble.setGravity(Gravity.CENTER);
    }

    /** Called with each letter that the finger reaches. Only with letters that have names. */
    public void onPick(IntConsumer then) { picked = then; }

    /** @param present for each of the Letters, whether a name starts with it */
    public void show(boolean[] present) { this.present = present; invalidate(); }

    /** On a tablet the letters stay close together, within reach of a thumb. */
    @Override protected void onMeasure(int width, int height) {
        int room = MeasureSpec.getSize(width), most = Ui.dp(getContext(), MAX_WIDTH_DP);
        super.onMeasure(room > most ? MeasureSpec.makeMeasureSpec(most, MeasureSpec.EXACTLY) : width, height);
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        paint.setTextSize(Math.min(Ui.dp(getContext(), MAX_TEXT_DP), cell() * TEXT_PER_CELL));
        // Sliding from A or Z would otherwise be Android's own Back gesture.
        setSystemGestureExclusionRects(Collections.singletonList(new Rect(0, 0, w, h)));
    }
    private float cell() { return (getWidth() - getPaddingLeft() - getPaddingRight()) / (float) Letters.COUNT; }
    private float middle(int letter) { return getPaddingLeft() + cell() * (letter + .5f); }

    @Override protected void onDraw(Canvas c) {
        float baseline = (getHeight() - paint.ascent() - paint.descent()) / 2;
        for (int i = 0; i < Letters.COUNT; i++) {
            paint.setColor(i == touched ? accent : present[i] ? ink : faint);
            c.drawText(Letters.label(i), middle(i), baseline, paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                touch(e.getX());
                return true;
            case MotionEvent.ACTION_MOVE: touch(e.getX()); return true;
            case MotionEvent.ACTION_UP: performClick(); release(); return true;
            case MotionEvent.ACTION_CANCEL: release(); return true;
            default: return super.onTouchEvent(e);
        }
    }
    @Override public boolean performClick() { return super.performClick(); }

    private void touch(float x) {
        int under = Math.max(0, Math.min(Letters.COUNT - 1, (int) ((x - getPaddingLeft()) / cell())));
        int letter = next(under, 1);
        if (letter == NONE) letter = next(under, -1);
        if (letter == NONE || letter == touched) return;
        touched = letter;
        invalidate();
        showBubble();
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        pick(letter);
    }

    private void release() { touched = NONE; hideBubble(); invalidate(); }

    /** The nearest letter with names, from this one on. */
    private int next(int from, int step) {
        for (int i = from; i >= 0 && i < Letters.COUNT; i += step) if (present[i]) return i;
        return NONE;
    }

    private void pick(int letter) {
        last = letter;
        setStateDescription(Letters.label(letter));
        picked.accept(letter);
    }

    /** The finger hides the small letter, so a large one floats above it, over everything else. */
    private void showBubble() {
        ViewGroup window = (ViewGroup) getRootView();
        int size = Ui.dp(getContext(), BUBBLE_DP), exactly = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);
        int[] at = new int[2];
        getLocationInWindow(at);
        int left = at[0] + Math.max(0, Math.min(getWidth() - size, Math.round(middle(touched)) - size / 2));
        int top = at[1] - size - Ui.dp(getContext(), BUBBLE_GAP_DP);
        bubble.setText(Letters.label(touched));
        bubble.measure(exactly, exactly);
        bubble.layout(left, top, left + size, top + size);
        if (bubble.getParent() == null) window.getOverlay().add(bubble);
    }
    private void hideBubble() { if (bubble.getParent() != null) ((ViewGroup) bubble.getParent()).removeView(bubble); }
    @Override protected void onDetachedFromWindow() { hideBubble(); super.onDetachedFromWindow(); }

    /** For a screen reader this is a slider, which moves from one letter with names to the next. */
    @Override public CharSequence getAccessibilityClassName() { return SeekBar.class.getName(); }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
        super.onInitializeAccessibilityNodeInfo(info);
        if (next(last + 1, 1) != NONE) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
        if (next(last - 1, -1) != NONE) info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
    }
    @Override public boolean performAccessibilityAction(int action, Bundle arguments) {
        boolean forward = action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, back = action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
        if (!forward && !back) return super.performAccessibilityAction(action, arguments);
        int letter = forward ? next(last + 1, 1) : next(last - 1, -1);
        if (letter == NONE) return false;
        pick(letter);
        return true;
    }
}
