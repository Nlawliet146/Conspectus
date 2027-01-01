package app.conspectus.ui;

import app.conspectus.R;
import android.app.Activity;
import android.content.Context;
import android.graphics.Insets;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class Ui {
    private static final int MAX_TYPED_LINES = 3;
    private static final float LARGE_TEXT = 1.5f;
    private Ui() {}
    /** Used until the app or the user finds something better. */
    public static String defaultName(Context c) {
        return c.getString(R.string.default_name, DateUtils.formatDateTime(c, System.currentTimeMillis(),
            DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_ABBREV_MONTH | DateUtils.FORMAT_NO_YEAR));
    }
    /** Text so large that things side by side no longer fit. */
    public static boolean largeText(Context c) { return c.getResources().getConfiguration().fontScale >= LARGE_TEXT; }
    public static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    /** What every screen shares: the background, the Back button if it has one, and room for the system bars. */
    public static void prepare(Activity a) {
        View root = a.findViewById(R.id.root), back = a.findViewById(R.id.back);
        root.setBackground(new CrissCross(a.getColor(R.color.bg), a.getColor(R.color.texture), a.getResources().getDisplayMetrics().density));
        if (back != null) back.setOnClickListener(v -> a.finish());
        wrapTyping(root);
        fitSystemBars(root);
    }

    /** Long text in a one-line field goes on to the next line instead of sliding sideways. Enter still does not add a line. */
    public static void wrapTyping(View v) {
        if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) wrapTyping(((ViewGroup) v).getChildAt(i));
        if (!(v instanceof EditText) || !((EditText) v).isSingleLine()) return;
        ((EditText) v).setHorizontallyScrolling(false);
        ((EditText) v).setMaxLines(MAX_TYPED_LINES);
    }

    /** Android 15+ draws apps behind the system bars, so keep content clear of them and the keyboard. */
    private static void fitSystemBars(View root) {
        if (Build.VERSION.SDK_INT < 35) return;
        root.setOnApplyWindowInsetsListener((v, in) -> {
            Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsets.CONSUMED;
        });
    }

    /** An empty tile of the kind that stands for a group. */
    public static View tile(Activity a, ViewGroup parent) {
        View tile = a.getLayoutInflater().inflate(R.layout.tile, parent, false);
        if (!largeText(a)) return tile;
        // The number goes under the name, which would have no room beside it.
        ((LinearLayout) tile.findViewById(R.id.tileHeading)).setOrientation(LinearLayout.VERTICAL);
        tile.findViewById(R.id.name).getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;
        ((LinearLayout.LayoutParams) tile.findViewById(R.id.count).getLayoutParams()).setMarginStart(0);
        return tile;
    }

    /** A chip that is filled with the accent colour when it is the chosen one. */
    public static TextView choice(Context c, String text, boolean chosen, int textColor, int fill, int edge) {
        int accent = c.getColor(R.color.accent);
        TextView t = chosen ? chip(c, text, c.getColor(R.color.on_accent), accent, accent) : chip(c, text, textColor, fill, edge);
        t.setSelected(chosen);
        return t;
    }

    public static TextView chip(Context c, String text, int textColor, int fill, int edge) {
        TextView t = new TextView(c, null, 0, R.style.Tall);
        t.setText(text);
        t.setTextSize(15);
        t.setTextColor(textColor);
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(fill);
        shape.setCornerRadius(dp(c, 12));
        shape.setStroke(dp(c, 1), edge);
        t.setBackground(shape);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 44));
        t.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8));
        t.setFocusable(true);
        return t;
    }
}
