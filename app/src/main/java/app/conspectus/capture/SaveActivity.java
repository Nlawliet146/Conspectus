package app.conspectus.capture;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.cover.Pictures;
import app.conspectus.instagram.ReelLink;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.sorting.GroupNames;
import app.conspectus.sorting.Groups;
import app.conspectus.sorting.Sorter;
import app.conspectus.ui.FlowLayout;
import app.conspectus.ui.GroupColors;
import app.conspectus.ui.GroupNameDialog;
import app.conspectus.ui.Ui;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** For editing a reel, and for a reel that was shared as a video. */
public final class SaveActivity extends Activity {
    public static final String REEL_ID = "id";
    private SqliteReels store;
    // Read once, because every typed letter needs them.
    private Map<String, Map<String, Integer>> learned;
    private GroupNames groups;
    private static final int MAX_FRAME = 480; // pixels, more than the small picture needs
    private static final long KEEP_FREE = 200_000_000; // bytes; a full phone could not save anything any more
    private Reel reel;                 // the row being edited, or a new one
    /** What the fields held when an existing reel was opened, to tell what the user changed. Null for a new one. */
    private String openedName, openedTags, openedNote, openedGroup, openedLink;
    private EditText note, name, tags, link;
    private TextView status, save;
    private GroupNameDialog naming;
    private String group = Groups.UNSORTED;
    private boolean groupPicked, nameTyped, tagsTyped, filling, copying, saved;
    private String newVideo, newPicture; // copied for this screen, not yet in the database

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.save);
        Ui.prepare(this);
        findViewById(R.id.back).setOnClickListener(v -> onBackPressed());
        store = SqliteReels.get(this);
        learned = store.learned(); groups = store.groupNames();
        note = findViewById(R.id.note); name = findViewById(R.id.name); tags = findViewById(R.id.tags); link = findViewById(R.id.link);
        status = findViewById(R.id.status); save = findViewById(R.id.save);

        Intent in = getIntent();
        boolean fresh = state == null;
        boolean shared = Intent.ACTION_SEND.equals(in.getAction()); // by another app, which must not choose a saved reel
        long id = fresh ? shared ? 0 : in.getLongExtra(REEL_ID, 0) : state.getLong("id");
        reel = id == 0 ? null : store.byIdOrJoined(id);
        if (reel == null) reel = new Reel();

        filling = true;
        if (!fresh) {
            group = state.getString("group");
            groupPicked = state.getBoolean("groupPicked");
            nameTyped = state.getBoolean("nameTyped");
            tagsTyped = state.getBoolean("tagsTyped");
            newVideo = state.getString("newVideo"); newPicture = state.getString("newPicture");
            openedName = state.getString("openedName"); openedTags = state.getString("openedTags"); openedNote = state.getString("openedNote"); openedGroup = state.getString("openedGroup"); openedLink = state.getString("openedLink");
        } else if (reel.id != 0) {
            showExisting();
        } else if (shared) {
            readShare(in);
        }
        filling = false;
        showMode();
        naming = GroupNameDialog.toAdd(this, this::addGroup);
        new SummarySection(this, reel).show();
        showGroups();
        if (fresh && reel.id == 0) suggest();

        // Starting a copy again after a rotation is fine: an unfinished one was thrown away.
        if (shared && newVideo == null) {
            Uri stream = in.getParcelableExtra(Intent.EXTRA_STREAM);
            if (stream != null && "content".equals(stream.getScheme())) copyVideo(stream);
        }

        note.addTextChangedListener(new After() { @Override void changed() { suggest(); } });
        name.addTextChangedListener(new After() { @Override void changed() { nameTyped = name.length() > 0; } });
        tags.addTextChangedListener(new After() { @Override void changed() { tagsTyped = tags.length() > 0; } });
        link.addTextChangedListener(new After() { @Override void changed() { link.setError(null); } });
        save.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { save(); } });
        findViewById(R.id.delete).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { askDelete(); } });
        if (fresh && reel.id == 0) {
            note.requestFocus();
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        naming.restore(state);
    }

    private void readShare(Intent in) {
        CharSequence cs = in.getCharSequenceExtra(Intent.EXTRA_TEXT);
        String text = cs == null ? "" : cs.toString();
        String url = ReelLink.find(text);
        Reel old = store.byUrl(url);
        if (old != null) {
            reel = old;
            showExisting();
            show(getString(R.string.already));
            return;
        }
        if (url != null) link.setText(url);
        else if (!text.trim().isEmpty()) show(getString(R.string.bad_link));
        String subject = in.getStringExtra(Intent.EXTRA_SUBJECT);
        String words = ReelLink.textWithoutLinks((subject == null ? "" : subject + " ") + text);
        note.setText(words.length() > 2000 ? words.substring(0, 2000) : words);
    }

    private void showExisting() {
        note.setText(reel.note); name.setText(reel.name); tags.setText(reel.tags); link.setText(reel.url);
        openedNote = typed(note); openedName = typed(name); openedTags = typed(tags); openedGroup = reel.group; openedLink = typed(link);
        // A reel still waiting to be sorted should pick up whatever the user types now.
        boolean sorted = !reel.group.equals(Groups.UNSORTED);
        group = reel.group; groupPicked = sorted; nameTyped = sorted; tagsTyped = !reel.tags.isEmpty();
    }

    private static String typed(EditText field) { return field.getText().toString().trim(); }

    private void showMode() {
        boolean edit = reel.id != 0;
        ((TextView) findViewById(R.id.title)).setText(edit ? R.string.edit_title : R.string.save_title);
        save.setText(edit ? R.string.save_changes : R.string.save);
        findViewById(R.id.delete).setVisibility(edit ? View.VISIBLE : View.GONE);
    }

    private void show(String s) { status.setText(s); status.setVisibility(View.VISIBLE); }

    private void suggest() {
        if (filling) return;
        Sorter.Guess g = Sorter.guess(note.getText().toString(), learned, groups);
        filling = true;
        if (!nameTyped && (!g.name.isEmpty() || reel.id == 0)) name.setText(g.name);
        if (!tagsTyped) tags.setText(g.tags);
        filling = false;
        if (!groupPicked && !g.group.equals(group)) { group = g.group; showGroups(); }
    }

    private void showGroups() {
        FlowLayout box = findViewById(R.id.groups);
        box.removeAllViews();
        List<String> all = new ArrayList<>(groups.all());
        if (!all.contains(group)) all.add(group);
        for (String g : all) {
            int fill = GroupColors.fill(this, g);
            TextView chip = Ui.choice(this, g, g.equals(group), GroupColors.tint(this, g), fill, fill);
            chip.setOnClickListener(v -> pick(g));
            box.addView(chip);
        }
        TextView add = Ui.chip(this, "+ " + getString(R.string.new_group), getColor(R.color.ink), getColor(R.color.surface), getColor(R.color.line));
        add.setOnClickListener(v -> naming.show());
        box.addView(add);
    }

    private void pick(String g) { group = g; groupPicked = true; showGroups(); }

    private void addGroup(String typed) {
        String g = store.addGroup(typed);
        if (g == null) return;
        groups = store.groupNames();
        pick(g);
    }

    @Override public void onBackPressed() {
        if (!changed()) { super.onBackPressed(); return; }
        new AlertDialog.Builder(this).setTitle(R.string.discard_ask)
            .setNegativeButton(R.string.keep_editing, null)
            .setPositiveButton(R.string.discard, (d, w) -> finish()).show();
    }

    /** True when leaving would lose something that the user typed or picked. */
    private boolean changed() {
        if (openedName == null) return groupPicked || nameTyped || tagsTyped;
        return !typed(name).equals(openedName) || !typed(tags).equals(openedTags) || !typed(note).equals(openedNote)
            || !group.equals(openedGroup) || !typed(link).equals(openedLink);
    }

    private void askDelete() {
        new AlertDialog.Builder(this).setTitle(R.string.delete_ask).setMessage(R.string.delete_body)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete, (d, w) -> { store.delete(reel); finish(); }).show();
    }

    private void save() {
        if (copying) return;
        String typed = typed(link);
        // The library may have learned more about the reel while this screen was open, so everything starts from what it knows now.
        Reel now = reel.id == 0 ? null : store.byIdOrJoined(reel.id);
        String url = now != null && typed.equals(openedLink) ? now.url : ReelLink.find(typed); // its own link may have been found meanwhile
        String video = newVideo != null ? newVideo : now == null ? null : now.video;
        if (url == null && (video == null || !typed.isEmpty())) {
            link.setError(getString(typed.isEmpty() ? R.string.need_link : R.string.bad_link));
            link.requestFocus();
            return;
        }
        Reel same = store.byUrl(url);
        boolean joins = same != null && now == null; // pasted a link that is already saved: update that one
        boolean blank = openedName == null; // this screen started empty, so whatever is filled in is new
        if (joins) {
            now = same;
            if (newVideo == null) video = same.video;
        } else if (same != null && same.id != now.id) {
            link.setError(getString(R.string.already_other));
            link.requestFocus();
            return;
        }
        String words = typed(note), typedName = typed(name), typedTags = Sorter.cleanTags(typed(tags));
        boolean all = now == null; // new, or deleted meanwhile although the user wants it
        boolean moved = !all && now.id != reel.id && now.editedAt != 0; // guesses must not replace what the user chose in the other entry
        boolean newNote = all || (blank ? !words.isEmpty() : !words.equals(openedNote));
        boolean newName = !typedName.isEmpty() && (all || (blank ? nameTyped : !typedName.equals(openedName) && (nameTyped || !moved)));
        boolean newTags = all || (blank ? tagsTyped : !typed(tags).equals(openedTags) && (tagsTyped || !moved));
        boolean newGroup = all || (blank ? groupPicked : !group.equals(openedGroup) && (groupPicked || !moved));
        boolean bare = words.isEmpty() && !nameTyped && !groupPicked && !tagsTyped && (all || now.note.isEmpty()) && !moved;
        reel = all ? new Reel() : now;
        boolean groupChanged = groupPicked && newGroup && !(reel.id != 0 && group.equals(reel.group));
        String oldVideo = reel.video, oldPicture = reel.picture;
        if (newVideo != null) reel.picture = newPicture;
        reel.url = url; reel.video = video;
        if (newNote) reel.note = words;
        if (newGroup) reel.group = group;
        if (newTags) reel.tags = typedTags;
        if (newName) reel.name = typedName;
        if (reel.name.isEmpty()) reel.name = Ui.defaultName(this);
        new ReelFiler(store).saveEdited(reel, groupChanged, bare);
        if (reel.waiting() || reel.linkUnknown()) LookupJob.start(this);
        if (newVideo != null) store.deleteFiles(oldVideo, oldPicture);
        saved = true;
        Toast.makeText(this, getString(R.string.saved_to, reel.group, reel.name), Toast.LENGTH_SHORT).show();
        finish();
    }

    /** The share permission ends with this screen, so the video is copied into the app. */
    private void copyVideo(final Uri from) {
        final String file = UUID.randomUUID() + ".mp4", picture = UUID.randomUUID() + ".jpg";
        copying = true;
        save.setEnabled(false); save.setAlpha(.5f);
        show(getString(R.string.video_wait));
        new Thread("copy-video") {
            @Override public void run() {
                boolean done = false;
                try { copy(from, file, picture); done = true; }
                catch (IOException | RuntimeException e) { store.deleteFiles(file, picture); }
                final boolean ok = done;
                runOnUiThread(new Runnable() { @Override public void run() { copied(file, picture, ok); } });
            }
        }.start();
    }

    private void copied(String file, String picture, boolean ok) {
        if (isFinishing() || isDestroyed()) { store.deleteFiles(file, picture); return; }
        copying = false;
        save.setEnabled(true); save.setAlpha(1f);
        if (ok) { newVideo = file; newPicture = picture; }
        show(getString(ok ? R.string.video_ready : R.string.video_fail));
    }

    /** The other app decides how much comes, so there is a limit. */
    static void copy(InputStream in, OutputStream out, long room) throws IOException {
        byte[] b = new byte[1 << 16];
        for (int n; (n = in.read(b)) > 0; ) {
            room -= n;
            if (room < 0) throw new IOException("not enough space");
            out.write(b, 0, n);
        }
    }

    private void copy(Uri from, String file, String picture) throws IOException {
        File to = store.videoFile(file);
        try (InputStream in = getContentResolver().openInputStream(from); OutputStream out = new FileOutputStream(to)) {
            if (in == null) throw new IOException("empty");
            copy(in, out, to.getParentFile().getUsableSpace() - KEEP_FREE);
        }
        // A missing picture is no reason to lose the video.
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            m.setDataSource(to.getPath());
            Bitmap f = m.getScaledFrameAtTime(1000000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, MAX_FRAME, MAX_FRAME);
            if (f != null) Pictures.saveSmall(f, store.pictureFile(picture));
        } catch (RuntimeException | IOException noPicture) {
            store.pictureFile(picture).delete();
        } finally { m.release(); }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        naming.save(out);
        out.putLong("id", reel.id); out.putString("group", group); out.putString("newVideo", newVideo); out.putString("newPicture", newPicture);
        out.putString("openedName", openedName); out.putString("openedTags", openedTags); out.putString("openedNote", openedNote); out.putString("openedGroup", openedGroup); out.putString("openedLink", openedLink);
        out.putBoolean("tagsTyped", tagsTyped); out.putBoolean("groupPicked", groupPicked); out.putBoolean("nameTyped", nameTyped);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        naming.close();
        if (isFinishing() && !saved) store.deleteFiles(newVideo, newPicture);
    }

    private abstract class After implements TextWatcher {
        abstract void changed();
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void afterTextChanged(Editable e) { if (!filling) changed(); }
    }
}
