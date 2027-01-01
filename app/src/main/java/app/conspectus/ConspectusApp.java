package app.conspectus;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import app.conspectus.capture.ShareActivity;

/** Knows whether the user is looking at the app right now. */
public final class ConspectusApp extends Application implements Application.ActivityLifecycleCallbacks {
    private static volatile int visible;

    public static boolean onScreen() { return visible > 0; }

    @Override public void onCreate() { super.onCreate(); registerActivityLifecycleCallbacks(this); }

    // The share step shows nothing, so the user is still in Instagram.
    @Override public void onActivityStarted(Activity a) { if (!(a instanceof ShareActivity)) visible++; }
    @Override public void onActivityStopped(Activity a) { if (!(a instanceof ShareActivity)) visible--; }
    @Override public void onActivityCreated(Activity a, Bundle b) {}
    @Override public void onActivityResumed(Activity a) {}
    @Override public void onActivityPaused(Activity a) {}
    @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
    @Override public void onActivityDestroyed(Activity a) {}
}
