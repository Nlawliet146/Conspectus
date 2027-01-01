package app.conspectus.settings;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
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

/** Where the user connects their own AI. A saved key is never shown again. */
public final class AiSettingsActivity extends Activity {
    private static final String MAKE_KEY = "https://aistudio.google.com/apikey";
    private AiSettings settings;
    private EditText key;
    private TextView state;

    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); // keeps the key out of screenshots
        setContentView(R.layout.ai_settings);
        Ui.prepare(this);
        ((TextView) findViewById(R.id.title)).setText(R.string.ai_title);
        settings = new AiSettings(this);
        key = findViewById(R.id.key);
        state = findViewById(R.id.state);
        findViewById(R.id.connect).setOnClickListener(v -> connect());
        findViewById(R.id.remove).setOnClickListener(v -> { settings.remove(); show(); });
        findViewById(R.id.make).setOnClickListener(v -> openKeyPage());
        show();
    }

    private void show() {
        boolean on = settings.connected();
        AnalystException.Reason p = settings.problem();
        state.setText(!on ? R.string.ai_off : p == null ? R.string.ai_on : message(p));
        findViewById(R.id.remove).setVisibility(on ? View.VISIBLE : View.GONE);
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
        state.setText(R.string.ai_checking);
        new Thread(() -> {
            AnalystException.Reason wrong = null;
            try { AiSettings.analystFor(typed).checkKey(); } catch (AnalystException e) { wrong = e.reason; }
            final AnalystException.Reason result = wrong;
            runOnUiThread(() -> { if (!isDestroyed()) { button.setEnabled(true); checked(typed, result); } });
        }, "check-key").start();
    }

    private void checked(String typed, AnalystException.Reason wrong) {
        // Being over a limit still means that the key is real.
        if (wrong != null && wrong != AnalystException.Reason.LIMIT_REACHED && wrong != AnalystException.Reason.BUSY) { state.setText(message(wrong)); return; }
        try { settings.save(typed); } catch (GeneralSecurityException | IOException e) { state.setText(R.string.ai_not_saved); return; }
        key.setText("");
        show();
        LimitNotice.clear(this);
        // Asked here, where the reason is clear, and never in the middle of a share.
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 0);
    }

    private void openKeyPage() {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(MAKE_KEY))); }
        catch (ActivityNotFoundException none) { Toast.makeText(this, R.string.no_open, Toast.LENGTH_LONG).show(); }
    }
}
