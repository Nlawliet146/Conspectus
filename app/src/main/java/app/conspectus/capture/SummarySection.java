package app.conspectus.capture;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.lookup.Summary;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettingsActivity;

/** The summary of a saved reel, or the button that asks for one. It is stored as soon as it is there, not with the form around it. */
final class SummarySection {
    private final Activity activity;
    private final Reel reel;
    private final TextView summary, ask, problem;

    SummarySection(Activity activity, Reel reel) {
        this.activity = activity;
        this.reel = reel;
        summary = activity.findViewById(R.id.summary);
        ask = activity.findViewById(R.id.summarize);
        problem = activity.findViewById(R.id.summaryProblem);
        ask.setOnClickListener(v -> start());
    }

    void show() {
        boolean known = !reel.summary.isEmpty();
        activity.findViewById(R.id.summarySection).setVisibility(known || reel.id != 0 && reel.url != null ? View.VISIBLE : View.GONE);
        summary.setText(reel.summary);
        summary.setVisibility(known ? View.VISIBLE : View.GONE);
        activity.findViewById(R.id.summaryLabel).setVisibility(summary.getVisibility());
        ask.setVisibility(known ? View.GONE : View.VISIBLE);
        if (Summary.running(reel.id)) start(); // the screen was rebuilt meanwhile
    }

    private void start() {
        problem.setVisibility(View.GONE);
        working(true);
        Summary.start(activity, reel.id, this::finished);
    }

    private void working(boolean on) {
        ask.setText(on ? R.string.summarizing : R.string.summarize);
        ask.setEnabled(!on);
    }

    private void finished(Summary.Result result) {
        if (activity.isDestroyed()) return;
        working(false);
        switch (result) {
            case DONE:
                Reel now = SqliteReels.get(activity).byId(reel.id);
                if (now != null) reel.summary = now.summary;
                show();
                break;
            case NO_KEY: case KEY_REFUSED: activity.startActivity(new Intent(activity, AiSettingsActivity.class)); break;
            case LIMIT_REACHED: tell(R.string.summary_limit); break;
            case NOTHING_TO_READ: tell(R.string.summary_nothing); break;
            case UNAVAILABLE: tell(R.string.summary_unavailable); break;
        }
    }

    private void tell(int text) { problem.setText(text); problem.setVisibility(View.VISIBLE); }
}
