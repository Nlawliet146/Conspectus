package app.conspectus.reels;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything is kept in one small database inside the app. */
public final class SqliteReels extends SQLiteOpenHelper implements ReelRepository {
    private static SqliteReels instance;
    private final Context app;

    public static synchronized SqliteReels get(Context c) {
        if (instance == null) instance = new SqliteReels(c.getApplicationContext());
        return instance;
    }

    private SqliteReels(Context c) { super(c, "reels.db", null, 1); app = c; }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE reels(id INTEGER PRIMARY KEY, url TEXT UNIQUE, video TEXT, name TEXT NOT NULL, grp TEXT NOT NULL, note TEXT NOT NULL, tags TEXT NOT NULL, tries INTEGER NOT NULL, saved_at INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE learned(word TEXT NOT NULL, grp TEXT NOT NULL, votes INTEGER NOT NULL, PRIMARY KEY(word, grp))");
    }
    @Override public void onUpgrade(SQLiteDatabase db, int from, int to) {}

    public File videoFile(String name) { return new File(new File(app.getFilesDir(), "videos"), name); }
    public File thumbFile(String video) { return videoFile(video + ".jpg"); }

    @Override public void save(Reel r) {
        if (r.savedAt == 0) r.savedAt = System.currentTimeMillis();
        if (r.id == 0) r.id = getWritableDatabase().insertOrThrow("reels", null, row(r));
        else getWritableDatabase().update("reels", row(r), "id=?", new String[]{"" + r.id});
    }

    @Override public void saveIfWaiting(Reel r) {
        getWritableDatabase().update("reels", row(r), "id=? AND tries>=0", new String[]{"" + r.id});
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
        v.put("url", r.url); v.put("video", r.video); v.put("name", r.name); v.put("grp", r.group);
        v.put("note", r.note); v.put("tags", r.tags); v.put("tries", r.tries); v.put("saved_at", r.savedAt);
        return v;
    }

    public void delete(Reel r) {
        getWritableDatabase().delete("reels", "id=?", new String[]{"" + r.id});
        deleteVideo(r.video);
    }
    public void deleteVideo(String video) {
        if (video != null) { videoFile(video).delete(); thumbFile(video).delete(); }
    }

    @Override public Reel byId(long id) { return one("id=?", "" + id); }
    @Override public Reel byUrl(String url) { return url == null ? null : one("url=?", url); }
    @Override public List<Reel> waiting() {
        List<Reel> out = new ArrayList<Reel>();
        for (Reel r : query("url IS NOT NULL AND tries >= 0", null)) if (r.waiting()) out.add(0, r);
        return out;
    }
    private Reel one(String where, String arg) {
        List<Reel> l = query(where, new String[]{arg});
        return l.isEmpty() ? null : l.get(0);
    }

    /** Newest first. Every search word must appear in the name, group, tags or note. */
    public List<Reel> find(String group, String search) {
        StringBuilder w = new StringBuilder("1=1");
        List<String> args = new ArrayList<String>();
        if (group != null) { w.append(" AND grp=?"); args.add(group); }
        for (String t : (search == null ? "" : search.trim()).split("\\s+")) {
            if (t.isEmpty()) continue;
            w.append(" AND (name || ' ' || grp || ' ' || tags || ' ' || note) LIKE ? ESCAPE '\\'");
            args.add("%" + t.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        return query(w.toString(), args.toArray(new String[0]));
    }

    private List<Reel> query(String where, String[] args) {
        List<Reel> out = new ArrayList<Reel>();
        Cursor c = getReadableDatabase().query("reels", new String[]{"id", "url", "video", "name", "grp", "note", "saved_at", "tags", "tries"}, where, args, null, null, "saved_at DESC, id DESC");
        try {
            while (c.moveToNext()) {
                Reel r = new Reel();
                r.id = c.getLong(0); r.url = c.getString(1); r.video = c.getString(2); r.name = c.getString(3);
                r.group = c.getString(4); r.note = c.getString(5); r.savedAt = c.getLong(6); r.tags = c.getString(7); r.tries = c.getInt(8);
                out.add(r);
            }
        } finally { c.close(); }
        return out;
    }

    /** Groups in use with how many reels each holds, biggest first. */
    public Map<String, Integer> groupCounts() {
        Map<String, Integer> out = new LinkedHashMap<String, Integer>();
        Cursor c = getReadableDatabase().rawQuery("SELECT grp, COUNT(*) FROM reels GROUP BY grp ORDER BY COUNT(*) DESC, grp", null);
        try { while (c.moveToNext()) out.put(c.getString(0), c.getInt(1)); } finally { c.close(); }
        return out;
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
