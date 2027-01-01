package app.conspectus.backup;

import static org.junit.Assert.*;

import android.content.Context;
import android.net.Uri;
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
        for (Reel r : store.find(null, "")) store.delete(r);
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
        for (Reel r : store.find(null, "")) store.delete(r);
        Backup.update(app);
        assertEquals(2, reelsInFile());
    }

    @Test public void aDamagedLibraryIsKeptAndNeverReplacesABackup() throws IOException {
        File database = new File(store.getReadableDatabase().getPath()); // the store outlives one test's folders
        damage(database);
        add("afterwards");
        Backup.update(app);
        assertEquals("the good backup stays", 2, reelsInFile());
        assertTrue("and Settings says that it is out of date", Backup.failed(app));
        assertTrue(store.damaged());
        String[] kept = new File(database.getParentFile().getParentFile(), "no_backup").list((d, n) -> n.startsWith("reels.db.damaged") && !n.contains("-journal") && !n.contains("-wal"));
        assertEquals(1, kept.length);

        assertEquals(2, Backup.restore(app, Uri.fromFile(file)));
        assertFalse(store.damaged());
        Backup.update(app);
        assertEquals("backups go on with everything in them", 3, reelsInFile());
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
}
