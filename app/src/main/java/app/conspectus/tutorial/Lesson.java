package app.conspectus.tutorial;

import java.util.EnumSet;
import java.util.Set;

/** Where the user is in the tutorial: in one topic alone, or on the way through all of them. */
final class Lesson {
    final boolean all;
    private final Set<Topic> finished;
    private Topic topic;
    private int at;
    private boolean over;

    Lesson(Topic topic, boolean all) { this(topic, 0, all, EnumSet.noneOf(Topic.class)); }
    /** Goes on where an earlier one was. */
    Lesson(Topic topic, int at, boolean all, Set<Topic> finished) { this.topic = topic; this.at = at; this.all = all; this.finished = finished; }

    Topic topic() { return topic; }
    int at() { return at; }
    Step step() { return topic.step(at); }
    Set<Topic> finished() { return finished; }
    boolean over() { return over; }
    boolean lastTopic() { return !all || topic.ordinal() == Topic.values().length - 1; }

    void next() {
        if (at + 1 < topic.length()) { at++; return; }
        finished.add(topic);
        leaveTopic();
    }
    void skipTopic() { leaveTopic(); }

    private void leaveTopic() {
        if (lastTopic()) { over = true; return; }
        topic = Topic.values()[topic.ordinal() + 1];
        at = 0;
    }
}
