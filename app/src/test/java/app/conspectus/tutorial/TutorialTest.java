package app.conspectus.tutorial;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.backup.Backup;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.SettingsActivity;
import app.conspectus.ui.LetterBarTest;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h900dp")
public class TutorialTest {
    private static final int KEYBOARD = 280;

    private static LessonActivity play(Topic t, boolean all) {
        return Robolectric.buildActivity(LessonActivity.class, LessonActivity.of(RuntimeEnvironment.getApplication(), t, all)).setup().get();
    }
    private static String text(Activity a, int id) { return ((TextView) a.findViewById(id)).getText().toString(); }

    /** Does what the step asks for, the way a user would. */
    private static void obey(LessonActivity a) {
        View spotlight = a.findViewById(R.id.spotlight), next = a.findViewById(R.id.next);
        if (next.getVisibility() == View.VISIBLE) next.performClick();
        else if (spotlight.isClickable()) spotlight.performClick();
        else if (a.getString(R.string.lesson_letters_1).equals(text(a, R.id.lessonText))) LetterBarTest.tap(a.findViewById(R.id.letters), 'S');
        else ((EditText) a.findViewById(R.id.search)).setText("Snow ");
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test public void settingsOpensTheListAndATopicPlaysAlone() {
        SettingsActivity settings = Robolectric.setupActivity(SettingsActivity.class);
        settings.findViewById(R.id.tutorial).performClick();
        TutorialActivity list = Robolectric.buildActivity(TutorialActivity.class, shadowOf(settings).getNextStartedActivity()).setup().get();
        ViewGroup topics = list.findViewById(R.id.topics);
        assertEquals(Topic.values().length, topics.getChildCount());
        topics.getChildAt(Topic.SEARCH.ordinal()).performClick();
        Intent asked = shadowOf(list).getNextStartedActivityForResult().intent;
        LessonActivity lesson = Robolectric.buildActivity(LessonActivity.class, asked).setup().get();
        assertEquals("Search", text(lesson, R.id.lessonTitle));
        assertEquals(View.GONE, lesson.findViewById(R.id.skip).getVisibility());
        obey(lesson); obey(lesson);
        assertTrue(lesson.isFinishing());
        shadowOf(list).receiveResult(asked, Activity.RESULT_OK, shadowOf(lesson).getResultIntent());
        assertEquals("Done", ((TextView) topics.getChildAt(Topic.SEARCH.ordinal()).findViewById(R.id.topicState)).getText().toString());
    }

    @Test public void everyStepLightsUpSomethingAndSavesNothing() {
        LessonActivity a = play(Topic.SHARE, true);
        int savedBefore = SqliteReels.get(a).find(null, "").size(); // other tests share this store
        for (Topic t : Topic.values()) for (int i = 0; i < t.length(); i++) {
            assertEquals(a.getString(t.step(i).text), text(a, R.id.lessonText));
            assertNotNull(t + " " + i, a.findViewById(R.id.stage).findViewById(t.step(i).lit));
            obey(a);
        }
        assertTrue(a.isFinishing());
        assertFalse(Backup.on(a));
        assertEquals(Topic.values().length, LessonActivity.finished(shadowOf(a).getResultIntent()).size());
        assertEquals(savedBefore, SqliteReels.get(a).find(null, "").size());
        // Practice groups must not use up the colours of real ones.
        assertTrue(a.getSharedPreferences("group_colors", 0).getAll().isEmpty());
    }

    @Test public void onlyTheLetterThatIsAskedForGoesOn() {
        LessonActivity a = play(Topic.LETTERS, false);
        LetterBarTest.tap(a.findViewById(R.id.letters), 'C');
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(a.getString(R.string.lesson_letters_1), text(a, R.id.lessonText));
        obey(a);
        assertEquals(a.getString(R.string.lesson_letters_2), text(a, R.id.lessonText));
    }

    @Test public void skipGoesToTheNextTopicAndCloseLeaves() {
        LessonActivity a = play(Topic.SHARE, true);
        a.findViewById(R.id.skip).performClick();
        assertEquals("Paste a link", text(a, R.id.lessonTitle));
        a.findViewById(R.id.close).performClick();
        assertTrue(a.isFinishing());
    }

    /** Android 15 draws behind the system bars, so the page starts below them. */
    private static void showBars(Activity a, int keyboard) {
        a.findViewById(R.id.root).dispatchApplyWindowInsets(new WindowInsets.Builder()
            .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, 48, 0, 24)).setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, keyboard)).build());
        shadowOf(Looper.getMainLooper()).idle();
    }
    private static Rect onScreen(View v) {
        int[] at = new int[2];
        v.getLocationInWindow(at);
        return new Rect(at[0], at[1], at[0] + v.getWidth(), at[1] + v.getHeight());
    }

    private static void playWithoutCoveringWhatToUse() {
        LessonActivity a = play(Topic.SHARE, true);
        for (Topic t : Topic.values()) for (int i = 0; i < t.length(); i++) {
            Step step = t.step(i);
            showBars(a, step.action == Step.Action.TYPE ? KEYBOARD : 0);
            Rect card = onScreen(a.findViewById(R.id.lessonCard)), lit = onScreen(a.findViewById(R.id.stage).findViewById(step.lit));
            if (step.action != Step.Action.READ) assertFalse(t + " " + i + ": " + card + " covers " + lit, Rect.intersects(card, lit));
            assertTrue(t + " " + i + ": " + card, card.top >= 48 && card.bottom <= a.findViewById(R.id.root).getHeight() - (step.action == Step.Action.TYPE ? KEYBOARD : 24));
            obey(a);
        }
    }

    @Config(sdk = 35, qualifiers = "w360dp-h780dp-mdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test public void theCardNeverCoversWhatToUse() { playWithoutCoveringWhatToUse(); }

    @Config(sdk = 35, qualifiers = "w360dp-h640dp-mdpi", fontScale = 2f) @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Test public void theCardNeverCoversWhatToUseOnASmallPhoneWithLargeText() { playWithoutCoveringWhatToUse(); }

    @Test public void turningThePhoneKeepsThePlace() {
        ActivityController<LessonActivity> c = Robolectric.buildActivity(LessonActivity.class, LessonActivity.of(RuntimeEnvironment.getApplication(), Topic.FIX, true)).setup();
        obey(c.get());
        c.recreate();
        assertEquals("This reel is about food. Tap Food.", text(c.get(), R.id.lessonText));
    }
}
