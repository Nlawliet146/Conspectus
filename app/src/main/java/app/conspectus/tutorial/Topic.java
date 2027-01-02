package app.conspectus.tutorial;

import static app.conspectus.tutorial.Step.Screen.*;

import app.conspectus.R;

/** The lessons, in the order that Play all follows. Each one also works alone. */
enum Topic {
    SHARE(R.string.lesson_share, R.string.lesson_share_about,
        Step.tap(REEL, Practice.START, R.id.shareArrow, R.string.lesson_share_1, R.string.share_arrow),
        Step.tap(Step.Screen.SHARE, Practice.START, R.id.shareChoice, R.string.lesson_share_2, R.string.share_to),
        Step.tap(SHARE_TO_APP, Practice.START, R.id.shareChoice, R.string.lesson_share_3, R.string.app_name),
        Step.read(HOME, Practice.SHARED, R.id.card, R.string.lesson_share_4)),
    LINK(R.string.lesson_link, R.string.lesson_link_about,
        Step.tap(HOME, Practice.SHARED, R.id.linkBox, R.string.lesson_link_1, R.string.link_hint),
        Step.tap(HOME, Practice.LINK_PASTED, R.id.saveLink, R.string.lesson_link_2, R.string.save_link),
        Step.read(HOME, Practice.SAVED, R.id.card, R.string.lesson_link_3)),
    GROUP(R.string.lesson_group, R.string.lesson_group_about,
        Step.tap(HOME, Practice.SAVED, R.id.practiceTile, R.string.lesson_group_1, R.string.practice_travel),
        Step.read(Step.Screen.GROUP, Practice.SAVED, R.id.practiceReels, R.string.lesson_group_2)),
    FIX(R.string.lesson_fix, R.string.lesson_fix_about,
        Step.tap(Step.Screen.GROUP, Practice.SAVED, R.id.edit, R.string.lesson_fix_1, R.string.edit),
        Step.tap(EDIT, Practice.SAVED, R.id.practiceChip, R.string.lesson_fix_2, R.string.practice_food),
        Step.tap(EDIT, Practice.FOOD_PICKED, R.id.save, R.string.lesson_fix_3, R.string.save_changes),
        Step.read(HOME, Practice.MOVED, R.id.card, R.string.lesson_fix_4)),
    SEARCH(R.string.lesson_search, R.string.lesson_search_about,
        Step.type(HOME, Practice.MOVED, R.id.search, R.string.lesson_search_1),
        Step.read(RESULTS, Practice.MOVED, R.id.card, R.string.lesson_search_2)),
    LETTERS(R.string.lesson_letters, R.string.lesson_letters_about,
        Step.letter(HOME, Practice.MOVED, R.id.letters, R.string.lesson_letters_1),
        Step.tap(BY_NAME, Practice.MOVED, R.id.newestFirst, R.string.lesson_letters_2, R.string.newest_first),
        Step.read(HOME, Practice.MOVED, R.id.letters, R.string.lesson_letters_3)),
    OPEN(R.string.lesson_open, R.string.lesson_open_about,
        Step.tap(HOME, Practice.SHARED, R.id.open, R.string.lesson_open_1, R.string.practice_shimla),
        Step.read(REEL, Practice.SHARED, R.id.reel, R.string.lesson_open_2)),
    BACKUP(R.string.lesson_backup, R.string.lesson_backup_about,
        Step.tap(HOME, Practice.MOVED, R.id.settings, R.string.lesson_backup_1, R.string.settings),
        Step.tap(SETTINGS, Practice.MOVED, R.id.backUp, R.string.lesson_backup_2, R.string.back_up),
        Step.read(SETTINGS, Practice.BACKED_UP, R.id.backupState, R.string.lesson_backup_3));

    final int title, about;
    private final Step[] steps;
    Topic(int title, int about, Step... steps) { this.title = title; this.about = about; this.steps = steps; }

    Step step(int i) { return steps[i]; }
    int length() { return steps.length; }
}
