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
import android.graphics.Bitmap;
import app.conspectus.ai.Analysis;
import app.conspectus.ai.Analyst;
import app.conspectus.ai.AnalystException;
import app.conspectus.ai.Evidence;
import app.conspectus.cover.CoverClues;
import app.conspectus.cover.CoverReader;
import app.conspectus.cover.Pictures;
import app.conspectus.instagram.Http;
import app.conspectus.instagram.PublicReelPage;
import app.conspectus.instagram.ReelClues;
import app.conspectus.instagram.ReelSource;
import app.conspectus.instagram.ReelSummary;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettings;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Reads the captions and covers of newly shared reels in the background. Waits for a connection if the phone is offline. */
public final class LookupJob extends JobService {
    private static final int JOB = 1;
    private static final String TAG = "ConspectusLookup";
    private static final int MAX_CORRECTIONS = 40;
    private static Runnable onChange;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ReelSource source = new ReelSummary(new PublicReelPage());
    private volatile Thread worker;
    // Used only by the worker.
    private Analyst ai;
    private CoverReader eyes;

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
                ai = new AiSettings(LookupJob.this).analyst();
                try {
                    for (Reel r : store.waiting()) {
                        if (worker != this) return;
                        if (!tried.add(r.id)) continue;
                        try {
                            lookUp(r, store, filer);
                        } catch (IOException e) {
                            // If the job was stopped, the connection is the likely cause, so the try does not count.
                            if (worker != this) return;
                            Log.w(TAG, "Not read: " + e.getClass().getSimpleName() + " " + e.getMessage());
                            filer.lookupFailed(r.id);
                        }
                        tellScreen();
                    }
                } finally {
                    if (eyes != null) { eyes.close(); eyes = null; }
                }
                final Thread me = this;
                main.post(new Runnable() { @Override public void run() { if (worker == me) finish(p, store, tried); } });
            }
        };
        worker.start();
    }

    private void lookUp(Reel r, SqliteReels store, ReelFiler filer) throws IOException {
        long start = System.currentTimeMillis();
        ReelClues clues = source.cluesFor(r.url);
        Log.i(TAG, "Caption read in " + (System.currentTimeMillis() - start) + " ms");
        boolean askAi = ai != null && !(clues.caption.isEmpty() && clues.coverUrl.isEmpty());
        boolean more = askAi || !clues.coverUrl.isEmpty();
        filer.captionRead(r.id, clues.caption, more);
        if (!more) return;
        tellScreen();

        Bitmap cover = null;
        if (!clues.coverUrl.isEmpty()) try (InputStream in = Http.open(clues.coverUrl)) { cover = in == null ? null : Pictures.decode(in); }
        String picture = null;
        if (cover != null) {
            picture = UUID.randomUUID() + ".jpg";
            Pictures.saveSmall(cover, store.pictureFile(picture));
        }
        Analysis answer = askAi ? ask(clues.caption, cover, store) : null;
        boolean used;
        if (answer != null) used = filer.analysed(r.id, answer, picture);
        else {
            CoverClues seen = cover == null ? CoverClues.NONE : readOnPhone(cover);
            used = filer.coverRead(r.id, seen.text, seen.things, picture);
        }
        if (!used) store.deleteFiles(null, picture);
    }

    /** @return null when the AI gave no answer, and the phone has to sort this reel itself */
    private Analysis ask(String caption, Bitmap cover, SqliteReels store) {
        long start = System.currentTimeMillis();
        AiSettings settings = new AiSettings(this);
        try {
            Analysis a = ai.analyse(new Evidence(caption, cover == null ? null : Pictures.jpegToSend(cover), store.allGroups(), store.corrections(MAX_CORRECTIONS)));
            Log.i(TAG, "AI answered in " + (System.currentTimeMillis() - start) + " ms");
            settings.setProblem(null);
            return a;
        } catch (AnalystException e) {
            Log.w(TAG, "AI gave no answer, " + e.getMessage());
            settings.setProblem(e.reason);
            if (e.reason != AnalystException.Reason.UNAVAILABLE) ai = null; // no point in asking again in this run
            return null;
        }
    }

    /** The models take a while to load, so only when they are needed. */
    private CoverClues readOnPhone(Bitmap cover) {
        if (eyes == null) eyes = new CoverReader();
        return eyes.read(cover);
    }

    private void tellScreen() {
        main.post(new Runnable() { @Override public void run() { if (onChange != null) onChange.run(); } });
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
