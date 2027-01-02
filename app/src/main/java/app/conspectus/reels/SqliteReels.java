package app.conspectus.reels;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import app.conspectus.instagram.ReelLink;
import app.conspectus.sorting.GroupNames;
import app.conspectus.sorting.Groups;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Everything is kept in one small database inside the app. */
public final class SqliteReels extends SQLiteOpenHelper implements ReelRepository {
    private static SqliteReels instance;
    private static SQLiteDatabase lastSetAside;
    /** SQLite refuses a question with about a thousand parts, and a pasted text can have more words than that. */
    private static final int MAX_SEARCH_WORDS = 50;
    private static final String FILE = "reels.db", PREFS = "library", DAMAGED = "damaged", LINKS_DUE = "links_due", NEWEST_FIRST = "saved_at DESC, id DESC";
    private final Context app;
    /** Covers of entries that an upgrade joined into another. They go once the upgrade is final. */
    private final List<String> leftOver = new ArrayList<>();
    /** Which entry took in another one, for screens that still show the other. */
    private final Map<Long, Long> joinedInto = new ConcurrentHashMap<>();
    private final AtomicLong lastId = new AtomicLong();
    private volatile Runnable changed = () -> {};

    public static synchronized SqliteReels get(Context c) {
        if (instance == null) instance = new SqliteReels(c.getApplicationContext());
        return instance;
    }

    private SqliteReels(Context c) { super(c, FILE, null, 6, db -> setAside(c, db)); app = c; }

