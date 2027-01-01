package app.conspectus.backup;

import static org.junit.Assert.*;

import android.content.Context;
import android.net.Uri;
import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collections;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BackupTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private Context app;
    private SqliteReels store;
    private File file;

    @Before public void twoReelsBackedUp() throws IOException {
        app = RuntimeEnvironment.getApplication();
        store = SqliteReels.get(app);
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        add("first1"); add("second");
        file = folder.newFile();
        Backup.save(app, Uri.fromFile(file));
    }
    private void add(String code) {
        Reel r = new Reel();
        r.url = "https://www.instagram.com/reel/" + code + "/"; r.name = code;
        store.save(r);
    }
    private byte[] bytes() throws IOException { return Files.readAllBytes(file.toPath()); }
    private int reelsInFile() throws IOException {
        int[] n = new int[1];
        try (java.io.InputStream in = Files.newInputStream(file.toPath())) { BackupFile.read(in, s -> n[0] = s.reels.size(), (i, b) -> {}); }
        return n[0];
    }

    @Test public void anEmptyLibraryNeverReplacesABackup() throws IOException {
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        Backup.update(app);
        assertEquals(2, reelsInFile());
    }

    @Test public void aDamagedLibraryIsKeptAndNeverReplacesABackup() throws IOException {
        File database = new File(store.getReadableDatabase().getPath()); // the store outlives one test's folders
        int keptBefore = setAside(database);
        damage(database);
        add("afterwards");
        Backup.update(app);
        assertEquals("the good backup stays", 2, reelsInFile());
        assertTrue("and Settings says that it is out of date", Backup.failed(app));
        assertTrue(store.damaged());
        assertEquals("set aside once", keptBefore + 1, setAside(database));

        assertEquals(2, Backup.restore(app, Uri.fromFile(file)));
        assertFalse(store.damaged());
        Backup.update(app);
        assertEquals("backups go on with everything in them", 3, reelsInFile());
    }

    /** How many damaged libraries are kept. Other tests leave theirs in the same folder. */
    private static int setAside(File database) {
        String[] kept = new File(database.getParentFile().getParentFile(), "no_backup").list((d, n) -> n.matches("reels\\.db\\.damaged-\\d+"));
        return kept == null ? 0 : kept.length;
    }

    /** Overwrites the file while it is closed, as a failing storage chip would. */
    private void damage(File database) throws IOException {
        store.close();
        Files.write(database.toPath(), new byte[40_000]);
        Files.write(database.toPath(), "this is no database, whatever it was before".getBytes(StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.WRITE);
    }

    @Test public void aChangeStaysDueUntilItIsInTheFile() throws IOException {
        assertFalse(Backup.due(app));
        add("another");
        assertTrue(Backup.due(app));
        assertTrue(Backup.update(app));
        assertFalse(Backup.due(app));
        assertEquals(3, reelsInFile());

        add("fourth");
        assertTrue(file.delete() && file.mkdir()); // a place that cannot be written
        assertFalse(Backup.update(app));
        assertTrue(Backup.failed(app));
        assertTrue("so it is tried again", Backup.due(app));
    }

    @Test public void backingUpAgainNeedsNoPicker() throws IOException {
        assertTrue(Backup.canSaveAgain(app));
        add("third1");
        assertTrue(Backup.saveAgain(app));
        assertEquals(3, reelsInFile());
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        assertFalse(Backup.saveAgain(app));
        assertEquals("an empty library leaves the file alone", 3, reelsInFile());

        add("fourth");
        assertTrue(file.delete() && file.mkdir()); // a place that cannot be written
        try { Backup.saveAgain(app); fail(); } catch (IOException expected) { }
        assertFalse("so the next tap asks for a place", Backup.canSaveAgain(app));
    }

    @Test public void deletingStopsBackupsOnlyWhenTheFileIsGone() throws IOException {
        try { Backup.delete(app); fail(); } catch (IOException expected) { } // no storage app answers for a plain file
        assertTrue(Backup.on(app));
        assertEquals(2, reelsInFile());

        Uri doc = Uri.parse("content://docs/document/1");
        Robolectric.setupContentProvider(Docs.class, "docs");
        app.getSharedPreferences("backup", 0).edit().putString("file", doc.toString()).commit();
        Backup.delete(app);
        assertFalse(Backup.on(app));
        assertEquals(0, Backup.lastSavedAt(app));
        assertEquals("the reels stay", 2, store.find(null, "").size());
    }
    /** A storage app that deletes whatever it is asked to. */
    public static class Docs extends android.content.ContentProvider {
        @Override public boolean onCreate() { return true; }
        @Override public android.os.Bundle call(String method, String arg, android.os.Bundle extras) { return new android.os.Bundle(); }
        @Override public android.database.Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
        @Override public String getType(Uri u) { return null; }
        @Override public Uri insert(Uri u, android.content.ContentValues v) { return null; }
        @Override public int delete(Uri u, String s, String[] a) { return 0; }
        @Override public int update(Uri u, android.content.ContentValues v, String s, String[] a) { return 0; }
    }

    @Test public void anEmptyGroupIsAChangeToo() {
        store.addGroup("Recipes for later");
        assertTrue(Backup.due(app));
    }

    @Test public void aBackupWithAnEndlessLinkCannotBlockTheLibrary() throws IOException {
        String link = "https://www.instagram.com/reel/" + String.join("", Collections.nCopies(3_000_000, "a")) + "/";
        String json = "{\"app\":\"Conspectus\",\"version\":1,\"reels\":[{\"url\":\"" + link + "\",\"name\":\"n\",\"group\":\"g\",\"tags\":\"\",\"note\":\"\",\"coverText\":\"\",\"check\":false,\"savedAt\":1,\"editedAt\":0,\"waiting\":false}],\"groups\":[],\"learned\":{}}";
        try (ZipOutputStream z = new ZipOutputStream(new FileOutputStream(file))) { z.putNextEntry(new ZipEntry("library.json")); z.write(json.getBytes(StandardCharsets.UTF_8)); z.closeEntry(); }
        try { Backup.restore(app, Uri.fromFile(file)); fail("accepted"); } catch (IOException expected) { }
        assertEquals(2, store.find(null, "").size());
    }

    @Test public void oneFailureIsNotYetAStoppedBackup() throws IOException {
        add("another");
        assertTrue(file.delete() && file.mkdir()); // a place that cannot be written
        assertFalse(Backup.update(app));
        assertFalse(Backup.stopped(app));
        while (!Backup.update(app)) { }
        assertTrue(Backup.stopped(app));
    }

    @Test public void restoringOnANewPhoneDoesNotTurnBackupOn() throws IOException {
        app.getSharedPreferences("backup", 0).edit().clear().commit();
        assertFalse(Backup.restoredOnly(app));
        Backup.restore(app, Uri.fromFile(file));
        assertTrue(Backup.restoredOnly(app));
        Backup.save(app, Uri.fromFile(file));
        assertFalse(Backup.restoredOnly(app));
    }

    @Test public void aFileInDownloadsIsOnlyOnThePhoneAndOneInDriveIsNot() {
        assertTrue(onlyOnPhone("content://com.android.providers.downloads.documents/document/1"));
        assertTrue(onlyOnPhone("content://com.android.externalstorage.documents/document/primary%3Abackup.zip"));
        assertFalse(onlyOnPhone("content://com.google.android.apps.docs.storage/document/1"));
    }
    private boolean onlyOnPhone(String uri) {
        app.getSharedPreferences("backup", 0).edit().putString("file", uri).commit();
        return Backup.onlyOnPhone(app);
    }
}
