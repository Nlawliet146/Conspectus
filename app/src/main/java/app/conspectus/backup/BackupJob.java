package app.conspectus.backup;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;

/** Updates the user's backup file some time after the library changed, once for many changes. */
public final class BackupJob extends JobService {
    private static final int JOB = 3; // LookupJob has 1 and 2
    private static final long PAUSE_MS = 15 * 60 * 1000;

    public static void soon(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (!Backup.on(c) || s.getPendingJob(JOB) != null) return;
        s.schedule(new JobInfo.Builder(JOB, new ComponentName(c, BackupJob.class)).setMinimumLatency(PAUSE_MS).build());
    }

    @Override public boolean onStartJob(JobParameters p) {
        new Thread(() -> { Backup.update(this); jobFinished(p, false); }, "backup").start();
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { return true; }
}
