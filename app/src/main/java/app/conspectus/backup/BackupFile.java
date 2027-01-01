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
    private static final int MAX_LIBRARY = 30_000_000, MAX_COVER = 1_000_000, MAX_REELS = 50_000, MAX_TEXT = 2000, MAX_SHORT = 200, MAX_GROUP = 30;
    private BackupFile() {}

    /** Where a reel's cover is on this phone. */
    interface Covers { File of(Reel r); }
    /** Gets each cover after the library. */
    interface CoverTaker { void take(int reel, byte[] jpeg) throws IOException; }
    interface LibraryTaker { void take(Saved s) throws IOException; }

    static void write(OutputStream to, Saved s, Covers covers) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(to);
        zip.putNextEntry(new ZipEntry(LIBRARY));
        try { zip.write(json(s).toString().getBytes(StandardCharsets.UTF_8)); } catch (JSONException e) { throw new IOException(e); }
        zip.closeEntry();
        for (int i = 0; i < s.reels.size(); i++) {
            File f = covers.of(s.reels.get(i));
            if (f == null || !f.isFile() || f.length() > MAX_COVER) continue;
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
        catch (JSONException bad) { throw new IOException("not a Conspectus backup", bad); }
        library.take(s);
        while ((e = zip.getNextEntry()) != null) {
            int reel = reelOf(e.getName());
            if (reel >= 0 && reel < s.reels.size()) covers.take(reel, upTo(MAX_COVER, zip));
        }
    }

    private static int reelOf(String entry) {
        return entry.matches("covers/\\d{1,6}\\.jpg") ? Integer.parseInt(entry.substring(COVERS.length(), entry.length() - JPG.length())) : -1;
    }

    private static JSONObject json(Saved s) throws JSONException {
        JSONArray reels = new JSONArray();
        for (Reel r : s.reels) reels.put(new JSONObject()
            .put("url", r.url).put("name", r.name).put("group", r.group).put("tags", r.tags).put("note", r.note).put("coverText", r.coverText)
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
        if (reels.length() > MAX_REELS) throw new IOException("too many reels");
        for (int i = 0; i < reels.length(); i++) s.reels.add(reel(reels.getJSONObject(i)));
        for (int i = 0; i < groups.length(); i++) s.groups.add(cut(groups.getString(i), MAX_GROUP));
        JSONObject renamed = o.optJSONObject("renamed"); // missing in the first backups
        if (renamed != null) for (Iterator<String> was = renamed.keys(); was.hasNext(); ) { String name = was.next(); s.renamed.put(cut(name, MAX_GROUP), cut(renamed.getString(name), MAX_GROUP)); }
        JSONObject learned = o.getJSONObject("learned");
        for (Iterator<String> words = learned.keys(); words.hasNext(); ) {
            String word = words.next();
            JSONObject votes = learned.getJSONObject(word);
            Map<String, Integer> byGroup = new LinkedHashMap<>();
            for (Iterator<String> g = votes.keys(); g.hasNext(); ) { String group = g.next(); byGroup.put(cut(group, MAX_GROUP), votes.getInt(group)); }
            s.learned.put(cut(word, MAX_SHORT), byGroup);
        }
        return s;
    }

    private static Reel reel(JSONObject o) throws JSONException, IOException {
        Reel r = new Reel();
        r.url = ReelLink.find(o.getString("url"));
        if (r.url == null) throw new IOException("a saved link is not a reel");
        r.name = cut(o.getString("name"), MAX_SHORT);
        r.group = cut(o.getString("group"), MAX_GROUP);
        r.tags = cut(o.getString("tags"), MAX_TEXT);
        r.note = cut(o.getString("note"), MAX_TEXT);
        r.coverText = cut(o.getString("coverText"), MAX_TEXT);
        r.check = o.getBoolean("check");
        r.savedAt = o.getLong("savedAt");
        r.editedAt = o.getLong("editedAt");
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