    /** Android would delete a damaged database. This keeps it, out of Android's own backups, and the app goes on with a new one. */
    static synchronized void setAside(Context c, SQLiteDatabase db) {
        // Two threads can find the same damage. By the time the second one comes, a new database may be in its place.
        if (db == lastSetAside && !db.isOpen()) return;
        lastSetAside = db;
        if (db.isOpen()) db.close(); // while it is being opened, Android goes on with this same object
        File kept = new File(c.getNoBackupFilesDir(), FILE + ".damaged-" + System.currentTimeMillis());
        for (String part : new String[]{"", "-journal", "-wal", "-shm"}) new File(db.getPath() + part).renameTo(new File(kept + part));
        prefs(c).edit().putBoolean(DAMAGED, true).commit();
    }
    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }

    /** True after the saved reels were found damaged, until the user restored or made a backup. What is here now is not the whole library. */
    public boolean damaged() { return prefs(app).getBoolean(DAMAGED, false); }
    public void damageSettled() { prefs(app).edit().remove(DAMAGED).apply(); }

    @Override public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE reels(id INTEGER PRIMARY KEY, url TEXT UNIQUE, video TEXT, picture TEXT, name TEXT NOT NULL, grp TEXT NOT NULL, note TEXT NOT NULL, tags TEXT NOT NULL, cover_text TEXT NOT NULL, doubtful INTEGER NOT NULL, tries INTEGER NOT NULL, saved_at INTEGER NOT NULL, ai_later INTEGER NOT NULL DEFAULT 0, edited_at INTEGER NOT NULL DEFAULT 0, code TEXT, summary TEXT NOT NULL DEFAULT '')");
        createCodeIndex(db);
        db.execSQL("CREATE TABLE learned(word TEXT NOT NULL, grp TEXT NOT NULL, votes INTEGER NOT NULL, PRIMARY KEY(word, grp))");
        createGroups(db);
        createRenamed(db);
    }
    /** One entry per reel: code is what all links to a reel have in common. */
    private static void createCodeIndex(SQLiteDatabase db) { db.execSQL("CREATE UNIQUE INDEX one_per_reel ON reels(code)"); }
    private static void createRenamed(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE renamed(was TEXT PRIMARY KEY COLLATE NOCASE, now TEXT NOT NULL)");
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
        if (from < 4) createRenamed(db);
        if (from < 6) db.execSQL("ALTER TABLE reels ADD COLUMN summary TEXT NOT NULL DEFAULT ''"); // before the next step, which reads whole reels
        if (from < 5) joinDuplicates(db);
    }
    @Override public void onOpen(SQLiteDatabase db) {
        for (String picture : leftOver) deleteFiles(null, picture);
        leftOver.clear();
    }

    private void joinDuplicates(SQLiteDatabase db) {
        db.execSQL("ALTER TABLE reels ADD COLUMN code TEXT");
        Map<String, Reel> byCode = new HashMap<>();
        for (Reel r : query(db, "url IS NOT NULL", null)) {
            String code = ReelLink.identity(r.url);
            Reel other = byCode.get(code);
            byCode.put(code, other == null ? r : join(db, r, other, leftOver));
        }
        for (Reel r : byCode.values()) update(db, r);
        createCodeIndex(db);
        linkLeftOpen(); // share links may hide more of them
    }

    /** Leaves one entry for the reel. The caller stores it, and deletes the unused covers once that is final. */
    private static Reel join(SQLiteDatabase db, Reel a, Reel b, List<String> unused) {
        Reel keep = Duplicates.join(a, b), gone = keep == a ? b : a;
        boolean ownVideo = gone.video != null && !gone.video.equals(keep.video);
        if (ownVideo) { // an entry holds one video, and nobody was asked whether the other may go
            gone.url = null;
            gone.noCaptionNeeded();
            update(db, gone);
        } else db.delete("reels", "id=?", new String[]{"" + gone.id});
        if (!keep.summary.isEmpty()) db.execSQL("UPDATE reels SET summary=? WHERE id=?", new Object[]{keep.summary, keep.id});
        if (!ownVideo && !Objects.equals(gone.picture, keep.picture)) unused.add(gone.picture);
        return keep;
    }

    /** True while the reels behind some share links are still to be found, because they may be here twice. */
    public boolean linksDue() { return prefs(app).getBoolean(LINKS_DUE, false); }
    public void linksSettled() { prefs(app).edit().remove(LINKS_DUE).apply(); }
    public List<Reel> withUnknownLink() {
        List<Reel> out = new ArrayList<>();
        for (Reel r : query("url IS NOT NULL", null)) if (r.linkUnknown()) out.add(r);
        return out;
    }
    /** True when something is left to ask Instagram. */
    public boolean lookupDue() { return linksDue() || !waiting().isEmpty(); }

    /**
     * The reel behind a share link is known now. If the library has it already, the two become one.
     * @return the entry that is left, or null when the user deleted it meanwhile
     */
    public Reel linkFound(long id, String url) {
        List<String> unused = new ArrayList<>();
        SQLiteDatabase db = getWritableDatabase();
        Reel left, other;
        db.beginTransaction();
        try {
            Reel r = byId(id);
            other = byUrl(url);
            if (r == null) return null;
            r.url = url;
            left = other == null || other.id == id ? r : join(db, r, other, unused);
            update(db, left);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        if (left.id != id) joinedInto.put(id, left.id);
        else if (other != null && other.id != id) joinedInto.put(other.id, id);
        joinedInto.remove(left.id); // or two entries that took each other in would lead to one another for ever
        for (String picture : unused) deleteFiles(null, picture);
        changed.run();
        return left;
    }

    /** Called, on any thread, after the library changed. */
    public void onChange(Runnable r) { changed = r; }

    /** Everything a backup keeps. Reels without a link are only a video file, which a backup leaves out. */
    public Saved toSave() {
        Saved s = new Saved();
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction(); // all of it from the same moment
        try {
            s.reels.addAll(query("url IS NOT NULL", null));
            s.groups.addAll(ownGroups());
            s.renamed.putAll(renamed());
            s.learned.putAll(learned());
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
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
        Set<Long> fromBackup = new HashSet<>();
        db.beginTransaction();
        try {
            for (int i = 0; i < s.reels.size(); i++) {
                Reel saved = s.reels.get(i), mine = byUrl(saved.url);
                if (mine != null && mine.summary.isEmpty() && !saved.summary.isEmpty()) writeSummary(db, mine, saved.summary); // whichever edit is newer
                if (mine == null) added++;
                else if (fromBackup.contains(mine.id)) { // older backups can hold a reel twice
                    saved.id = mine.id;
                    saved = Duplicates.join(mine, saved);
                }
                else if (mine.olderThan(saved)) { saved.id = mine.id; saved.video = mine.video; saved.picture = mine.picture; }
                else continue;
                write(saved);
                if (mine == null) fromBackup.add(saved.id);
                if (saved.picture == null) withoutCover.put(i, saved);
            }
            for (String g : s.groups) insertGroup(g);
            for (Map.Entry<String, String> g : s.renamed.entrySet()) db.execSQL("INSERT OR IGNORE INTO renamed VALUES(?,?)", new Object[]{g.getKey(), g.getValue()});
            for (Map.Entry<String, Map<String, Integer>> w : s.learned.entrySet()) for (Map.Entry<String, Integer> g : w.getValue().entrySet()) {
                db.execSQL("INSERT OR IGNORE INTO learned VALUES(?,?,0)", new Object[]{w.getKey(), g.getKey()});
                // The higher count, not the sum: restoring twice must not make a word count twice.
                db.execSQL("UPDATE learned SET votes=MAX(votes,?) WHERE word=? AND grp=?", new Object[]{g.getValue(), w.getKey(), g.getKey()});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        changed.run();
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

    @Override public void save(Reel r) { write(r); changed.run(); }

    @Override public Reel saveIfNew(Reel r) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction(); // the background may be adding the same reel
        try {
            Reel old = byUrl(r.url);
            if (old != null) return old;
            write(r);
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        changed.run();
        return null;
    }

    /** Tells nobody, because a change must only be announced once it is final. */
    private void write(Reel r) {
        if (r.savedAt == 0) r.savedAt = System.currentTimeMillis();
        ContentValues v = row(r);
        SQLiteDatabase db = getWritableDatabase();
        if (r.id == 0) {
            v.put("summary", r.summary);
            v.put("id", newId(db));
            r.id = db.insertOrThrow("reels", null, v);
        } else {
            // The summary is not part of row(), as it can arrive while the user edits. With another link it is about another reel.
            db.execSQL("UPDATE reels SET summary='' WHERE id=? AND code IS NOT ?", new Object[]{r.id, v.getAsString("code")});
            if (db.update("reels", v, "id=?", new String[]{"" + r.id}) == 0) { // it went while the user was saving it
                r.id = 0;
                write(r);
                return;
            }
        }
        if (r.linkUnknown() && !r.waiting()) linkLeftOpen();
    }

    /** Never one that a deleted reel had, because a screen or the background may still mean that one. */
    private long newId(SQLiteDatabase db) {
        long now = System.currentTimeMillis(), highest = DatabaseUtils.longForQuery(db, "SELECT IFNULL(MAX(id), 0) FROM reels", null);
        return lastId.updateAndGet(last -> Math.max(now, Math.max(highest, last) + 1));
    }

    /** @return false when the reel was deleted or got another link meanwhile, and nothing was kept */
    public boolean setSummary(Reel r, String summary) {
        boolean kept = writeSummary(getWritableDatabase(), r, summary);
        if (kept) changed.run();
        return kept;
    }
    private static boolean writeSummary(SQLiteDatabase db, Reel r, String summary) {
        ContentValues v = new ContentValues();
        v.put("summary", summary);
        return db.update("reels", v, "id=? AND code=?", new String[]{"" + r.id, ReelLink.identity(r.url)}) > 0;
    }
    private static void update(SQLiteDatabase db, Reel r) { db.update("reels", row(r), "id=?", new String[]{"" + r.id}); }
    /** Nothing else will ask about this reel any more. */
    private void linkLeftOpen() { prefs(app).edit().putBoolean(LINKS_DUE, true).apply(); }

    @Override public boolean saveIfWaiting(Reel r) {
        boolean saved = 0 < getWritableDatabase().update("reels", row(r), "id=? AND tries>=0", new String[]{"" + r.id});
        if (saved && r.linkUnknown() && !r.waiting()) linkLeftOpen();
        if (saved) changed.run();
        return saved;
    }

    @Override public void saveAndLearn(Reel r, Set<String> words) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            write(r);
            for (String w : words) {
                db.execSQL("INSERT OR IGNORE INTO learned VALUES(?,?,0)", new Object[]{w, r.group});
                db.execSQL("UPDATE learned SET votes=votes+1 WHERE word=? AND grp=?", new Object[]{w, r.group});
            }
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        changed.run();
    }

    private static ContentValues row(Reel r) {
        ContentValues v = new ContentValues();
        v.put("url", r.url); v.put("code", r.url == null ? null : ReelLink.identity(r.url)); v.put("video", r.video); v.put("picture", r.picture); v.put("name", r.name); v.put("grp", r.group);
        v.put("note", r.note); v.put("tags", r.tags); v.put("tries", r.tries); v.put("cover_text", r.coverText); v.put("doubtful", r.check ? 1 : 0); v.put("ai_later", r.askAiLater ? 1 : 0); v.put("saved_at", r.savedAt); v.put("edited_at", r.editedAt);
        return v;
    }

    public void delete(Reel r) {
        SQLiteDatabase db = getWritableDatabase();
        Reel now;
        db.beginTransaction();
        try {
            now = byId(r.id);
            if (now == null) return; // joined with another entry, which has its files now
            db.delete("reels", "id=?", new String[]{"" + r.id});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        deleteFiles(now.video, now.picture);
        changed.run();
    }
    /** Either may be null. */
    public void deleteFiles(String video, String picture) {
        if (video != null) videoFile(video).delete();
        if (picture != null) pictureFile(picture).delete();
    }

    @Override public Reel byId(long id) { return one("id=?", "" + id); }
    /** The same, or when it is gone, the entry that took it in since the app was started. */
    public Reel byIdOrJoined(long id) {
        Reel r = byId(id);
        for (Long next = joinedInto.get(id); r == null && next != null; next = joinedInto.get(next)) r = byId(next);
        return r;
    }
    /** Finds the reel under any form of its link. */
    public Reel byUrl(String url) { return url == null ? null : one("code=?", ReelLink.identity(url)); }
    @Override public List<Reel> waiting() {
        List<Reel> out = new ArrayList<Reel>();
        for (Reel r : query("url IS NOT NULL AND tries >= 0", null)) if (r.waiting()) out.add(0, r);
        return out;
    }
    /** Puts up to this many of the reels that missed the AI back in the queue, newest first. */
    public void askAiNow(int max) {
        getWritableDatabase().execSQL("UPDATE reels SET tries=0, ai_later=0 WHERE id IN (SELECT id FROM reels WHERE ai_later=1 ORDER BY saved_at DESC LIMIT " + max + ")");
    }

    /** Every group there is: those with reels, and empty ones the user made. */
    public List<String> allGroups() {
        List<String> all = new ArrayList<String>();
        for (GroupSummary g : groups()) if (!g.name.equals(Groups.UNSORTED)) all.add(g.name);
        return all;
    }
    @Override public GroupNames groupNames() { return new GroupNames(allGroups(), renamed()); }

    private Map<String, String> renamed() {
        Map<String, String> out = new LinkedHashMap<String, String>();
        Cursor c = getReadableDatabase().rawQuery("SELECT was, now FROM renamed", null);
        try { while (c.moveToNext()) out.put(c.getString(0), c.getString(1)); } finally { c.close(); }
        return out;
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

    /** Newest first. Every search word must appear in the name, group, tags, note or cover text. Only the first words of a long text count. */
    public List<ListedReel> find(String group, String search) {
        StringBuilder w = new StringBuilder("1=1");
        List<String> args = new ArrayList<String>();
        if (group != null) { w.append(" AND grp=?"); args.add(group); }
        Set<String> words = new LinkedHashSet<String>(Arrays.asList((search == null ? "" : search.trim()).split("\\s+")));
        int used = 0;
        for (String t : words) {
            if (t.isEmpty()) continue;
            if (used++ == MAX_SEARCH_WORDS) break;
            w.append(" AND (name || ' ' || grp || ' ' || tags || ' ' || note || ' ' || cover_text || ' ' || summary) LIKE ? ESCAPE '\\'");
            args.add("%" + t.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
        }
        List<ListedReel> out = new ArrayList<ListedReel>();
        Cursor c = getReadableDatabase().query("reels", new String[]{"id", "url", "video", "name", "grp", "saved_at", "tags", "tries", "doubtful"}, w.toString(), args.toArray(new String[0]), null, null, NEWEST_FIRST);
        try {
            while (c.moveToNext()) {
                Reel r = new Reel();
                r.id = c.getLong(0); r.url = c.getString(1); r.video = c.getString(2); r.name = c.getString(3); r.group = c.getString(4);
                r.savedAt = c.getLong(5); r.tags = c.getString(6); r.tries = c.getInt(7); r.check = c.getInt(8) != 0;
                out.add(new ListedReel(r));
            }
        } finally { c.close(); }
        return out;
    }

    private List<Reel> query(String where, String[] args) { return query(getReadableDatabase(), where, args); }
    private static List<Reel> query(SQLiteDatabase db, String where, String[] args) {
        List<Reel> out = new ArrayList<Reel>();
        Cursor c = db.query("reels", new String[]{"id", "url", "video", "name", "grp", "note", "saved_at", "tags", "tries", "picture", "cover_text", "doubtful", "ai_later", "edited_at", "summary"}, where, args, null, null, NEWEST_FIRST);
        try {
            while (c.moveToNext()) {
                Reel r = new Reel();
                r.id = c.getLong(0); r.url = c.getString(1); r.video = c.getString(2); r.name = c.getString(3);
                r.group = c.getString(4); r.note = c.getString(5); r.savedAt = c.getLong(6); r.tags = c.getString(7); r.tries = c.getInt(8);
                r.picture = c.getString(9); r.coverText = c.getString(10); r.check = c.getInt(11) != 0; r.askAiLater = c.getInt(12) != 0; r.editedAt = c.getLong(13); r.summary = c.getString(14);
                out.add(r);
            }
        } finally { c.close(); }
        return out;
    }

    /** Groups in use, To sort among them, and empty ones the user made. Most reels first, and for a tie the group with the newest reel. */
    public List<GroupSummary> groups() {
        List<GroupSummary> out = new ArrayList<GroupSummary>();
        Set<String> seen = new LinkedHashSet<String>();
        // With MAX(), SQLite takes the other plain columns, here the name, from that same newest row.
        Cursor c = getReadableDatabase().rawQuery("SELECT grp, COUNT(*), SUM(doubtful), name, MAX(saved_at) AS newest FROM reels GROUP BY grp ORDER BY COUNT(*) DESC, newest DESC", null);
        try { while (c.moveToNext()) { out.add(new GroupSummary(c.getString(0), c.getInt(1), c.getInt(2), c.getString(3))); seen.add(c.getString(0)); } } finally { c.close(); }
        for (String g : ownGroups()) if (seen.add(g)) out.add(new GroupSummary(g, 0, 0, null));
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
        String name = insertGroup(typed);
        if (name != null) changed.run();
        return name;
    }
    private String insertGroup(String typed) {
        String name = GroupNames.tidy(typed);
        if (name.isEmpty()) return null;
        for (String g : allGroups()) if (g.equalsIgnoreCase(name)) return g;
        getWritableDatabase().execSQL("INSERT OR IGNORE INTO groups VALUES(?)", new Object[]{name});
        return name;
    }

    /**
     * Gives a group another name, also for reels to come. If a group with the new name exists, the two become one.
     * @return the name it has now, or null when nothing usable was typed
     */
    public String renameGroup(String from, String typed) {
        String to = GroupNames.tidy(typed);
        if (to.isEmpty() || to.equalsIgnoreCase(Groups.UNSORTED)) return null;
        for (String g : allGroups()) if (!g.equals(from) && g.equalsIgnoreCase(to)) to = g;
        if (to.equals(from)) return from;
        SQLiteDatabase db = getWritableDatabase();
        String[] names = {to, from};
        db.beginTransaction();
        try {
            moveReels(db, from, to);
            db.execSQL("UPDATE OR IGNORE groups SET name=? WHERE name=?", names);
            db.execSQL("DELETE FROM groups WHERE name=? AND name<>?", new Object[]{from, to});
            db.execSQL("INSERT INTO learned SELECT word, ?, votes FROM learned WHERE grp=? ON CONFLICT(word, grp) DO UPDATE SET votes=votes+excluded.votes", names);
            db.execSQL("DELETE FROM learned WHERE grp=?", new Object[]{from});
            db.execSQL("UPDATE renamed SET now=? WHERE now=?", names);
            db.execSQL("DELETE FROM renamed WHERE was=?", new Object[]{to});
            db.execSQL("INSERT OR REPLACE INTO renamed VALUES(?,?)", new Object[]{from, to});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        changed.run();
        return to;
    }

    /** Removes a group. Its reels go back to To sort, and words learned for it are forgotten. */
    public void deleteGroup(String name) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            moveReels(db, name, Groups.UNSORTED);
            for (String sql : new String[]{"DELETE FROM groups WHERE name=?", "DELETE FROM learned WHERE grp=?", "DELETE FROM renamed WHERE now=?"}) db.execSQL(sql, new Object[]{name});
            db.setTransactionSuccessful();
        } finally { db.endTransaction(); }
        changed.run();
    }

    /** Counts as an edit, so an older backup does not move them back. */
    private static void moveReels(SQLiteDatabase db, String from, String to) {
        db.execSQL("UPDATE reels SET grp=?, edited_at=? WHERE grp=?", new Object[]{to, System.currentTimeMillis(), from});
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
