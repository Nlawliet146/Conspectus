package app.conspectus.tutorial;

import static org.junit.Assert.*;

import java.util.EnumSet;
import org.junit.Test;

public class LessonTest {
    private static void playTopic(Lesson l) { for (int i = l.topic().length(); i > 0; i--) l.next(); }

    @Test public void oneTopicAloneEndsAfterItsLastStep() {
        Lesson l = new Lesson(Topic.FIX, false);
        for (int i = 1; i < Topic.FIX.length(); i++) { l.next(); assertEquals(i, l.at()); assertFalse(l.over()); }
        l.next();
        assertTrue(l.over());
        assertEquals(EnumSet.of(Topic.FIX), l.finished());
    }

    @Test public void playAllGoesThroughEveryTopic() {
        Lesson l = new Lesson(Topic.SHARE, true);
        for (Topic t : Topic.values()) { assertEquals(t, l.topic()); assertEquals(0, l.at()); playTopic(l); }
        assertTrue(l.over());
        assertEquals(EnumSet.allOf(Topic.class), l.finished());
    }

    @Test public void aSkippedTopicIsNotFinished() {
        Lesson l = new Lesson(Topic.SHARE, true);
        l.next();
        l.skipTopic();
        assertEquals(Topic.LINK, l.topic());
        assertEquals(0, l.at());
        assertTrue(l.finished().isEmpty());
    }

    @Test public void skippingTheLastTopicEndsTheTutorial() {
        Lesson l = new Lesson(Topic.BACKUP, true);
        l.skipTopic();
        assertTrue(l.over());
    }
}
