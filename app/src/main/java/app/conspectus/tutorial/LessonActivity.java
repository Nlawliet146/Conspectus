package app.conspectus.tutorial;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.ui.LetterBar;
import app.conspectus.ui.Letters;
import app.conspectus.ui.TextChange;
import app.conspectus.ui.Ui;
import java.util.EnumSet;
import java.util.Set;

/** Plays one topic, or all of them, on practice screens. */
public final class LessonActivity extends Activity {
    private static final String TOPIC = "topic", ALL = "all", AT = "at", FINISHED = "finished";
    private static final int MARGIN_DP = 16, LIT_EDGE_DP = 4, READ_EDGE_DP = 8, CARD_GAP_DP = 14;
    private Lesson lesson;
    private PracticeScreens screens;
    private ViewGroup stage;
    private Spotlight spotlight;
    private View card;
    private boolean scrolled;

    static Intent of(Context c, Topic topic, boolean all) { return new Intent(c, LessonActivity.class).putExtra(TOPIC, topic.name()).putExtra(ALL, all); }
    static Set<Topic> finished(Intent result) { return topics(result.getExtras()); }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.lesson);
        Ui.prepare(this);
        stage = findViewById(R.id.stage); spotlight = findViewById(R.id.spotlight); card = findViewById(R.id.lessonCard);
        screens = new PracticeScreens(this);
        boolean all = getIntent().getBooleanExtra(ALL, false);
        lesson = state == null ? new Lesson(Topic.valueOf(getIntent().getStringExtra(TOPIC)), all)
            : new Lesson(Topic.valueOf(state.getString(TOPIC)), state.getInt(AT), all, topics(state));
        spotlight.onMissed(() -> Spotlight.shake(card));
        findViewById(R.id.close).setOnClickListener(v -> finish());
        findViewById(R.id.skip).setOnClickListener(v -> { lesson.skipTopic(); moved(); });
        findViewById(R.id.next).setOnClickListener(v -> next());
        // The keyboard and turning the phone change what fits where.
        findViewById(R.id.root).getViewTreeObserver().addOnGlobalLayoutListener(this::place);
        show();
    }

    private void next() { lesson.next(); moved(); }

    private void moved() {
        setResult(RESULT_OK, new Intent().putExtra(FINISHED, names(lesson.finished())));
        if (lesson.over()) finish(); else show();
    }

    private void show() {
        Step step = lesson.step();
        boolean tap = step.action == Step.Action.TAP, type = step.action == Step.Action.TYPE, letter = step.action == Step.Action.LETTER, read = step.action == Step.Action.READ;
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(stage.getWindowToken(), 0);
        screens.show(step, stage);
        Ui.wrapTyping(stage);
        scrolled = false;
        // Nothing on a practice screen works, except the field or the letters that the lesson asks to use.
        stage.setDescendantFocusability(type ? ViewGroup.FOCUS_BEFORE_DESCENDANTS : ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        stage.setImportantForAccessibility(type || letter ? View.IMPORTANT_FOR_ACCESSIBILITY_YES : View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        if (type) waitForWord(stage.findViewById(step.lit));
        if (letter) waitForLetter(stage.findViewById(step.lit));
        spotlight.setContentDescription(tap ? getString(step.label) : null);
        spotlight.setOnClickListener(tap ? v -> next() : null);
        spotlight.setClickable(tap);
        spotlight.setImportantForAccessibility(tap ? View.IMPORTANT_FOR_ACCESSIBILITY_YES : View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        ((TextView) findViewById(R.id.lessonTitle)).setText(lesson.topic().title);
        ((TextView) findViewById(R.id.lessonText)).setText(step.text);
        ((TextView) findViewById(R.id.progress)).setText(lesson.all ? getString(R.string.lesson_progress, lesson.topic().ordinal() + 1, Topic.values().length) : "");
        ((TextView) findViewById(R.id.next)).setText(lesson.lastTopic() ? R.string.lesson_done : R.string.lesson_next);
        findViewById(R.id.next).setVisibility(read ? View.VISIBLE : View.GONE);
        findViewById(R.id.skip).setVisibility(!read && lesson.all ? View.VISIBLE : View.GONE);
        findViewById(R.id.lessonFooter).setVisibility(read || lesson.all ? View.VISIBLE : View.GONE);
    }

    private void waitForWord(EditText field) {
        String word = getString(R.string.lesson_search_word);
        field.addTextChangedListener(new TextChange(() -> { if (field.getText().toString().trim().equalsIgnoreCase(word)) field.post(this::next); }));
    }

    private void waitForLetter(LetterBar bar) {
        int asked = Letters.of(getString(R.string.lesson_letters_word));
        bar.onPick(letter -> { if (letter == asked) { bar.onPick(more -> {}); bar.post(this::next); } });
    }

    /** Lights up the step's part of the screen and puts the card where there is room, below it if possible. */
    private void place() {
        Step step = lesson.step();
        View lit = stage.findViewById(step.lit);
        if (lesson.over() || lit == null || lit.getWidth() == 0 || card.getHeight() == 0) return;
        if (!scrolled) { scrolled = true; lit.requestRectangleOnScreen(new Rect(0, 0, lit.getWidth(), lit.getHeight()), true); }

        int gap = Ui.dp(this, CARD_GAP_DP), margin = Ui.dp(this, MARGIN_DP), height = stage.getHeight();
        int needed = card.getHeight() + gap + margin, lowest = height - card.getHeight();
        RectF area = litArea(step, lit);
        if (height - area.bottom < needed && area.top < needed) {
            // No room on either side, such as with the keyboard open. Asking for more than fits scrolls the part to the top.
            lit.requestRectangleOnScreen(new Rect(0, 0, lit.getWidth(), height), true);
            area = litArea(step, lit);
        }

        boolean below = height - area.bottom >= needed, above = !below && area.top >= needed;
        float top = below ? area.bottom + gap : above ? area.top - gap - card.getHeight() : area.bottom <= lowest ? area.bottom : Math.max(0, lowest - margin);
        // A part that leaves no room for the card is lit up to the card, or as a whole when the card must lie on it.
        if (top < area.bottom && !above && step.screen != Step.Screen.REEL && top - gap > area.top) area.bottom = Math.min(area.bottom, top - gap);
        card.setY(stage.getTop() + top); // the card is placed in the root, which has the status bar above the stage
        boolean letter = step.action == Step.Action.LETTER;
        spotlight.light(area, letter || step.action == Step.Action.TAP, letter || step.action == Step.Action.TYPE);
    }

    /** Where the lit part is on the stage, with a little room around it. */
    private RectF litArea(Step step, View v) {
        int edge = Ui.dp(this, step.action == Step.Action.READ ? READ_EDGE_DP : LIT_EDGE_DP);
        int[] at = new int[2], from = new int[2];
        v.getLocationInWindow(at);
        stage.getLocationInWindow(from);
        RectF area = new RectF(0, 0, v.getWidth(), v.getHeight());
        area.offset(at[0] - from[0], at[1] - from[1]);
        area.inset(-edge, -edge);
        return area;
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString(TOPIC, lesson.topic().name());
        out.putInt(AT, lesson.at());
        out.putStringArray(FINISHED, names(lesson.finished()));
    }

    private static String[] names(Set<Topic> topics) { return topics.stream().map(Topic::name).toArray(String[]::new); }
    private static Set<Topic> topics(Bundle b) {
        Set<Topic> out = EnumSet.noneOf(Topic.class);
        for (String name : b.getStringArray(FINISHED)) out.add(Topic.valueOf(name));
        return out;
    }
}
