package app.conspectus;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Application;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import app.conspectus.backup.BackupJob;
import app.conspectus.capture.ShareActivity;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettings;

/** Knows whether the user is looking at the app right now. */
public final class ConspectusApp extends Application implements Application.ActivityLifecycleCallbacks {
    private static volatile int visible;

    public static boolean onScreen() { return visible > 0; }

    @Override public void onCreate() {
        super.onCreate();
        registerActivityLifecycleCallbacks(this);
        SqliteReels.get(this).onChange(() -> BackupJob.libraryChanged(this));
        BackupJob.start(this); // a restart of the phone forgets planned jobs
    }

    /** Tablets show the app upright only, as its owner wants. Phones are not limited. A share or a shared screen ignores this. */
    @SuppressLint("SourceLockedOrientationActivity")
    @Override public void onActivityPreCreated(Activity a, Bundle b) {
        if (!(a instanceof ShareActivity) && a.getResources().getBoolean(R.bool.tablet)) a.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
    }

    // The share step shows nothing, so the user is still in Instagram.
    @Override public void onActivityStarted(Activity a) {
        if (a instanceof ShareActivity) return;
        if (visible++ == 0 && new AiSettings(this).out()) new Thread(() -> LookupJob.tryAiAgain(this), "ask-again").start();
    }
    @Override public void onActivityStopped(Activity a) { if (!(a instanceof ShareActivity)) visible--; }
    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityResumed(Activity a) {}
    @Override public void onActivityPaused(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    @Override public void onActivityDestroyed(Activity a) {}
}
