package app.conspectus.settings;

import android.app.Activity;
import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import app.conspectus.R;
import app.conspectus.ai.AnalystException;
import app.conspectus.ui.Ui;
import java.io.IOException;
import java.security.GeneralSecurityException;

/** Where the user connects their own AI, offered once when the app is first opened. A saved key is never shown again. */
public final class AiSettingsActivity extends Activity {
    private static final String WELCOME = "welcome";
    private AiSettings settings;
    private EditText key;
    private TextView state;
    private boolean welcome;

    /** The step of the first visit that offers a free key, and can be skipped. */
    public static Intent firstVisit(Context c) { return new Intent(c, AiSettingsActivity.class).putExtra(WELCOME, true); }

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); // keeps the key out of screenshots
        setContentView(R.layout.ai_settings);
        Ui.prepare(this);
        welcome = getIntent().getBooleanExtra(WELCOME, false);
        ((TextView) findViewById(R.id.title)).setText(welcome ? R.string.welcome_title : R.string.ai_title);
        findViewById(R.id.back).setVisibility(welcome ? View.GONE : View.VISIBLE);
        settings = new AiSettings(this);
        key = findViewById(R.id.key);
        state = findViewById(R.id.state);
        findViewById(R.id.connect).setOnClickListener(v -> connect());
        findViewById(R.id.remove).setOnClickListener(v -> { settings.remove(); show(); });
        findViewById(R.id.make).setOnClickListener(v -> openKeyPage());
        findViewById(R.id.skip).setOnClickListener(v -> finish());
        findViewById(R.id.done).setOnClickListener(v -> finish());
        show();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (welcome && isFinishing()) settings.introDone();
    }

    private void show() {
        boolean on = settings.connected();
        // On the first visit, "Not connected" would only read as a fault.
        if (on || !welcome) tell(state(settings)); else state.setVisibility(View.GONE);
        show(R.id.remove, on && !welcome);
        show(R.id.skip, !on && welcome);
        boolean finished = on && welcome; // nothing is left to do here but go on
        show(R.id.done, finished);
        for (int step : new int[]{R.id.make, R.id.keyLabel, R.id.key, R.id.connect}) show(step, !finished);
    }

    private void show(int view, boolean visible) { findViewById(view).setVisibility(visible ? View.VISIBLE : View.GONE); }

    private void tell(int message) { state.setText(message); state.setVisibility(View.VISIBLE); }

    /** Says in one line how the AI is doing. */
    static int state(AiSettings s) {
        AnalystException.Reason p = s.problem();
        return !s.connected() ? R.string.ai_off : p == null ? R.string.ai_on : message(p);
    }

    private static int message(AnalystException.Reason r) {
        switch (r) {
            case KEY_REFUSED: return R.string.ai_refused;
            case LIMIT_REACHED: return R.string.ai_limit;
            default: return R.string.ai_unavailable;
        }
    }

    private void connect() {
        final String typed = key.getText().toString().trim();
        if (typed.isEmpty() || !typed.matches("[\\x21-\\x7E]+")) { key.setError(getString(R.string.ai_need_key)); return; }
        final View button = findViewById(R.id.connect);
        button.setEnabled(false);
        tell(R.string.ai_checking);
        new Thread(() -> {
            final int answer = check(typed);
            runOnUiThread(() -> { if (!isDestroyed()) { button.setEnabled(true); checked(answer); } });
        }, "check-key").start();
    }

    private int check(String typed) {
        try {
            AnalystException.Reason wrong = settings.connect(typed);
            return wrong == null ? R.string.ai_on : message(wrong);
        } catch (GeneralSecurityException | IOException e) { return R.string.ai_not_saved; }
    }

    private void checked(int answer) {
        if (answer != R.string.ai_on) { tell(answer); return; }
        key.setText("");
        show();
        LimitNotice.clear(this);
        // Asked here, where the reason is clear, and never in the middle of a share.
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 0);
    }

    private void openKeyPage() {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(AiSettings.MAKE_KEY))); }
        catch (ActivityNotFoundException none) { Toast.makeText(this, R.string.no_open, Toast.LENGTH_LONG).show(); }
    }
}
