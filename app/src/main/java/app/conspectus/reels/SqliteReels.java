package app.conspectus.reels;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import app.conspectus.sorting.Groups;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Everything is kept in one small database inside the app. */
public final class SqliteReels extends SQLiteOpenHelper implements ReelRepository {
    private static final int MAX_GROUP_NAME = 30;
    private static SqliteReels instance;
    private final Context app;
    private volatile Runnable changed = () -> {};

    public static synchronized SqliteReels get(Context c) {
        if (instance == null) instance = new SqliteReels(c.getApplicationContext());
        return instance;
    }

    private SqliteReels(Context c) { super(c, "reels.db", null, 3); app = c; }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE reels(id INTEGER PRIMARY KEY, url TEXT UNIQUE, video TEXT, picture TEXT, name TEXT NOT NULL, grp TEXT NOT NULL, note TEXT NOT NULL, tags TEXT NOT NULL, cover_text TEXT NOT NULL, doubtful INTEGER NOT NULL, tries INTEGER NOT NULL, saved_at INTEGER NOT NULL, ai_later INTEGER NOT NULL DEFAULT 0, edited_at INTEGER NOT NULL DEFAULT 0)");
        db.execSQL("CREATE TABLE learned(word TEXT NOT NULL, grp TEXT NOT NULL, votes INTEGER NOT NULL, PRIMARY KEY(word, grp))");
        createGroups(db);
    }
    private static void createGroups(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE groups(name TEXT PRIMARY KEY COLLATE NOCASE)");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {
        if (from < 2) {
            db.execSQL("ALTER TABLE reels ADD COLUMN ai_later INTEGER NOT NULL DEFAULT 0");
            createGroups(db);
        }
        if (from < 3) db.execSQL("ALTER TABLE reels ADD COLUMN edited_at INTEGER NOT NULL DEFAULT 0");
    }

    /** Called, on any thread, after the library changed. */
    public void onChange(Runnable r) { changed = r; }

    /** Everything a backup keeps. Reels without a link are only a video file, which a backup leaves out. */
    public Saved toSave() {
        Saved s = new Saved();
        s.reels.addAll(query("url IS NOT NULL", null));
        s.groups.addAll(ownGroups());
        s.learned.putAll(learned());
        return s;
    }

    /**
     * Adds a backup, all of it or nothing.
     * @param withoutCover gets the reels that could use the cover from the backup, by their place in it
     * @return how many reels were added
     */
    public int restore(Saved s, Map<Integer, Reel> withoutCover) {
        SQLiteDatabase db = getWritableDatabase();
        int added = 0;
        db.beginTransaction();
        try {
            for (int i = 0; i < s.reels.size(); i++) {
                Reel saved = s.reels.get(i), mine = byUrl(saved.url);
                if (mine == null) added++;
                else if (mine.olderThan(saved)) { saved.id = mine.id; saved.video = mine.video; saved.picture = mine.picture; }
                else continue;
                save(saved);
                if (saved.picture == null) withoutCover.put(i, saved);
            }
            for (String g : s.groups) addGroup(g);
            for (Map.Entry<String, Map<String, Integer>> w : s.learned.entrySet()) for (Map.Entry<String, Integer> g : w.getValue().entrySet()) {
                db.execSQL("INSERT OR IGNORE INTO learned VALUES(?,?,0)", new Object[]{w.getKey(), g.getKey()});
                // The higher count, not the sum: restoring twice must not make a word count twice.
                db.execSQL("UPDATE learned SET votes=MAX(votes,?) WHERE word=? AND grp=?", new Object[]{g.getValue(), w.getKey(), g.getKey()});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        return added;
    }

    /** Sets only the picture, so nothing that happened to the reel meanwhile is lost. */
    public void addPicture(Reel r, byte[] jpeg) throws IOException {
        String name = UUID.randomUUID() + ".jpg";
        try (OutputStream out = new FileOutputStream(pictureFile(name))) { out.write(jpeg); }
        ContentValues v = new ContentValues();
        v.put("picture", name);
        if (getWritableDatabase().update("reels", v, "id=? AND picture IS NULL", new String[]{"" + r.id}) == 0) pictureFile(name).delete();
    }

    public File videoFile(String name) { return file("videos", name); }
    public File pictureFile(String name) { return file("pictures", name); }
    private File file(String folder, String name) {
        File dir = new File(app.getFilesDir(), folder);
        dir.mkdirs();
        return new File(dir, name);
    }

    @Override public void save(Reel r) {
        if (r.savedAt == 0) r.savedAt = System.currentTimeMillis();
        if (r.id == 0) r.id = getWritableDatabase().insertOrThrow("reels", null, row(r));
        else getWritableDatabase().update("reels", row(r), "id=?", new String[]{"" + r.id});
        changed.run();
    }

    @Override public boolean saveIfWaiting(Reel r) {
        boolean saved = 0 < getWritableDatabase().update("reels", row(r), "id=? AND tries>=0", new String[]{"" + r.id});
        if (saved) changed.run();
        return saved;
    }

    @Override public void saveAndLearn(Reel r, Set<String> words) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            save(r);
            for (String w : words) {
                db.execSQL("INSERT OR IGNORE INTO learned VALUES(?,?,0)", new Object[]{w, r.group});
                db.execSQL("UPDATE learned SET votes=votes+1 WHERE word=? AND grp=?", new Object[]{w, r.group});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
    }

    private static ContentValues row(Reel r) {
        ContentValues v = new ContentValues();
        v.put("url", r.url); v.put("video", r.video); v.put("picture", r.picture); v.put("name", r.name); v.put("grp", r.group);
        v.put("note", r.note); v.put("tags", r.tags); v.put("tries", r.tries); v.put("cover_text", r.coverText); v.put("doubtful", r.check ? 1 : 0); v.put("ai_later", r.askAiLater ? 1 : 0); v.put("saved_at", r.savedAt); v.put("edited_at", r.editedAt);
        return v;
    }

    public void delete(Reel r) {
        getWritableDatabase().delete("reels", "id=?", new String[]{"" + r.id});
        deleteFiles(r.video, r.picture);
        changed.run();
    }
    /** Either may be null. */
    public void deleteFiles(String video, String picture) {
        if (video != null) videoFile(video).delete();
        if (picture != null) pictureFile(picture).delete();
    }

    @Override public Reel byId(long id) { return one("id=?", "" + id); }
    @Override public Reel byUrl(String url) { return url == null ? null : one("url=?", url); }
    @Override public List<Reel> waiting() {
        List<Reel> out = new ArrayList<Reel>();
        for (Reel r : query("url IS NOT NULL AND tries >= 0", null)) if (r.waiting()) out.add(0, r);
        return out;
    }
    /** Puts up to this many of the reels that missed the AI back in the queue, newest first. */
    public void askAiNow(int max) {
        getWritableDatabase().execSQL("UPDATE reels SET tries=0, ai_later=0 WHERE id IN (SELECT id FROM reels WHERE ai_later=1 ORDER BY saved_at DESC LIMIT " + max + ")");
    }

    /** Every group a reel can go to: the built-in ones and the user's own. */
    public List<String> allGroups() {
        Set<String> all = new LinkedHashSet<String>(Groups.builtIn());
        for (GroupSummary g : groups()) all.add(g.name);
        return new ArrayList<String>(all);
    }

    /** The words the user corrected most, e.g. "zumba: Evening class". */
    public List<String> corrections(int max) {
        List<String> out = new ArrayList<String>();
        Cursor c = getReadableDatabase().rawQuery("SELECT word, grp FROM learned ORDER BY votes DESC, rowid DESC LIMIT " + max, null);
        try { while (c.moveToNext()) out.add(c.getString(0) + ": " + c.getString(1)); } finally { c.close(); }
        return out;
    }
    private Reel one(String where, String arg) {
        List<Reel> l = query(where, new String[]{arg});
        return l.isEmpty() ? null : l.get(0);
    }

    /** Newest first. Every search word must appear in the name, group, tags, note or cover text. */
    public List<Reel> find(String group, String search) {
        StringBuilder w = new StringBuilder("1=1");
        List<String> args = new ArrayList<String>();
        if (group != null) { w.append(" AND grp=?"); args.add(group); }
        for (String t : (search == null ? "" : search.trim()).split("\\s+")) {
            if (t.isEmpty()) continue;
            w.append(" AND (name || ' ' || grp || ' ' || tags || ' ' || note || ' ' || cover_text) LIKE ? ESCAPE '\\'");
            args.add("%" + t.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        return query(w.toString(), args.toArray(new String[0]));
    }

    private List<Reel> query(String where, String[] args) {
        List<Reel> out = new ArrayList<Reel>();
        Cursor c = getReadableDatabase().query("reels", new String[]{"id", "url", "video", "name", "grp", "note", "saved_at", "tags", "tries", "picture", "cover_text", "doubtful", "ai_later", "edited_at"}, where, args, null, null, "saved_at DESC, id DESC");
        try {
            while (c.moveToNext()) {
                Reel r = new Reel();
                r.id = c.getLong(0); r.url = c.getString(1); r.video = c.getString(2); r.name = c.getString(3);
                r.group = c.getString(4); r.note = c.getString(5); r.savedAt = c.getLong(6); r.tags = c.getString(7); r.tries = c.getInt(8);
                r.picture = c.getString(9); r.coverText = c.getString(10); r.check = c.getInt(11) != 0; r.askAiLater = c.getInt(12) != 0; r.editedAt = c.getLong(13);
                out.add(r);
            }
        } finally { c.close(); }
        return out;
    }

    /** Groups in use, empty ones the user made, and always To sort. Most reels first, and for a tie the group with the newest reel. */
    public List<GroupSummary> groups() {
        List<GroupSummary> out = new ArrayList<GroupSummary>();
        Set<String> seen = new LinkedHashSet<String>();
        // With MAX(), SQLite takes the other plain columns, here the name, from that same newest row.
        Cursor c = getReadableDatabase().rawQuery("SELECT grp, COUNT(*), SUM(doubtful), name, MAX(saved_at) AS newest FROM reels GROUP BY grp ORDER BY COUNT(*) DESC, newest DESC", null);
        try { while (c.moveToNext()) { out.add(new GroupSummary(c.getString(0), c.getInt(1), c.getInt(2), c.getString(3))); seen.add(c.getString(0)); } } finally { c.close(); }
        List<String> empty = ownGroups();
        empty.add(Groups.UNSORTED);
        for (String g : empty) if (seen.add(g)) out.add(new GroupSummary(g, 0, 0, null));
        return out;
    }

    private List<String> ownGroups() {
        List<String> out = new ArrayList<String>();
        Cursor c = getReadableDatabase().rawQuery("SELECT name FROM groups ORDER BY name", null);
        try { while (c.moveToNext()) out.add(c.getString(0)); } finally { c.close(); }
        return out;
    }

    /** @return the group's name, which is the existing one if only capitals differ, or null when nothing was typed */
    public String addGroup(String typed) {
        String name = typed.trim().replaceAll("\\s+", " ");
        if (name.length() > MAX_GROUP_NAME) name = name.substring(0, MAX_GROUP_NAME).trim();
        if (name.isEmpty()) return null;
        for (String g : allGroups()) if (g.equalsIgnoreCase(name)) return g;
        getWritableDatabase().execSQL("INSERT OR IGNORE INTO groups VALUES(?)", new Object[]{name});
        return name;
    }

    /** Only removes a group that the user made and that has no reels. */
    public void removeGroup(String name) {
        getWritableDatabase().execSQL("DELETE FROM groups WHERE name=? AND NOT EXISTS(SELECT 1 FROM reels WHERE grp=?)", new Object[]{name, name});
    }

    @Override public Map<String, Map<String, Integer>> learned() {
        Map<String, Map<String, Integer>> out = new HashMap<String, Map<String, Integer>>();
        Cursor c = getReadableDatabase().rawQuery("SELECT word, grp, votes FROM learned", null);
        try {
            while (c.moveToNext()) {
                Map<String, Integer> m = out.get(c.getString(0));
                if (m == null) { m = new HashMap<String, Integer>(); out.put(c.getString(0), m); }
                m.put(c.getString(1), c.getInt(2));
            }
        } finally { c.close(); }
        return out;
    }
}
