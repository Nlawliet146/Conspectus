package app.conspectus.backup;

import app.conspectus.instagram.ReelLink;
import app.conspectus.reels.Reel;
import app.conspectus.reels.Saved;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The layout of a backup: a zip with library.json first, then one small cover per reel, named after the reel's place in that list.
 * A backup can come from anywhere, so reading it trusts nothing in it.
 */
final class BackupFile {
    private static final int VERSION = 1;
    private static final String APP = "Conspectus", LIBRARY = "library.json", COVERS = "covers/", JPG = ".jpg";
    private static final int MAX_LIBRARY = 30_000_000, MAX_COVER = 1_000_000, MAX_REELS = 50_000, MAX_GROUPS = 5000, MAX_WORD = 200, MAX_VOTES = 1_000_000, MAX_GROUP = 30;
    private static final long MAX_COVERS = 1_000_000_000L;
    private BackupFile() {}

    /** Where a reel's cover is on this phone. */
    interface Covers { File of(Reel r); }
    /** Gets each cover after the library. */
    interface CoverTaker { void take(int reel, byte[] jpeg) throws IOException; }
    interface LibraryTaker { void take(Saved s) throws IOException; }

    static void write(OutputStream to, Saved s, Covers covers) throws IOException {
        byte[] library;
        try { library = json(s).toString().getBytes(StandardCharsets.UTF_8); } catch (JSONException e) { throw new IOException(e); }
        // Better to fail now than when the user needs the backup.
        if (library.length > MAX_LIBRARY || s.reels.size() > MAX_REELS) throw new IOException("too large to be restored");
        ZipOutputStream zip = new ZipOutputStream(to);
        zip.putNextEntry(new ZipEntry(LIBRARY));
        zip.write(library);
        zip.closeEntry();
        zip.setLevel(Deflater.NO_COMPRESSION); // covers are compressed already
        long covered = 0;
        for (int i = 0; i < s.reels.size(); i++) {
            File f = covers.of(s.reels.get(i));
            if (f == null || !f.isFile() || f.length() > MAX_COVER || covered + f.length() > MAX_COVERS) continue;
            covered += f.length();
            zip.putNextEntry(new ZipEntry(COVERS + i + JPG));
            try (InputStream in = new FileInputStream(f)) { copy(in, zip); }
            zip.closeEntry();
        }
        zip.finish();
    }

    /** @throws IOException before anything is handed over when this is not a backup of this app */
    static void read(InputStream from, LibraryTaker library, CoverTaker covers) throws IOException {
        ZipInputStream zip = new ZipInputStream(from);
        ZipEntry e = zip.getNextEntry();
        if (e == null || !LIBRARY.equals(e.getName())) throw new IOException("not a Conspectus backup");
        Saved s;
        try { s = parse(new JSONObject(new String(upTo(MAX_LIBRARY, zip), StandardCharsets.UTF_8))); }
        catch (JSONException | StackOverflowError | OutOfMemoryError bad) { // a file can be made to cause any of them
             throw new IOException("not a Conspectus backup", bad);
        }
        library.take(s);
        long covered = 0;
        while ((e = zip.getNextEntry()) != null) {
            int reel = reelOf(e.getName());
            if (reel < 0 || reel >= s.reels.size()) continue;
            byte[] jpeg = upTo(MAX_COVER, zip);
            covered += jpeg.length;
            if (covered > MAX_COVERS) throw new IOException("too large"); // a small zip can unpack to more than the phone holds
            covers.take(reel, jpeg);
        }
    }

    private static int reelOf(String entry) {
        return entry.matches("covers/\\d{1,6}\\.jpg") ? Integer.parseInt(entry.substring(COVERS.length(), entry.length() - JPG.length())) : -1;
    }

    private static JSONObject json(Saved s) throws JSONException {
        JSONArray reels = new JSONArray();
        for (Reel r : s.reels) reels.put(new JSONObject()
            .put("url", r.url).put("name", r.name).put("group", r.group).put("tags", r.tags).put("note", r.note).put("coverText", r.coverText).put("summary", r.summary)
            .put("check", r.check).put("savedAt", r.savedAt).put("editedAt", r.editedAt).put("waiting", r.waiting()));
        JSONObject learned = new JSONObject();
        for (Map.Entry<String, Map<String, Integer>> w : s.learned.entrySet()) learned.put(w.getKey(), new JSONObject(w.getValue()));
        return new JSONObject().put("app", APP).put("version", VERSION).put("reels", reels).put("groups", new JSONArray(s.groups)).put("learned", learned).put("renamed", new JSONObject(s.renamed));
    }

    private static Saved parse(JSONObject o) throws JSONException, IOException {
        if (!APP.equals(o.getString("app"))) throw new IOException("not a Conspectus backup");
        if (o.getInt("version") > VERSION) throw new IOException("made by a newer version of the app");
        Saved s = new Saved();
        JSONArray reels = o.getJSONArray("reels"), groups = o.getJSONArray("groups");
        if (reels.length() > MAX_REELS || groups.length() > MAX_GROUPS) throw new IOException("too many reels or groups");
        for (int i = 0; i < reels.length(); i++) s.reels.add(reel(reels.getJSONObject(i)));
        for (int i = 0; i < groups.length(); i++) s.groups.add(cut(groups.getString(i), MAX_GROUP));
        JSONObject renamed = o.optJSONObject("renamed"); // missing in the first backups
        if (renamed != null) for (Iterator<String> was = renamed.keys(); was.hasNext(); ) { String name = was.next(); s.renamed.put(cut(name, MAX_GROUP), cut(renamed.getString(name), MAX_GROUP)); }
        JSONObject learned = o.getJSONObject("learned");
        for (Iterator<String> words = learned.keys(); words.hasNext(); ) {
            String word = words.next();
            JSONObject votes = learned.getJSONObject(word);
            Map<String, Integer> byGroup = new LinkedHashMap<>();
            for (Iterator<String> g = votes.keys(); g.hasNext(); ) { String group = g.next(); byGroup.put(cut(group, MAX_GROUP), Math.max(0, Math.min(MAX_VOTES, votes.getInt(group)))); }
            s.learned.put(cut(word, MAX_WORD), byGroup);
        }
        return s;
    }

    private static Reel reel(JSONObject o) throws JSONException, IOException {
        Reel r = new Reel();
        r.url = ReelLink.find(o.getString("url"));
        if (r.url == null) throw new IOException("a saved link is not a reel");
        r.name = cut(o.getString("name"), Reel.MAX_NAME);
        String group = cut(o.getString("group"), MAX_GROUP).trim();
        if (!group.isEmpty()) r.group = group;
        r.tags = cut(o.getString("tags"), Reel.MAX_TEXT);
        r.note = cut(o.getString("note"), Reel.MAX_TEXT);
        r.coverText = cut(o.getString("coverText"), Reel.MAX_TEXT);
        r.summary = cut(o.optString("summary"), Reel.MAX_TEXT); // missing in backups before version 0.3
        r.check = o.getBoolean("check");
        long now = System.currentTimeMillis(); // a time in the future would win over every later edit
        r.savedAt = Math.min(now, o.getLong("savedAt"));
        r.editedAt = Math.min(now, o.getLong("editedAt"));
        if (o.getBoolean("waiting")) r.wantCaption();
        return r;
    }

    private static String cut(String s, int max) { return s.length() > max ? s.substring(0, max) : s; }

    private static byte[] upTo(int max, InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) {
            out.write(b, 0, n);
            if (out.size() > max) throw new IOException("too large");
        }
        return out.toByteArray();
    }

    static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
    }
}
