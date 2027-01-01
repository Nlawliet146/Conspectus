package app.conspectus.backup;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.Reel;
import app.conspectus.reels.Saved;
import app.conspectus.reels.SqliteReels;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Keeps a copy of the library in one file, where the user chose, and brings it back.
 * The Gemini key and shared video files are never part of it.
 */
public final class Backup {
    public static final String TYPE = "application/zip", FILE_NAME = "Conspectus backup.zip";
    private static final String PREFS = "backup", FILE = "file", SAVED_AT = "saved_at", FAILED = "failed";
    private static final int READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    private Backup() {}

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    /** When the library was last saved to the file, or 0 when it never was. */
    public static long lastSavedAt(Context c) { return prefs(c).getLong(SAVED_AT, 0); }

    /** True when the app could not update the file by itself, so the user should back up again. */
    public static boolean failed(Context c) { return prefs(c).getBoolean(FAILED, false); }

    /**
     * Saves the library, and from then on keeps that file up to date in the background if its storage allows it.
     * Takes a while, so never call it on the main thread.
     */
    public static void save(Context c, Uri to) throws IOException {
        try { c.getContentResolver().takePersistableUriPermission(to, READ_WRITE); }
        catch (SecurityException onlyOnce) { /* this storage allows no later updates; failed() will say so */ }
        write(c, to);
        prefs(c).edit().putString(FILE, to.toString()).apply();
    }

    /** Updates the file the user chose earlier. Does nothing without one, or when there is nothing to keep. */
    static void update(Context c) {
        String to = prefs(c).getString(FILE, null);
        if (to == null) return;
        try { write(c, Uri.parse(to)); } catch (IOException e) { prefs(c).edit().putBoolean(FAILED, true).apply(); }
    }

    static boolean on(Context c) { return prefs(c).contains(FILE); }

    private static synchronized void write(Context c, Uri to) throws IOException {
        SqliteReels store = SqliteReels.get(c);
        long now = System.currentTimeMillis();
        Saved s = store.toSave();
        // The file is complete before the old backup is touched.
        File ready = File.createTempFile("backup", null, c.getCacheDir());
        try {
            try (OutputStream out = new FileOutputStream(ready)) { BackupFile.write(out, s, r -> r.picture == null ? null : store.pictureFile(r.picture)); }
            try (InputStream in = new FileInputStream(ready); OutputStream out = open(c.getContentResolver(), to)) { BackupFile.copy(in, out); }
        } catch (RuntimeException e) { // other apps' storage can fail in any way
            throw new IOException(e);
        } finally { ready.delete(); }
        prefs(c).edit().putLong(SAVED_AT, now).remove(FAILED).apply();
    }

    private static OutputStream open(ContentResolver r, Uri to) throws IOException {
        OutputStream out = r.openOutputStream(to, "wt"); // t: a shorter backup leaves nothing of the longer one behind
        if (out == null) throw new FileNotFoundException();
        return out;
    }

    /**
     * Adds a saved library to what is on the phone. A reel that is on both stays as it is here, unless the saved one was edited later.
     * Takes a while, so never call it on the main thread.
     * @return how many reels were added
     * @throws IOException before anything is changed when this is not a whole Conspectus backup
     */
    public static int restore(Context c, Uri from) throws IOException {
        SqliteReels store = SqliteReels.get(c);
        File copy = File.createTempFile("restore", null, c.getCacheDir());
        try {
            try (InputStream in = c.getContentResolver().openInputStream(from); OutputStream out = new FileOutputStream(copy)) {
                if (in == null) throw new FileNotFoundException();
                BackupFile.copy(in, out);
            }
            try (InputStream in = new FileInputStream(copy)) { BackupFile.read(in, s -> {}, (reel, jpeg) -> {}); } // a damaged file fails here
            int[] added = new int[1];
            Map<Integer, Reel> withoutCover = new HashMap<>();
            try (InputStream in = new FileInputStream(copy)) {
                BackupFile.read(in, s -> added[0] = store.restore(s, withoutCover), (reel, jpeg) -> {
                    Reel r = withoutCover.get(reel);
                    if (r != null) store.addPicture(r, jpeg);
                });
            }
            LookupJob.start(c); // for reels that were saved before their caption was read
            return added[0];
        } catch (RuntimeException e) {
            throw new IOException(e);
        } finally { copy.delete(); }
    }
}
