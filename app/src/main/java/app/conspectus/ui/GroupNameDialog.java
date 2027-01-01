package app.conspectus.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import app.conspectus.R;
import java.util.function.Consumer;

/** Asks for the name of a group. */
public final class GroupNameDialog {
    private GroupNameDialog() {}

    public static void add(Activity a, Consumer<String> typed) { show(a, "", new AlertDialog.Builder(a).setTitle(R.string.new_group), R.string.add, typed); }

    /** Renames a group, or deletes it. */
    public static void edit(Activity a, String name, Consumer<String> typed, Runnable delete) {
        show(a, name, new AlertDialog.Builder(a).setTitle(R.string.edit_group).setNeutralButton(R.string.delete, (d, w) -> delete.run()), R.string.rename, typed);
    }

    private static void show(Activity a, String now, AlertDialog.Builder builder, int ok, Consumer<String> typed) {
        EditText name = new EditText(a);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setImeOptions(EditorInfo.IME_ACTION_DONE);
        name.setHint(R.string.name_label);
        name.setText(now);
        name.setSelection(now.length());
        FrameLayout box = new FrameLayout(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 8), Ui.dp(a, 20), 0);
        box.addView(name);
        Ui.wrapTyping(box);
        AlertDialog d = builder.setView(box)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(ok, (dialog, which) -> typed.accept(name.getText().toString()))
            .create();
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        name.setOnEditorActionListener((v, action, key) -> { d.getButton(AlertDialog.BUTTON_POSITIVE).performClick(); return true; });
        name.requestFocus();
    }
}
