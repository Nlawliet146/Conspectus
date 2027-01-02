package app.conspectus.ui;

import static org.junit.Assert.*;

import android.app.Activity;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h900dp")
public class LetterBarTest {
    private final List<String> picked = new ArrayList<>();
    private LetterBar bar;

    /** As a finger does. Other tests use it too. */
    public static void tap(LetterBar bar, char letter) { touch(bar, MotionEvent.ACTION_DOWN, letter); touch(bar, MotionEvent.ACTION_UP, letter); }
    private static void touch(LetterBar bar, int action, char letter) {
        float cell = (bar.getWidth() - bar.getPaddingLeft() - bar.getPaddingRight()) / (float) Letters.COUNT;
        MotionEvent e = MotionEvent.obtain(0, 0, action, bar.getPaddingLeft() + cell * (Letters.of(String.valueOf(letter)) + .5f), 1, 0);
        bar.dispatchTouchEvent(e);
        e.recycle();
    }

    @Before public void aBarWithThreeLetters() {
        Activity a = Robolectric.setupActivity(Activity.class);
        bar = new LetterBar(a, null);
        a.setContentView(bar);
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        boolean[] present = new boolean[Letters.COUNT];
        for (char c : new char[]{'B', 'M', 'S'}) present[Letters.of(String.valueOf(c))] = true;
        bar.show(present);
        bar.onPick(letter -> picked.add(Letters.label(letter)));
    }

    @Test public void slidingGoesFromLetterToLetterThatHasNames() {
        touch(bar, MotionEvent.ACTION_DOWN, 'A');
        for (char c = 'B'; c <= 'Z'; c++) touch(bar, MotionEvent.ACTION_MOVE, c);
        touch(bar, MotionEvent.ACTION_UP, 'Z');
        assertEquals(Arrays.asList("B", "M", "S"), picked);
    }

    @Test @Config(qualifiers = "w1280dp-h800dp") public void onATabletItStaysWithinReach() {
        bar.measure(View.MeasureSpec.makeMeasureSpec(1280, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(48, View.MeasureSpec.EXACTLY));
        assertEquals(560, bar.getMeasuredWidth());
    }

    @Test public void withoutNamesNothingHappens() {
        bar.show(new boolean[Letters.COUNT]);
        tap(bar, 'B');
        assertTrue(picked.isEmpty());
    }

    @Test public void aScreenReaderMovesItLikeASlider() {
        for (int i = 0; i < 2; i++) assertTrue(bar.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null));
        assertTrue(bar.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
        assertEquals(Arrays.asList("B", "M", "B"), picked);
        assertEquals("B", bar.getStateDescription().toString());
        assertFalse(bar.performAccessibilityAction(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD, null));
    }
}
