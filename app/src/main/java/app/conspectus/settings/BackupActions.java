package app.conspectus.settings;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.backup.Backup;
import java.io.IOException;

/** Backing up and restoring from any screen: picks the file if needed, does the work in the background and says how it went. */
public final class BackupActions {
    private static final String TAG = "ConspectusBackup";
    private static final int SAVE = 101, RESTORE = 102;
    private final Activity screen;
    private final Runnable then;

    /** @param then runs on the main thread after any of them worked */
    public BackupActions(Activity screen, Runnable then) { this.screen = screen; this.then = then; }

    /** One tap once there is a backup file. Only the first time, or when that file is out of reach, the user picks a place. */
    public void save() {
        Context app = screen.getApplicationContext();
        if (Backup.canSaveAgain(app)) inBackground(app, R.string.backup_saving, R.string.backup_failed, () -> app.getString(Backup.saveAgain(app) ? R.string.backup_saved : R.string.backup_nothing));
        else pickWhereToSave();
    }

    public void askDelete() {
        Context app = screen.getApplicationContext();
        new AlertDialog.Builder(screen).setTitle(R.string.backup_delete_ask).setMessage(R.string.backup_delete_body)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete, (d, w) -> inBackground(app, R.string.backup_deleting, R.string.backup_delete_failed, () -> { Backup.delete(app); return app.getString(R.string.backup_deleted); }))
            .show();
    }

    private void pickWhereToSave() {
        pick(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(Backup.TYPE).putExtra(Intent.EXTRA_TITLE, Backup.FILE_NAME), SAVE);
    }

    // Some storage apps hide zip files unless every type is asked for.
    public void pickWhatToRestore() { pick(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*"), RESTORE); }

    private void pick(Intent picker, int request) { screen.startActivityForResult(picker.addCategory(Intent.CATEGORY_OPENABLE), request); }

    /** To be called from the screen's own onActivityResult. */
    public void picked(int request, int result, Intent data) {
        if (result != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri file = data.getData();
        Context app = screen.getApplicationContext(); // the screen may be gone before the work is done
        if (request == SAVE) inBackground(app, R.string.backup_saving, R.string.backup_failed, () -> { Backup.save(app, file); return app.getString(R.string.backup_saved); });
        if (request == RESTORE) inBackground(app, R.string.restoring, R.string.restore_failed, () -> {
            int added = Backup.restore(app, file);
            return added == 0 ? app.getString(R.string.restored_none) : app.getResources().getQuantityString(R.plurals.restored, added, added);
        });
    }

    private interface Work { String run() throws IOException; }

    private void inBackground(Context app, int start, int failed, Work work) {
        Toast.makeText(app, start, Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            String message = null;
            try { message = work.run(); } catch (IOException | RuntimeException e) { Log.w(TAG, "Backup, restore or delete failed", e); } // storage apps throw all sorts
            final String done = message;
            screen.runOnUiThread(() -> {
                Toast.makeText(app, done == null ? app.getString(failed) : done, Toast.LENGTH_LONG).show();
                if (done != null && !screen.isDestroyed()) then.run();
            });
        }, "backup").start();
    }
}
