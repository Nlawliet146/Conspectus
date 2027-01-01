package app.conspectus.tutorial;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.ui.Ui;
import java.util.EnumSet;
import java.util.Set;

/** The list of topics, to play one of them or all. */
public final class TutorialActivity extends Activity {
    private static final int LESSON = 1;
    private static final String FINISHED = "finished";
    private final Set<Topic> finished = EnumSet.noneOf(Topic.class);

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.tutorial);
        Ui.prepare(this);
        ((TextView) findViewById(R.id.title)).setText(R.string.tutorial);
        findViewById(R.id.playAll).setOnClickListener(v -> play(Topic.values()[0], true));
        if (state != null) for (int i : state.getIntArray(FINISHED)) finished.add(Topic.values()[i]);
        show();
    }

    private void play(Topic topic, boolean all) { startActivityForResult(LessonActivity.of(this, topic, all), LESSON); }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        if (request != LESSON || data == null) return;
        finished.addAll(LessonActivity.finished(data));
        show();
    }

    private void show() {
        ((TextView) findViewById(R.id.intro)).setText(finished.size() == Topic.values().length ? R.string.tutorial_finished : R.string.tutorial_intro);
        ViewGroup topics = findViewById(R.id.topics);
        topics.removeAllViews();
        for (Topic t : Topic.values()) {
            View row = getLayoutInflater().inflate(R.layout.topic, topics, false);
            boolean done = finished.contains(t);
            ((TextView) row.findViewById(R.id.topicTitle)).setText(t.title);
            ((TextView) row.findViewById(R.id.topicAbout)).setText(t.about);
            TextView mark = row.findViewById(R.id.topicState);
            mark.setText(done ? R.string.lesson_done : R.string.lesson_play);
            mark.setTextColor(getColor(done ? R.color.muted : R.color.accent));
            row.setOnClickListener(v -> play(t, false));
            topics.addView(row);
        }
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putIntArray(FINISHED, finished.stream().mapToInt(Topic::ordinal).toArray());
    }
}
