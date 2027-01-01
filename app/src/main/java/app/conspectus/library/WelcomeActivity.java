package app.conspectus.library;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import app.conspectus.R;
import app.conspectus.settings.AiSettingsActivity;
import app.conspectus.settings.BackupActions;
import app.conspectus.ui.Ui;

/** The opening page, shown until the first visit is done. */
public final class WelcomeActivity extends Activity {
    private final BackupActions backup = new BackupActions(this, this::next);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.welcome);
        Ui.prepare(this);
        findViewById(R.id.start).setOnClickListener(v -> next());
        findViewById(R.id.restore).setOnClickListener(v -> backup.pickWhatToRestore());
    }

    @Override protected void onActivityResult(int request, int result, Intent data) { backup.picked(request, result, data); }

    private void next() {
        startActivity(AiSettingsActivity.firstVisit(this));
        finish();
    }
}
