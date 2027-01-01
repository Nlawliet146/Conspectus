package app.conspectus.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.format.DateUtils;
import android.text.method.LinkMovementMethod;
import android.view.View;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.backup.Backup;
import app.conspectus.tutorial.TutorialActivity;
import app.conspectus.ui.FlowLayout;
import app.conspectus.ui.Look;
import app.conspectus.ui.Ui;

public final class SettingsActivity extends Activity {
    private final BackupActions backup = new BackupActions(this, this::showState);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.settings);
        Ui.prepare(this);
        ((TextView) findViewById(R.id.title)).setText(R.string.settings);
        showLooks();
        findViewById(R.id.ai).setOnClickListener(v -> startActivity(new Intent(this, AiSettingsActivity.class)));
        findViewById(R.id.tutorial).setOnClickListener(v -> startActivity(new Intent(this, TutorialActivity.class)));
        findViewById(R.id.backUp).setOnClickListener(v -> backup.save());
        findViewById(R.id.deleteBackup).setOnClickListener(v -> backup.askDelete());
        findViewById(R.id.restore).setOnClickListener(v -> backup.pickWhatToRestore());
        findViewById(R.id.credits).setOnClickListener(v -> showCredits());
    }

    @Override protected void onResume() { super.onResume(); showState(); }
    @Override protected void onActivityResult(int request, int result, Intent data) { backup.picked(request, result, data); }

    private void showState() {
        ((TextView) findViewById(R.id.aiState)).setText(AiSettingsActivity.state(new AiSettings(this)));
        long last = Backup.lastSavedAt(this);
        TextView backupState = findViewById(R.id.backupState);
        findViewById(R.id.deleteBackup).setVisibility(Backup.on(this) ? View.VISIBLE : View.GONE);
        findViewById(R.id.backupOnPhone).setVisibility(Backup.onlyOnPhone(this) ? View.VISIBLE : View.GONE);
        if (last == 0) backupState.setText(Backup.restoredOnly(this) ? R.string.backup_restored : R.string.backup_never);
        else backupState.setText(getString(Backup.failed(this) ? R.string.backup_stopped : R.string.backup_last,
            DateUtils.formatDateTime(this, last, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH | DateUtils.FORMAT_SHOW_TIME)));
    }

    private void showLooks() {
        ((FlowLayout) findViewById(R.id.looks)).removeAllViews();
        addLook(Look.PHONE, R.string.look_phone);
        addLook(Look.LIGHT, R.string.look_light);
        addLook(Look.DARK, R.string.look_dark);
    }

    private void addLook(Look look, int name) {
        TextView chip = Ui.choice(this, getString(name), look == Look.chosen(this), getColor(R.color.ink), getColor(R.color.surface), getColor(R.color.line));
        // Picking the look that the phone already has changes no colours, so Android would not redraw this screen.
        chip.setOnClickListener(v -> { look.choose(this); showLooks(); });
        ((FlowLayout) findViewById(R.id.looks)).addView(chip);
    }

    private void showCredits() {
        AlertDialog d = new AlertDialog.Builder(this).setTitle(R.string.credits).setMessage(getText(R.string.credits_body)).setPositiveButton(R.string.ok, null).show();
        ((TextView) d.findViewById(android.R.id.message)).setMovementMethod(LinkMovementMethod.getInstance());
    }
}
