package app.conspectus.settings;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import app.conspectus.R;

/** Tells the user that the day's free AI requests are used up, when the app is not on screen to show it. */
public final class LimitNotice {
    private static final String CHANNEL = "ai_limit";
    private static final int ID = 1;
    private LimitNotice() {}

    /** @param open opens the app */
    public static void post(Context c, Intent open) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager m = c.getSystemService(NotificationManager.class);
        m.createNotificationChannel(new NotificationChannel(CHANNEL, c.getString(R.string.limit_channel), NotificationManager.IMPORTANCE_DEFAULT));
        String text = c.getString(R.string.limit_text);
        Intent limits = new Intent(Intent.ACTION_VIEW, Uri.parse(c.getString(R.string.limit_page)));
        m.notify(ID, new Notification.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(c.getString(R.string.limit_title))
            .setContentText(text)
            .setStyle(new Notification.BigTextStyle().bigText(text))
            .setContentIntent(PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE))
            .addAction(new Notification.Action.Builder(null, c.getString(R.string.limit_see), PendingIntent.getActivity(c, 1, limits, PendingIntent.FLAG_IMMUTABLE)).build())
            .setAutoCancel(true)
            .build());
    }

    public static void clear(Context c) { c.getSystemService(NotificationManager.class).cancel(ID); }
}
