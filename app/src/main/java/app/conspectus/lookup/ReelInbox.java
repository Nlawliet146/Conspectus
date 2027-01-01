package app.conspectus.lookup;

import android.content.Context;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.ui.Ui;

/** The one way a link gets in, whether shared from Instagram or pasted into the app: saved at once, named in the background. */
public final class ReelInbox {
    private ReelInbox() {}

    /**
     * @param subject may be null
     * @param text    anything that holds a reel link
     */
    public static ReelFiler.Shared add(Context c, String subject, String text) {
        ReelFiler.Shared s = new ReelFiler(SqliteReels.get(c)).share(subject, text, Ui.defaultName(c));
        if (s.outcome == ReelFiler.Outcome.SAVED) LookupJob.start(c);
        return s;
    }
}
