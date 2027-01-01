package app.conspectus.backup;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.provider.DocumentsContract;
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
import java.util.Set;

/**
 * Keeps a copy of the library in one file, where the user chose, and brings it back.
 * The Gemini key and shared video files are never part of it.
 */
public final class Backup {
    public static final String TYPE = "application/zip", FILE_NAME = "Conspectus backup.zip";
    private static final String PREFS = "backup", FILE = "file", SAVED_AT = "saved_at", FAILED = "failed", DUE = "due", RETRIES = "retries", RESTORED = "restored";
    private static final int MAX_RETRIES = 5;
    /** Android's own storage, as opposed to an app such as Google Drive. */
    private static final Set<String> ON_PHONE = Set.of("com.android.externalstorage.documents", "com.android.providers.downloads.documents");
    private static final Object CHANGES = new Object();
    private static long changes;
    private static final int READ_WRITE = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
    private Backup() {}

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    /** When the library was last saved to the file, or 0 when it never was. */
    public static long lastSavedAt(Context c) { return prefs(c).getLong(SAVED_AT, 0); }

    /** True when the app could not update the file by itself, so the user should back up again. */
    public static boolean failed(Context c) { return prefs(c).getBoolean(FAILED, false); }

    /** True when the app has given up updating the file by itself. A single failure is normal, for example without a connection. */
    public static boolean stopped(Context c) { return on(c) && failed(c) && prefs(c).getInt(RETRIES, 0) > MAX_RETRIES; }

    /** True when reels came from a backup but this phone has no backup of its own yet. */
    public static boolean restoredOnly(Context c) { return !on(c) && prefs(c).getBoolean(RESTORED, false); }

    /** True when the file would be lost together with the phone. */
    public static boolean onlyOnPhone(Context c) { return on(c) && ON_PHONE.contains(Uri.parse(prefs(c).getString(FILE, "")).getAuthority()); }

    /**
     * Saves the library, and from then on keeps that file up to date in the background if its storage allows it.
     * Takes a while, so never call it on the main thread.
     */
    public static void save(Context c, Uri to) throws IOException {
        try { c.getContentResolver().takePersistableUriPermission(to, READ_WRITE); }
        catch (SecurityException onlyOnce) { /* this storage allows no later updates; failed() will say so */ }
        write(c, to, SqliteReels.get(c).toSave(), changesSoFar());
        prefs(c).edit().putString(FILE, to.toString()).apply();
        SqliteReels.get(c).damageSettled();
    }

    /** True when saveAgain() can be used, so that the user need not pick a place again. */
    public static boolean canSaveAgain(Context c) { return on(c) && !failed(c) && !SqliteReels.get(c).damaged(); }

    /**
     * Saves to the file the user chose before. Takes a while, so never call it on the main thread.
     * @return false when there are no reels to save, and the file was left as it is
     */
    public static boolean saveAgain(Context c) throws IOException {
        long before = changesSoFar();
        Saved s = SqliteReels.get(c).toSave();
        if (!canSaveAgain(c)) throw new IOException("the library turned out to be damaged");
        if (s.reels.isEmpty()) return false;
        try { write(c, Uri.parse(prefs(c).getString(FILE, "")), s, before); }
        catch (IOException e) { prefs(c).edit().putBoolean(FAILED, true).apply(); throw e; }
        return true;
    }

    /**
     * Deletes the file and stops the automatic backup. The reels in the app stay. Never call it on the main thread.
     * @throws IOException when the storage did not delete it; then nothing changes
     */
    public static synchronized void delete(Context c) throws IOException {
        Uri file = Uri.parse(prefs(c).getString(FILE, ""));
        ContentResolver r = c.getContentResolver();
        try { if (!DocumentsContract.deleteDocument(r, file)) throw new IOException("not deleted"); }
        catch (RuntimeException e) { throw new IOException(e); } // other apps' storage can fail in any way
        prefs(c).edit().clear().putBoolean(DUE, true).apply();
        try { r.releasePersistableUriPermission(file, READ_WRITE); } catch (SecurityException gone) { /* went with the file */ }
    }

    /** Remembers that the file is out of date, also when the phone restarts before it could be updated. */
    static void libraryChanged(Context c) {
        synchronized (CHANGES) {
            changes++;
            if (!due(c)) prefs(c).edit().putBoolean(DUE, true).apply();
        }
    }
    static boolean due(Context c) { return prefs(c).getBoolean(DUE, false); }
    private static long changesSoFar() { synchronized (CHANGES) { return changes; } }

    /**
     * Updates the file the user chose earlier, if there is one. Nobody is watching, so a library that is empty or was damaged
     * never replaces the file: it may be the only good copy.
     * @return false when it should be tried again soon
     */
    static boolean update(Context c) {
        String to = prefs(c).getString(FILE, null);
        if (to == null) return true;
        SqliteReels store = SqliteReels.get(c);
        try {
            long before = changesSoFar();
            Saved s = store.toSave();
            if (store.damaged()) { prefs(c).edit().putBoolean(FAILED, true).apply(); return true; } // asked last, as reading is what finds damage
            if (s.reels.isEmpty()) return true;
            write(c, Uri.parse(to), s, before);
        } catch (IOException | RuntimeException e) { // reading a damaged library throws too
            int tries = prefs(c).getInt(RETRIES, 0) + 1;
            prefs(c).edit().putBoolean(FAILED, true).putInt(RETRIES, tries).apply();
            return tries > MAX_RETRIES;
        }
        return !due(c);
    }

    /** True when there is a file that the app keeps up to date. */
    public static boolean on(Context c) { return prefs(c).contains(FILE); }

    /** @param before changesSoFar() from before s was read */
    private static synchronized void write(Context c, Uri to, Saved s, long before) throws IOException {
        SqliteReels store = SqliteReels.get(c);
        long now = System.currentTimeMillis();
        // The file is complete before the old backup is touched.
        File ready = File.createTempFile("backup", null, c.getCacheDir());
        try {
            try (OutputStream out = new FileOutputStream(ready)) { BackupFile.write(out, s, r -> r.picture == null ? null : store.pictureFile(r.picture)); }
            try (InputStream in = new FileInputStream(ready); OutputStream out = open(c.getContentResolver(), to)) { BackupFile.copy(in, out); }
        } catch (RuntimeException e) { // other apps' storage can fail in any way
            throw new IOException(e);
        } finally { ready.delete(); }
        prefs(c).edit().putLong(SAVED_AT, now).remove(FAILED).remove(RETRIES).apply();
        synchronized (CHANGES) { if (changes == before) prefs(c).edit().remove(DUE).apply(); }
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
            store.damageSettled();
            prefs(c).edit().putBoolean(RESTORED, true).apply();
            LookupJob.start(c); // for reels that were saved before their caption was read
            return added[0];
        } catch (RuntimeException e) {
            throw new IOException(e);
        } finally { copy.delete(); }
    }
}
