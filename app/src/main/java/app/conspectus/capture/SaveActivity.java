package app.conspectus.capture;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Bitmap;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.instagram.ReelLink;
import app.conspectus.lookup.LookupJob;
import app.conspectus.reels.Reel;
import app.conspectus.reels.ReelFiler;
import app.conspectus.reels.SqliteReels;
import app.conspectus.sorting.Groups;
import app.conspectus.sorting.Sorter;
import app.conspectus.ui.FlowLayout;
import app.conspectus.ui.Ui;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Opens from the share menu, from Add reel, and for editing. */
public final class SaveActivity extends Activity {
    public static final String REEL_ID = "id";
    private SqliteReels store;
    private Map<String, Map<String, Integer>> learned;
    private Reel reel;                 // the row being edited, or a new one
    private EditText note, name, tags, link;
    private TextView status, save;
    private String group = Groups.UNSORTED;
    private boolean groupPicked, nameTyped, tagsTyped, filling, copying, saved;
    private String newVideo;           // copied for this screen, not yet in the database

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.save);
        Ui.fitSystemBars(this);
        store = SqliteReels.get(this);
        learned = store.learned();
        note = findViewById(R.id.note); name = findViewById(R.id.name); tags = findViewById(R.id.tags); link = findViewById(R.id.link);
        status = findViewById(R.id.status); save = findViewById(R.id.save);

        Intent in = getIntent();
        boolean fresh = state == null;
        long id = fresh ? in.getLongExtra(REEL_ID, 0) : state.getLong("id");
        reel = id == 0 ? null : store.byId(id);
        if (reel == null) reel = new Reel();

        filling = true;
        if (!fresh) {
            group = state.getString("group");
            groupPicked = state.getBoolean("groupPicked");
            nameTyped = state.getBoolean("nameTyped");
            tagsTyped = state.getBoolean("tagsTyped");
            newVideo = state.getString("newVideo");
        } else if (reel.id != 0) {
            showExisting();
        } else if (Intent.ACTION_SEND.equals(in.getAction())) {
            readShare(in);
        }
        filling = false;
        showMode();
        showGroups();
        if (fresh && reel.id == 0) suggest();

        // Starting a copy again after a rotation is fine: an unfinished one was thrown away.
        if (Intent.ACTION_SEND.equals(in.getAction()) && newVideo == null) {
            Uri stream = in.getParcelableExtra(Intent.EXTRA_STREAM);
            if (stream != null && "content".equals(stream.getScheme())) copyVideo(stream);
        }

        note.addTextChangedListener(new After() { @Override void changed() { suggest(); } });
        name.addTextChangedListener(new After() { @Override void changed() { nameTyped = name.length() > 0; } });
        tags.addTextChangedListener(new After() { @Override void changed() { tagsTyped = tags.length() > 0; } });
        link.addTextChangedListener(new After() { @Override void changed() { link.setError(null); } });
        save.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { save(); } });
        findViewById(R.id.cancel).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { finish(); } });
        findViewById(R.id.delete).setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { askDelete(); } });
        if (fresh && reel.id == 0) {
            note.requestFocus();
            getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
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
        // A reel still waiting to be sorted should pick up whatever the user types now.
        boolean sorted = !reel.group.equals(Groups.UNSORTED);
        group = reel.group; groupPicked = sorted; nameTyped = sorted; tagsTyped = !reel.tags.isEmpty();
    }

    private void showMode() {
        boolean edit = reel.id != 0;
        ((TextView) findViewById(R.id.title)).setText(edit ? R.string.edit_title : R.string.save_title);
        save.setText(edit ? R.string.save_changes : R.string.save);
        findViewById(R.id.delete).setVisibility(edit ? View.VISIBLE : View.GONE);
    }

    private void show(String s) { status.setText(s); status.setVisibility(View.VISIBLE); }

    private void suggest() {
        if (filling) return;
        Sorter.Guess g = Sorter.guess(note.getText().toString(), learned);
        filling = true;
        if (!nameTyped && (!g.name.isEmpty() || reel.id == 0)) name.setText(g.name);
        if (!tagsTyped) tags.setText(g.tags);
        filling = false;
        if (!groupPicked && !g.group.equals(group)) { group = g.group; showGroups(); }
    }

    private void showGroups() {
        FlowLayout box = findViewById(R.id.groups);
        box.removeAllViews();
        Set<String> all = new LinkedHashSet<String>(Groups.builtIn());
        all.addAll(store.groupCounts().keySet());
        all.add(group);
        for (final String g : all) {
            TextView t = Ui.chip(this, Groups.emoji(g) + " " + g, g.equals(group));
            t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { pick(g); } });
            box.addView(t);
        }
        TextView add = Ui.chip(this, "+ " + getString(R.string.new_group), false);
        add.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { askGroup(); } });
        box.addView(add);
    }

    private void pick(String g) { group = g; groupPicked = true; showGroups(); }

    private void askGroup() {
        final EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        e.setHint(R.string.new_group);
        new AlertDialog.Builder(this).setTitle(R.string.new_group).setView(e)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.add, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { addGroup(e.getText().toString()); }
            }).show();
    }

    void addGroup(String typed) {
        String g = typed.trim().replaceAll("\\s+", " ");
        if (g.isEmpty()) return;
        // "travel" and "Travel" are the same group.
        Set<String> all = new LinkedHashSet<String>(Groups.builtIn());
        all.addAll(store.groupCounts().keySet());
        for (String old : all) if (old.equalsIgnoreCase(g)) { pick(old); return; }
        pick(g.length() > 30 ? g.substring(0, 30) : g);
    }

    private void askDelete() {
        new AlertDialog.Builder(this).setTitle(R.string.delete_ask).setMessage(R.string.delete_body)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete, new DialogInterface.OnClickListener() {
                @Override public void onClick(DialogInterface d, int w) { store.delete(reel); finish(); }
            }).show();
    }

    private void save() {
        if (copying) return;
        String typed = link.getText().toString().trim();
        String url = ReelLink.find(typed);
        String video = newVideo != null ? newVideo : reel.video;
        if (url == null && (video == null || !typed.isEmpty())) {
            link.setError(getString(typed.isEmpty() ? R.string.need_link : R.string.bad_link));
            link.requestFocus();
            return;
        }
        Reel same = store.byUrl(url);
        if (same != null && same.id != reel.id) {
            if (reel.id == 0) {
                // Pasted a link that is already saved: update that one.
                reel = same;
                if (newVideo == null) video = same.video;
            } else {
                link.setError(getString(R.string.already_other));
                link.requestFocus();
                return;
            }
        }
        String words = note.getText().toString().trim();
        String typedName = name.getText().toString().trim();
        boolean groupChanged = groupPicked && !(reel.id != 0 && group.equals(reel.group));
        boolean bare = words.isEmpty() && !nameTyped && !groupPicked && !tagsTyped;
        String oldVideo = reel.video;
        reel.url = url; reel.video = video; reel.note = words; reel.group = group;
        reel.tags = Sorter.cleanTags(tags.getText().toString());
        if (!typedName.isEmpty()) reel.name = typedName;
        else if (reel.name.isEmpty()) reel.name = Ui.defaultName(this);
        new ReelFiler(store).saveEdited(reel, groupChanged, bare);
        if (reel.waiting()) LookupJob.start(this);
        if (oldVideo != null && !oldVideo.equals(video)) store.deleteVideo(oldVideo);
        saved = true;
        Toast.makeText(this, getString(R.string.saved_to, reel.group, reel.name), Toast.LENGTH_SHORT).show();
        finish();
    }

    /** The share permission ends with this screen, so the video is copied into the app. */
    private void copyVideo(final Uri from) {
        final String file = UUID.randomUUID() + ".mp4";
        copying = true;
        save.setEnabled(false); save.setAlpha(.5f);
        show(getString(R.string.video_wait));
        new Thread("copy-video") {
            @Override public void run() {
                boolean done = false;
                try { copy(from, file); done = true; }
                catch (IOException | RuntimeException e) { store.deleteVideo(file); }
                final boolean ok = done;
                runOnUiThread(new Runnable() { @Override public void run() { copied(file, ok); } });
            }
        }.start();
    }

    private void copied(String file, boolean ok) {
        if (isFinishing() || isDestroyed()) { store.deleteVideo(file); return; }
        copying = false;
        save.setEnabled(true); save.setAlpha(1f);
        if (ok) newVideo = file;
        show(getString(ok ? R.string.video_ready : R.string.video_fail));
    }

    private void copy(Uri from, String file) throws IOException {
        File to = store.videoFile(file);
        to.getParentFile().mkdirs();
        try (InputStream in = getContentResolver().openInputStream(from); OutputStream out = new FileOutputStream(to)) {
            if (in == null) throw new IOException("empty");
            byte[] b = new byte[1 << 16];
            for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
        }
        // A missing picture is no reason to lose the video.
        MediaMetadataRetriever m = new MediaMetadataRetriever();
        try {
            m.setDataSource(to.getPath());
            Bitmap f = m.getFrameAtTime(1000000);
            if (f != null) {
                float s = Math.min(1f, 240f / Math.min(f.getWidth(), f.getHeight()));
                Bitmap small = Bitmap.createScaledBitmap(f, Math.max(1, Math.round(f.getWidth() * s)), Math.max(1, Math.round(f.getHeight() * s)), true);
                try (OutputStream out = new FileOutputStream(store.thumbFile(file))) { small.compress(Bitmap.CompressFormat.JPEG, 80, out); }
            }
        } catch (RuntimeException | IOException noPicture) {
            store.thumbFile(file).delete();
        } finally { m.release(); }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("id", reel.id); out.putString("group", group); out.putString("newVideo", newVideo);
        out.putBoolean("tagsTyped", tagsTyped); out.putBoolean("groupPicked", groupPicked); out.putBoolean("nameTyped", nameTyped);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (isFinishing() && !saved) store.deleteVideo(newVideo);
    }

    private abstract class After implements TextWatcher {
        abstract void changed();
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
        @Override public void afterTextChanged(Editable e) { if (!filling) changed(); }
    }
}
