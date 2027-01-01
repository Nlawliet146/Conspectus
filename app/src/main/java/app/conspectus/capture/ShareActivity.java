package app.conspectus.capture;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.Ui;

/** One tap in the share menu: saves the reel, shows a short message and gets out of the way. */
public final class ShareActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state == null) Toast.makeText(this, save(getIntent()), Toast.LENGTH_SHORT).show();
        finish();
    }

    private String save(Intent in) {
        CharSequence text = in.getCharSequenceExtra(Intent.EXTRA_TEXT);
        ReelFiler.Shared s = new ReelFiler(SqliteReels.get(this))
            .share(in.getStringExtra(Intent.EXTRA_SUBJECT), text == null ? "" : text.toString(), Ui.defaultName(this));
        switch (s.outcome) {
            case NOT_A_REEL: return getString(R.string.share_bad);
            case ALREADY_SAVED: return getString(R.string.already_saved, s.reel.group, s.reel.name);
            default:
                LookupJob.start(this);
                return s.reel.group.equals(Groups.UNSORTED) ? getString(R.string.naming) : getString(R.string.saved_to, s.reel.group, s.reel.name);
        }
    }
}
