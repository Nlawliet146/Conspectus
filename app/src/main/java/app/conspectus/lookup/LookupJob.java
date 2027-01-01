package app.conspectus.lookup;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.Log;
import android.widget.Toast;
import android.graphics.Bitmap;
import app.conspectus.ConspectusApp;
import app.conspectus.ai.Analysis;
import app.conspectus.ai.Analyst;
import app.conspectus.ai.AnalystException;
import app.conspectus.ai.Evidence;
import app.conspectus.cover.CoverClues;
import app.conspectus.cover.CoverReader;
import app.conspectus.cover.Pictures;
import app.conspectus.instagram.Http;
import app.conspectus.instagram.LinkResolver;
import app.conspectus.instagram.PublicReelPage;
import app.conspectus.instagram.ReelClues;
import app.conspectus.instagram.ReelSource;
import app.conspectus.instagram.ReelSummary;
import app.conspectus.instagram.ReelVideo;
import app.conspectus.instagram.ShareToken;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettings;
import app.conspectus.settings.LimitNotice;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;

/** Reads the captions and covers of newly shared reels in the background. Waits for a connection if the phone is offline. */
public final class LookupJob extends JobService {
    private static final int JOB = 1, JOB_TRY_AI_AGAIN = 2;
    private static final long SOON_MS = 30 * 60 * 1000, LATER_MS = 2 * 60 * 60 * 1000, MARGIN_MS = 60 * 1000;
    private static final String TAG = "ConspectusLookup";
    private static final int MAX_CORRECTIONS = 40;
    private static Runnable onChange;

    private final Handler main = new Handler(Looper.getMainLooper());
    private final ReelVideo video = new ReelVideo();
    ReelSource source = new ReelSummary(new PublicReelPage());
    LinkResolver links = new ShareToken();
    private volatile Thread worker;
    // Used only by the worker.
    private AiSettings settings;
    private Analyst ai;
    private CoverReader eyes;

    public static void start(Context c) {
        JobScheduler s = c.getSystemService(JobScheduler.class);
        if (s.getPendingJob(JOB) != null) return;
        JobInfo.Builder b = new JobInfo.Builder(JOB, new ComponentName(c, LookupJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY);
        b.setExpedited(true);
        s.schedule(b.build());
    }

    /**
     * One reel that missed the AI goes first. If the AI answers it, the others follow.
     * Called when the user opens the app, and by a timer while the AI is out.
     */
    public static void tryAiAgain(Context c) {
        AiSettings settings = new AiSettings(c);
        if (!settings.connected() || settings.analyst() == null) return;
        SqliteReels.get(c).askAiNow(1);
        start(c);
    }

    static void tryAiAgainLater(Context c) {
        long now = System.currentTimeMillis(), ends = new AiSettings(c).limitEndsAt();
        long wait = ends == 0 ? SOON_MS : Math.min(LATER_MS, ends - now + MARGIN_MS);
        c.getSystemService(JobScheduler.class).schedule(new JobInfo.Builder(JOB_TRY_AI_AGAIN, new ComponentName(c, LookupJob.class))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).setMinimumLatency(wait).build());
    }

    /** Called on the main thread each time a reel has been looked up; null to stop. */
    public static void onChange(Runnable r) { onChange = r; }

    @Override public boolean onStartJob(JobParameters p) {
        if (p.getJobId() == JOB_TRY_AI_AGAIN) { tryAiAgain(this); return false; }
        work(p, new HashSet<Long>());
        return true;
    }

    /** The system needs the job to stop, e.g. the connection dropped. True asks it to run again later. */
    @Override public boolean onStopJob(JobParameters p) { worker = null; return true; }

