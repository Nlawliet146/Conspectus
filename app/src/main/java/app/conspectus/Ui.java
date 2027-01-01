package app.conspectus;

import android.app.Activity;
import android.content.Context;
import android.graphics.Insets;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.TextView;

final class Ui {
    private Ui() {}
    static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** Android 15+ draws apps behind the system bars, so keep content clear of them and the keyboard. */
    static void fitSystemBars(Activity a) {
        if (Build.VERSION.SDK_INT < 35) return;
        a.findViewById(R.id.root).setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets in) {
                Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            }
        });
    }

    static TextView chip(Context c, String text, boolean selected) {
        TextView t = new TextView(c);
        t.setText(text);
        t.setTextSize(15);
        t.setTextColor(c.getColorStateList(R.color.chip_text));
        t.setBackgroundResource(R.drawable.chip);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 48));
        t.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        t.setSelected(selected);
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }
}
