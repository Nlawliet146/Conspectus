package app.conspectus.ui;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import app.conspectus.R;
import java.util.function.Consumer;

/** Asks for the name of a new group. */
public final class NewGroupDialog {
    private NewGroupDialog() {}

    public static void show(Activity a, Consumer<String> typed) {
        EditText name = new EditText(a);
        name.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        name.setHint(R.string.name_label);
        FrameLayout box = new FrameLayout(a);
        box.setPadding(Ui.dp(a, 20), Ui.dp(a, 8), Ui.dp(a, 20), 0);
        box.addView(name);
        AlertDialog d = new AlertDialog.Builder(a).setTitle(R.string.new_group).setView(box)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.add, (dialog, which) -> typed.accept(name.getText().toString()))
            .create();
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        name.requestFocus();
    }
}