    Thread work(final JobParameters p, final Set<Long> tried) {
        final SqliteReels store = SqliteReels.get(this);
        final ReelFiler filer = new ReelFiler(store);
        settings = new AiSettings(this);
        Thread t = new Thread("captions") {
            @Override public void run() {
                Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND + Process.THREAD_PRIORITY_MORE_FAVORABLE); // what is on the screen goes first
                ai = settings.analyst();
                try {
                    for (Reel r : store.waiting()) {
                        if (worker != this) return;
                        if (!tried.add(r.id)) continue;
                        try {
                            lookUp(r, store, filer);
                        } catch (IOException | RuntimeException | OutOfMemoryError e) {
                            // Anything can go wrong in what strangers made. One odd reel must not crash the app, and then again at every start.
                            // If the job was stopped, the connection is the likely cause, so the try does not count.
                            if (worker != this) return;
                            Log.w(TAG, "Not read: " + e.getClass().getSimpleName() + " " + e.getMessage());
                            filer.lookupFailed(r.id);
                        }
                        tellScreen();
                    }
                    settleOldLinks(store, this);
                } finally {
                    if (eyes != null) { eyes.close(); eyes = null; }
                }
                final Thread me = this;
                main.post(new Runnable() { @Override public void run() { if (worker == me) finish(p, store, tried); } });
            }
        };
        worker = t;
        t.start();
        return t;
    }

    /** A share link does not show which reel it is, so only now it can turn out to be a duplicate. */
    private void lookUp(Reel shared, SqliteReels store, ReelFiler filer) throws IOException {
        String url = shared.linkUnknown() ? links.reelBehind(shared.url) : null;
        Reel known = store.byUrl(url);
        Reel r = url == null ? shared : store.linkFound(shared.id, url);
        if (r == null) return; // deleted meanwhile
        if (known != null && known.id != shared.id) tellDuplicate(r);
        // An older entry that is still waiting has its own turn.
        if (r.id == shared.id && r.waiting()) read(r, store, filer);
    }

    private void tellDuplicate(Reel r) {
        main.post(() -> {
            if (DuplicateNotice.post(this, r)) return;
            if (ConspectusApp.onScreen()) Toast.makeText(this, DuplicateNotice.text(this, r), Toast.LENGTH_LONG).show();
            else DuplicateNotice.keepForLater(this, r);
        });
    }

    /** Reels saved earlier with a share link may be here twice. They become one without a word, as nobody is saving them now. */
    private void settleOldLinks(SqliteReels store, Thread me) {
        if (!store.linksDue()) return;
        try {
            for (Reel r : store.withUnknownLink()) {
                if (worker != me) return;
                if (r.waiting()) continue;
                String url = links.reelBehind(r.url);
                if (url != null) { store.linkFound(r.id, url); tellScreen(); }
            }
            store.linksSettled();
        } catch (IOException | RuntimeException e) { // the next run goes on from here
            Log.w(TAG, "Share links not settled: " + e.getClass().getSimpleName() + " " + e.getMessage());
        }
    }

    private void read(Reel r, SqliteReels store, ReelFiler filer) throws IOException {
        long start = System.currentTimeMillis();
        ReelClues clues = source.cluesFor(r.url);
        Log.i(TAG, "Caption read in " + (System.currentTimeMillis() - start) + " ms");
        boolean askAi = ai != null && !(clues.caption.isEmpty() && clues.coverUrl.isEmpty());
        boolean more = askAi || !clues.coverUrl.isEmpty();
        filer.captionRead(r.id, clues.caption, more);
        if (!more) return;
        tellScreen();

        FutureTask<byte[]> mp4 = new FutureTask<>(() -> askAi ? video.of(r.url) : null);
        if (askAi) new Thread(mp4, "video").start(); // while the cover is downloading
        Bitmap cover = coverOf(r, clues);
        String picture = null;
        if (cover != null) {
            picture = UUID.randomUUID() + ".jpg";
            Pictures.saveSmall(cover, store.pictureFile(picture));
        }
        Analysis answer = askAi ? ask(r, clues.caption, cover, mp4, store) : null;
        boolean used;
        if (answer != null) used = filer.analysed(r.id, answer, picture);
        else {
            CoverClues seen = cover == null ? CoverClues.NONE : readOnPhone(cover);
            used = filer.coverRead(r.id, seen.text, seen.things, picture, settings.out());
        }
        store.deleteFiles(null, !used ? picture : picture == null ? null : r.picture); // the one that is not in use
    }

    /** @return null when there is no cover, or it could not be read on the last try: the caption alone is better than nothing */
    private static Bitmap coverOf(Reel r, ReelClues clues) throws IOException {
        if (clues.coverUrl.isEmpty()) return null;
        try (InputStream in = Http.open(clues.coverUrl)) {
            return in == null ? null : Pictures.decode(in);
        } catch (IOException e) {
            if (!r.lastTry() || clues.caption.isEmpty()) throw e;
            Log.w(TAG, "Going on without the cover: " + e.getClass().getSimpleName());
            return null;
        }
    }

    /**
     * @return null when the AI gave no answer, and the phone has to sort this reel itself
     * @throws IOException when the AI is only busy and there is another try left
     */
    private Analysis ask(Reel r, String caption, Bitmap cover, Future<byte[]> mp4, SqliteReels store) throws IOException {
        Evidence evidence = new Evidence(caption, null, videoFrom(mp4), store.allGroups(), store.corrections(MAX_CORRECTIONS));
        try {
            return askWith(evidence, cover);
        } catch (AnalystException e) {
            aiFailed(e);
            if (e.reason == AnalystException.Reason.BUSY && !r.lastTry()) throw new IOException("AI busy");
            return null;
        }
    }

    /** Whatever is wrong with the video, the rest still gets asked. */
    private static byte[] videoFrom(Future<byte[]> mp4) {
        try { return mp4.get(); }
        catch (ExecutionException e) { Log.w(TAG, "Video not read: " + e.getCause().getClass().getSimpleName()); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return null;
    }

    /** Covers and captions often mislead, so the AI sees the video itself when Instagram offers it. Only without one does it get the cover. */
    private Analysis askWith(Evidence evidence, Bitmap cover) throws AnalystException {
        if (evidence.hasVideo()) {
            try {
                return timed(evidence);
            } catch (AnalystException e) {
                if (e.reason != AnalystException.Reason.UNAVAILABLE) throw e;
                Log.w(TAG, "No answer about the video, " + e.getMessage());
            }
        }
        return timed(evidence.withCover(cover == null ? null : Pictures.jpegToSend(cover)));
    }

    private Analysis timed(Evidence e) throws AnalystException {
        long start = System.currentTimeMillis();
        Analysis a = ai.analyse(e);
        Log.i(TAG, "AI answered in " + (System.currentTimeMillis() - start) + " ms");
        if (settings.out()) SqliteReels.get(this).askAiNow(Integer.MAX_VALUE);
        settings.answered();
        LimitNotice.clear(this);
        return a;
    }

    private void aiFailed(AnalystException e) {
        Log.w(TAG, "AI gave no answer, " + e.getMessage());
        boolean alreadyLimited = settings.limitEndsAt() != 0;
        settings.failed(e.reason);
        if (e.reason == AnalystException.Reason.KEY_REFUSED || e.reason == AnalystException.Reason.LIMIT_REACHED) ai = null; // no point in asking again in this run
        if (e.reason == AnalystException.Reason.KEY_REFUSED) return;
        tryAiAgainLater(this);
        // One notification per limit, not per reel. On screen, the open list shows the warning itself.
        if (e.reason == AnalystException.Reason.LIMIT_REACHED && !alreadyLimited && !ConspectusApp.onScreen())
            LimitNotice.post(this, getPackageManager().getLaunchIntentForPackage(getPackageName()));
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
