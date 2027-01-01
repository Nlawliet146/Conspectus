package app.conspectus.lookup;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import app.conspectus.instagram.CaptionSource;
import app.conspectus.instagram.PublicReelPage;
import app.conspectus.instagram.ReelSummary;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

/** Reads the captions of newly shared reels in the background. Waits for a connection if the phone is offline. */
public final class LookupJob extends JobService {
    private static final int JOB = 1;
    private static final String TAG = "ConspectusLookup";
    private static Runnable onChange;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final CaptionSource captions = new ReelSummary(new PublicReelPage());
    private volatile Thread worker;

    public static void start(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (s.getPendingJob(JOB) != null) return;
        JobInfo.Builder b = new JobInfo.Builder(JOB, new ComponentName(c, LookupJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        if (Build.VERSION.SDK_INT >= 31) b.setExpedited(true);
        s.schedule(b.build());
    }

    /** Called on the main thread each time a reel has been looked up; null to stop. */
    public static void onChange(Runnable r) { onChange = r; }

    @Override public boolean onStartJob(JobParameters p) { work(p, new HashSet<Long>()); return true; }

    /** The system needs the job to stop, e.g. the connection dropped. True asks it to run again later. */
    @Override public boolean onStopJob(JobParameters p) { worker = null; return true; }

    private void work(final JobParameters p, final Set<Long> tried) {
        final SqliteReels store = SqliteReels.get(this);
        final ReelFiler filer = new ReelFiler(store);
        worker = new Thread("captions") {
            @Override public void run() {
                for (Reel r : store.waiting()) {
                    if (worker != this) return;
                    if (!tried.add(r.id)) continue;
                    try {
                        filer.captionRead(r.id, captions.captionOf(r.url));
                    } catch (IOException e) {
                        // If the job was stopped, the connection is the likely cause, so the try does not count.
                        if (worker != this) return;
                        Log.w(TAG, "Caption not read: " + e.getClass().getSimpleName());
                        filer.captionFailed(r.id);
                    }
                    main.post(new Runnable() { @Override public void run() { if (onChange != null) onChange.run(); } });
                }
                final Thread me = this;
                main.post(new Runnable() { @Override public void run() { if (worker == me) finish(p, store, tried); } });
            }
        };
        worker.start();
    }

    private void finish(JobParameters p, SqliteReels store, Set<Long> tried) {
        boolean failed = false;
        for (Reel r : store.waiting()) {
            if (!tried.contains(r.id)) { work(p, tried); return; } // shared while this job was running
            failed = true;
        }
        worker = null;
        jobFinished(p, failed); // true: Android tries again after a growing pause
    }
}
