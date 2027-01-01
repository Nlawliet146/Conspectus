package app.conspectus.backup;

import static org.junit.Assert.*;

import app.conspectus.reels.Reel;
import app.conspectus.reels.Saved;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.zip.*;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class BackupFileTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static Reel reel(String code, String name) {
        Reel r = new Reel();
        r.url = "https://www.instagram.com/reel/" + code + "/"; r.name = name; r.group = "Travel"; r.tags = "snow manali"; r.note = "बर्फ ❄";
        r.coverText = "cover"; r.summary = "A snowy trip."; r.check = true; r.savedAt = 5; r.editedAt = 7;
        return r;
    }

    @Test public void everythingComesBack() throws IOException {
        File cover = folder.newFile();
        Files.write(cover.toPath(), new byte[]{1, 2, 3});
        Saved s = new Saved();
        s.reels.add(reel("DAbc_12-x", "Snow"));
        s.reels.add(reel("other_1", "Waits"));
        s.reels.get(1).wantCaption();
        s.groups.add("Zumba");
        s.learned.put("zumba", Collections.singletonMap("Evening class", 3));
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        BackupFile.write(file, s, r -> r.name.equals("Waits") ? cover : null);

        Saved[] got = new Saved[1];
        Map<Integer, byte[]> covers = new HashMap<>();
        BackupFile.read(new ByteArrayInputStream(file.toByteArray()), x -> got[0] = x, covers::put);
        Reel r = got[0].reels.get(0);
        assertEquals("https://www.instagram.com/reel/DAbc_12-x/|Snow|Travel|snow manali|बर्फ ❄|cover|A snowy trip.|true|5|7|false",
            String.join("|", r.url, r.name, r.group, r.tags, r.note, r.coverText, r.summary, "" + r.check, "" + r.savedAt, "" + r.editedAt, "" + r.waiting()));
        assertTrue(got[0].reels.get(1).waiting());
        assertEquals(s.groups, got[0].groups);
        assertEquals(s.learned, got[0].learned);
        assertEquals(Collections.singleton(1), covers.keySet());
        assertArrayEquals(new byte[]{1, 2, 3}, covers.get(1));
    }

    @Test public void otherFilesAreRefusedBeforeAnythingChanges() throws IOException {
        refused("hello".getBytes(StandardCharsets.UTF_8));
        refused(zip("photo.jpg", "x"));
        refused(zip("library.json", "not json"));
        refused(zip("library.json", "{\"app\":\"Other\",\"version\":1}"));
        refused(zip("library.json", "{\"app\":\"Conspectus\",\"version\":2,\"reels\":[],\"groups\":[],\"learned\":{}}"));
        refused(zip("library.json", "{\"app\":\"Conspectus\",\"version\":1,\"reels\":[{\"url\":\"https://example.com/reel/a/\"}],\"groups\":[],\"learned\":{}}"));
    }

    @Test public void oddValuesAreMadeHarmless() throws IOException {
        Saved[] got = new Saved[1];
        BackupFile.read(new ByteArrayInputStream(zip("library.json", "{\"app\":\"Conspectus\",\"version\":1,\"reels\":[{\"url\":\"https://www.instagram.com/reel/DAbc12345/\",\"name\":\"n\",\"group\":\" \",\"tags\":\"\",\"note\":\"\","
            + "\"coverText\":\"\",\"check\":false,\"savedAt\":9000000000000000,\"editedAt\":9000000000000000,\"waiting\":false}],\"groups\":[],\"learned\":{\"w\":{\"g\":-5}}}")), x -> got[0] = x, (i, b) -> {});
        Reel r = got[0].reels.get(0);
        assertEquals("To sort", r.group);
        assertEquals("older backups have none", "", r.summary);
        assertTrue(r.savedAt <= System.currentTimeMillis() && r.editedAt <= System.currentTimeMillis());
        assertEquals(Collections.singletonMap("g", 0), got[0].learned.get("w"));
    }

    @Test public void aBackupTooLargeToRestoreIsNotCalledSaved() {
        Saved s = new Saved();
        for (int i = 0; i <= 50_000; i++) s.reels.add(reel("DAbc_" + i, "Snow"));
        try { BackupFile.write(new ByteArrayOutputStream(), s, r -> null); fail(); } catch (IOException expected) { }
    }

    @Test public void aTruncatedFileFails() throws IOException {
        Saved s = new Saved();
        s.reels.add(reel("DAbc_12-x", "Snow"));
        File cover = folder.newFile();
        byte[] noise = new byte[50_000];
        new Random(1).nextBytes(noise);
        Files.write(cover.toPath(), noise);
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        BackupFile.write(file, s, r -> cover);
        byte[] half = Arrays.copyOf(file.toByteArray(), file.size() / 2);
        try { BackupFile.read(new ByteArrayInputStream(half), x -> {}, (i, b) -> {}); fail(); } catch (IOException expected) { }
    }

    private static byte[] zip(String name, String text) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(out)) { z.putNextEntry(new ZipEntry(name)); z.write(text.getBytes(StandardCharsets.UTF_8)); z.closeEntry(); }
        return out.toByteArray();
    }
    private static void refused(byte[] file) {
        try { BackupFile.read(new ByteArrayInputStream(file), s -> fail("handed over"), (i, b) -> fail("cover")); fail("accepted"); } catch (IOException expected) { }
    }
}
