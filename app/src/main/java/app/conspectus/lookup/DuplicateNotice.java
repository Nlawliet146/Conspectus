package app.conspectus.lookup;

import android.Manifest;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import app.conspectus.ConspectusApp;
import app.conspectus.R;
import app.conspectus.reels.Reel;
import app.conspectus.sorting.GroupNames;

/** Says once that a reel was already saved: as a notification, or in the app when that is open or may not notify. */
public final class DuplicateNotice {
    private static final String CHANNEL = "already_saved", PREFS = "duplicates", MISSED = "missed", ASKED = "asked";
    /** A longer name would push the reels off the home screen. */
    private static final int MAX_NAME = 60;
    private static final int ID = 2; // the AI limit has 1
    private DuplicateNotice() {}

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    public static String text(Context c, Reel r) {
        String name = GroupNames.cut(r.name, MAX_NAME);
        return c.getString(R.string.already_saved, r.group, name.length() < r.name.length() ? name.trim() + "…" : name);
    }

    /** @return false when there is no notification, because the app is open or may not notify. Then the caller has to say it. */
    public static boolean post(Context c, Reel r) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        if (ConspectusApp.onScreen() || !m.areNotificationsEnabled()) return false;
        m.createNotificationChannel(new NotificationChannel(CHANNEL, c.getString(R.string.already_channel), NotificationManager.IMPORTANCE_HIGH));
        String where = c.getString(R.string.already_where, r.group, r.name);
        m.notify("" + r.id, ID, new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(c.getString(R.string.already_title))
            .setContentText(where)
            .setStyle(new Notification.BigTextStyle().bigText(where))
            .setContentIntent(PendingIntent.getActivity(c, 0, c.getPackageManager().getLaunchIntentForPackage(c.getPackageName()), PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .build());
        return true;
    }

    /** Keeps the message for the next time the app is opened. */
    static void keepForLater(Context c, Reel r) { prefs(c).edit().putString(MISSED, text(c, r)).apply(); }

    /** The message that could not be shown, once, or null. */
    public static String takeMissed(Context c) {
        String missed = prefs(c).getString(MISSED, null);
        if (missed != null) prefs(c).edit().remove(MISSED).apply();
        return missed;
    }

    /** Asks a single time, as the answer can be changed in the phone's settings. */
    public static void askToNotify(Activity a) {
        if (Build.VERSION.SDK_INT < 33 || a.getSystemService(NotificationManager.class).areNotificationsEnabled() || prefs(a).getBoolean(ASKED, false)) return;
        prefs(a).edit().putBoolean(ASKED, true).apply();
        a.requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 0);
    }
}
