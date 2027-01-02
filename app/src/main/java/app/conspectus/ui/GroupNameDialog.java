package app.conspectus.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import app.conspectus.R;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Asks for the name of a group. What was typed survives turning the phone. */
public final class GroupNameDialog {
    private static final String DRAFT = "group_name_draft";
    private final Activity activity;
    private final Supplier<String> now; // null for a new group
    private final Consumer<String> typed;
    private final Runnable delete;
    private AlertDialog box;
    private EditText name;

    private GroupNameDialog(Activity activity, Supplier<String> now, Consumer<String> typed, Runnable delete) {
        this.activity = activity; this.now = now; this.typed = typed; this.delete = delete;
    }

    public static GroupNameDialog toAdd(Activity a, Consumer<String> typed) { return new GroupNameDialog(a, null, typed, null); }

    /** Renames a group, or deletes it. */
    public static GroupNameDialog toEdit(Activity a, Supplier<String> now, Consumer<String> typed, Runnable delete) { return new GroupNameDialog(a, now, typed, delete); }

    public void show() { show(now == null ? "" : now.get()); }

    public void save(Bundle out) { if (box != null && box.isShowing()) out.putString(DRAFT, name.getText().toString()); }

    /** Opens the box again if it was open when the screen was last left. */
    public void restore(Bundle state) { if (state != null && state.containsKey(DRAFT)) show(state.getString(DRAFT)); }

    /** Call when the screen goes, or Android complains about a box without one. */
    public void close() { if (box != null) box.dismiss(); }

    private void show(String text) {
        name = new EditText(activity);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE);
        name.setHint(R.string.name_label);
        name.setText(text);
        name.setSelection(name.length());
        FrameLayout room = new FrameLayout(activity);
        room.setPadding(Ui.dp(activity, 20), Ui.dp(activity, 8), Ui.dp(activity, 20), 0);
        room.addView(name);
        Ui.wrapTyping(room);
        AlertDialog.Builder builder = new AlertDialog.Builder(activity).setTitle(now == null ? R.string.new_group : R.string.edit_group).setView(room)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(now == null ? R.string.add : R.string.rename, (d, w) -> typed.accept(name.getText().toString()));
        if (delete != null) builder.setNeutralButton(R.string.delete, (d, w) -> delete.run());
        box = builder.create();
        box.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        box.show();
        name.setOnEditorActionListener((v, action, key) -> { box.getButton(AlertDialog.BUTTON_POSITIVE).performClick(); return true; });
        name.requestFocus();
    }
}
