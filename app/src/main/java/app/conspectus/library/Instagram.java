package app.conspectus.library;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;
import app.conspectus.R;

/** Opens Instagram pages in the Instagram app, or in the browser when it is not installed. */
final class Instagram {
    static final String HOME = "https://www.instagram.com/";
    private static final String APP = "com.instagram.android";
    private Instagram() {}

    static void open(Activity from, String url) {
        Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            from.startActivity(new Intent(view).setPackage(APP));
        } catch (ActivityNotFoundException noInstagram) {
            try { from.startActivity(view); }
            catch (ActivityNotFoundException none) { Toast.makeText(from, R.string.no_open, Toast.LENGTH_LONG).show(); }
        }
    }
}
