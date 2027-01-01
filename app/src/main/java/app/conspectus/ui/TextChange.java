package app.conspectus.ui;

import android.text.Editable;
import android.text.TextWatcher;

/** For screens that only care that a text changed. */
public final class TextChange implements TextWatcher {
    private final Runnable then;
    public TextChange(Runnable then) { this.then = then; }
    @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
    @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
    @Override public void afterTextChanged(Editable e) { then.run(); }
}
