package app.conspectus.library;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.widget.TextView;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.settings.AiSettings;
import app.conspectus.settings.LimitNotice;

/** Warns, once each time it happens, that Gemini stopped answering: usually because the day's free requests are used up. */
final class LimitBox {
    private final Activity activity;
    private final AiSettings settings;
    private Dialog box;

    LimitBox(Activity activity) { this.activity = activity; settings = new AiSettings(activity); }

    /** Shows the box while there is something to warn about, and closes it when Gemini works again. */
    void update() {
        if (settings.limitNotice() == 0) hide();
        else if (box == null) show();
    }

    private void show() {
        LimitNotice.clear(activity); // the box says the same
        box = new Dialog(activity, R.style.LimitBoxTheme);
        box.setContentView(R.layout.limit_box);
        if (settings.limitNotice() == AiSettings.UNKNOWN_RESET) ((TextView) box.findViewById(R.id.title)).setText(R.string.unavailable_title);
        box.findViewById(R.id.ok).setOnClickListener(v -> box.cancel());
        box.findViewById(R.id.limits).setOnClickListener(v -> { box.cancel(); openLimits(); });
        box.setOnCancelListener(d -> { settings.dismissLimitNotice(); box = null; });
        box.show();
    }

    private void openLimits() {
        try { activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(activity.getString(R.string.limit_page)))); }
        catch (ActivityNotFoundException none) { Toast.makeText(activity, R.string.no_open, Toast.LENGTH_LONG).show(); }
    }

    /** Closes the box without counting it as read, so that it returns after a rotation. */
    void hide() { if (box != null) { box.dismiss(); box = null; } }
}
