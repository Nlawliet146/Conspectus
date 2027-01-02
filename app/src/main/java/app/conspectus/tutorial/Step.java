package app.conspectus.tutorial;

/** One moment of a lesson: a practice screen with one part lit up, and a line of text about it. */
final class Step {
    enum Screen { REEL, SHARE, SHARE_TO_APP, HOME, BY_NAME, RESULTS, GROUP, EDIT, SETTINGS }
    /** How the lesson moves on: by tapping the lit part, by typing the search word in it, by going to the letter in it, or with the Next button. */
    enum Action { TAP, TYPE, LETTER, READ }

    final Screen screen;
    final Practice practice;
    final Action action;
    /** View ids and string resources. The label names the lit part for screen readers. */
    final int lit, text, label;

    private Step(Screen screen, Practice practice, Action action, int lit, int text, int label) {
        this.screen = screen; this.practice = practice; this.action = action; this.lit = lit; this.text = text; this.label = label;
    }
    static Step tap(Screen screen, Practice practice, int lit, int text, int label) { return new Step(screen, practice, Action.TAP, lit, text, label); }
    static Step type(Screen screen, Practice practice, int lit, int text) { return new Step(screen, practice, Action.TYPE, lit, text, 0); }
    static Step letter(Screen screen, Practice practice, int lit, int text) { return new Step(screen, practice, Action.LETTER, lit, text, 0); }
    static Step read(Screen screen, Practice practice, int lit, int text) { return new Step(screen, practice, Action.READ, lit, text, 0); }
}
