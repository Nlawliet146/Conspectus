package app.conspectus.lookup;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import app.conspectus.ai.Analyst;
import app.conspectus.ai.AnalystException;
import app.conspectus.ai.Evidence;
import app.conspectus.cover.Pictures;
import app.conspectus.instagram.Http;
import app.conspectus.instagram.PublicReelPage;
import app.conspectus.instagram.ReelClues;
import app.conspectus.instagram.ReelSource;
import app.conspectus.instagram.ReelSummary;
import app.conspectus.instagram.ReelVideo;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettings;
import app.conspectus.settings.LimitNotice;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/** Has the user's AI summarise one reel, only when the user asks for it. The summary is kept with the reel. */
public final class Summary {
    public enum Result { DONE, NO_KEY, KEY_REFUSED, LIMIT_REACHED, NOTHING_TO_READ, UNAVAILABLE }
    interface Video { byte[] of(String reelUrl) throws IOException; }

    private static final String TAG = "ConspectusSummary";
    /** Who wants to know, per reel that is being summarised. Used only on the main thread. */
    private static final Map<Long, Consumer<Result>> RUNNING = new HashMap<>();

    private final Video video;
    private final ReelSource source;

    Summary(Video video, ReelSource source) { this.video = video; this.source = source; }

    /**
     * Call on the main thread. If this reel is being summarised already, only the new caller is told.
     * @param done called on the main thread; after DONE, read the reel again
     */
    public static void start(Context c, long reelId, Consumer<Result> done) {
        if (RUNNING.put(reelId, done) != null) return;
        Context app = c.getApplicationContext();
        new Thread(() -> {
            Result r = new Summary(new ReelVideo()::of, new ReelSummary(new PublicReelPage())).make(app, reelId);
            new Handler(Looper.getMainLooper()).post(() -> RUNNING.remove(reelId).accept(r));
        }, "summary").start();
    }
    public static boolean running(long reelId) { return RUNNING.containsKey(reelId); }

    private Result make(Context c, long reelId) {
        AiSettings settings = new AiSettings(c);
        Analyst ai = settings.analyst();
        if (!settings.connected()) return Result.NO_KEY; // asked after analyst(), which drops a key that cannot be read
        if (ai == null) return settings.problem() == AnalystException.Reason.KEY_REFUSED ? Result.KEY_REFUSED : Result.LIMIT_REACHED;
        SqliteReels store = SqliteReels.get(c);
        try {
            Result r = of(store.byId(reelId), ai, store);
            if (r == Result.DONE) {
                boolean wasOut = settings.out();
                settings.answered();
                LimitNotice.clear(c);
                if (wasOut) LookupJob.tryAiAgain(c);
            }
            return r;
        } catch (AnalystException e) {
            Log.w(TAG, "No summary, " + e.getMessage());
            switch (e.reason) {
                // A passing problem is told on the spot, so it does not count towards the warning box.
                case KEY_REFUSED: settings.failed(e.reason); return Result.KEY_REFUSED;
                case LIMIT_REACHED: settings.failed(e.reason); LookupJob.tryAiAgainLater(c); return Result.LIMIT_REACHED;
                default: return Result.UNAVAILABLE;
            }
        } catch (IOException | RuntimeException | OutOfMemoryError e) { // what strangers made can go wrong in any way
            Log.w(TAG, "No summary, " + e.getClass().getSimpleName());
            return Result.UNAVAILABLE;
        }
    }

    Result of(Reel r, Analyst ai, SqliteReels store) throws AnalystException, IOException {
        if (r == null || r.url == null) return Result.NOTHING_TO_READ;
        String text = null;
        byte[] mp4 = null;
        try { mp4 = video.of(r.url); } catch (IOException e) { Log.w(TAG, "Video not read: " + e.getClass().getSimpleName()); }
        if (mp4 != null) {
            try { text = ai.summarise(evidence(r.note, null, mp4)); }
            catch (AnalystException e) { if (e.reason != AnalystException.Reason.UNAVAILABLE) throw e; } // perhaps only the video was wrong
        }
        if (text == null) {
            ReelClues clues = source.cluesFor(r.url);
            String caption = r.note.isEmpty() ? clues.caption : r.note;
            byte[] cover = cover(clues.coverUrl);
            if (caption.isEmpty() && cover == null) return Result.NOTHING_TO_READ;
            text = ai.summarise(evidence(caption, cover, null));
        }
        return store.setSummary(r, text) ? Result.DONE : Result.UNAVAILABLE;
    }

    private static Evidence evidence(String caption, byte[] cover, byte[] mp4) {
        return new Evidence(caption, cover, mp4, Collections.<String>emptyList(), Collections.<String>emptyList());
    }

    private static byte[] cover(String url) throws IOException {
        if (url.isEmpty()) return null;
        try (InputStream in = Http.open(url)) {
            Bitmap b = in == null ? null : Pictures.decode(in);
            return b == null ? null : Pictures.jpegToSend(b);
        }
    }
}
