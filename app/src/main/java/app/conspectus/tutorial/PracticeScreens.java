package app.conspectus.tutorial;

import android.app.Activity;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.tutorial.Practice.Group;
import app.conspectus.tutorial.Practice.Reel;
import app.conspectus.ui.CardRow;
import app.conspectus.ui.GroupColors;
import app.conspectus.ui.LetterBar;
import app.conspectus.ui.Letters;
import app.conspectus.ui.Ui;
import java.util.Comparator;
import java.util.List;

/** Fills the app's own layouts with practice reels, so that the lessons look like the app. */
final class PracticeScreens {
    private static final int HOME_REELS = 4, CARD_DP = 64, GROUP_CARD_DP = 72;
    private final Activity activity;
    PracticeScreens(Activity activity) { this.activity = activity; }

    void show(Step step, ViewGroup stage) {
        stage.removeAllViews();
        switch (step.screen) {
            case REEL: inflate(R.layout.practice_reel, stage); break;
            case SHARE: shareMenu(stage, R.layout.practice_share); break;
            case SHARE_TO_APP: shareMenu(stage, R.layout.practice_share_to_app); break;
            case HOME: home(step.practice, stage); break;
            case BY_NAME: byName(step.practice, stage); break;
            case RESULTS: results(step.practice, stage); break;
            case GROUP: group(step.practice, stage); break;
            case EDIT: edit(step.practice, stage); break;
            case SETTINGS: settings(step.practice, stage); break;
        }
    }

    private View inflate(int layout, ViewGroup parent) {
        View v = activity.getLayoutInflater().inflate(layout, parent, false);
        parent.addView(v);
        return v;
    }

    private void shareMenu(ViewGroup stage, int menu) {
        inflate(R.layout.practice_reel, stage);
        inflate(menu, stage);
    }

    private void home(Practice practice, ViewGroup stage) {
        LinearLayout page = homePage(stage);
        View top = inflate(R.layout.home_top, page);
        if (practice == Practice.LINK_PASTED) text(top, R.id.link, R.string.practice_link);
        text(top, R.id.heading, R.string.just_saved);
        ViewGroup mosaic = top.findViewById(R.id.mosaic);
        for (Group g : practice.groups()) tile(practice, g, mosaic);
        View more = Ui.tile(activity, mosaic);
        more.setBackgroundResource(R.drawable.more_tile);
        text(more, R.id.name, R.string.more);
        text(more, R.id.line, R.string.all_groups);
        mosaic.addView(more);
        cards(practice, practice.reels().subList(0, HOME_REELS), false, page);
        letters(practice.reels(), stage);
    }

    private void byName(Practice practice, ViewGroup stage) {
        LinearLayout page = homePage(stage);
        View top = inflate(R.layout.home_top, page);
        top.findViewById(R.id.banner).setVisibility(View.GONE);
        top.findViewById(R.id.mosaic).setVisibility(View.GONE);
        text(top, R.id.heading, R.string.by_name);
        top.findViewById(R.id.newestFirst).setVisibility(View.VISIBLE);
        List<Reel> reels = practice.reels();
        reels.sort(Comparator.comparing(r -> activity.getString(r.name)));
        cards(practice, reels, false, page);
        letters(reels, stage);
    }

    private void letters(List<Reel> reels, ViewGroup stage) {
        boolean[] present = new boolean[Letters.COUNT];
        for (Reel r : reels) present[Letters.of(activity.getString(r.name))] = true;
        LetterBar bar = stage.findViewById(R.id.letters);
        bar.show(present);
        bar.setVisibility(View.VISIBLE);
    }

    private void results(Practice practice, ViewGroup stage) {
        LinearLayout page = homePage(stage);
        View top = inflate(R.layout.home_top, page);
        top.findViewById(R.id.banner).setVisibility(View.GONE);
        top.findViewById(R.id.mosaic).setVisibility(View.GONE);
        text(top, R.id.search, R.string.lesson_search_word);
        text(top, R.id.heading, R.string.found);
        cards(practice, List.of(Reel.SHIMLA), false, page);
    }

    /** The home screen up to its list, whose place a page takes that lays out all its cards. */
    private LinearLayout homePage(ViewGroup stage) {
        View home = inflate(R.layout.home, stage);
        if (Ui.largeText(activity)) ((FrameLayout.LayoutParams) home.findViewById(R.id.appName).getLayoutParams()).gravity = Gravity.START | Gravity.CENTER_VERTICAL;
        return pageInsteadOf(home.findViewById(R.id.list));
    }

    private void group(Practice practice, ViewGroup stage) {
        ViewGroup page = (ViewGroup) inflate(R.layout.group, stage);
        List<Reel> reels = practice.reels(Group.TRAVEL);
        text(page, R.id.title, Group.TRAVEL.name);
        TextView count = page.findViewById(R.id.titleCount);
        count.setText(String.valueOf(reels.size()));
        count.setTextColor(activity.getColor(Group.TRAVEL.tint));
        count.setVisibility(View.VISIBLE);
        TextView action = page.findViewById(R.id.action);
        action.setText(R.string.edit);
        action.setVisibility(View.VISIBLE);
        ((TextView) page.findViewById(R.id.search)).setHint(activity.getString(R.string.search_in, activity.getString(Group.TRAVEL.name)));
        page.findViewById(R.id.empty).setVisibility(View.GONE);
        cards(practice, reels, true, pageInsteadOf(page.findViewById(R.id.list)));
        letters(reels, stage);
    }

    private LinearLayout pageInsteadOf(View list) {
        ViewGroup parent = (ViewGroup) list.getParent();
        int place = parent.indexOfChild(list);
        ScrollView scroll = new ScrollView(activity);
        scroll.setVerticalScrollBarEnabled(false);
        LinearLayout page = new LinearLayout(activity);
        page.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(page);
        parent.removeViewAt(place);
        parent.addView(scroll, place, list.getLayoutParams());
        return page;
    }

    private void edit(Practice practice, ViewGroup stage) {
        View page = inflate(R.layout.save, stage);
        text(page, R.id.title, R.string.edit_title);
        text(page, R.id.name, Reel.MOMOS.name);
        text(page, R.id.tags, Reel.MOMOS.tags);
        text(page, R.id.link, R.string.practice_link);
        text(page, R.id.save, R.string.save_changes);
        page.findViewById(R.id.delete).setVisibility(View.VISIBLE);
        ViewGroup groups = page.findViewById(R.id.groups);
        Group picked = practice == Practice.FOOD_PICKED ? Group.FOOD : Group.TRAVEL;
        for (Group g : Group.values()) {
            int fill = activity.getColor(g.fill);
            TextView chip = Ui.choice(activity, activity.getString(g.name), g == picked, activity.getColor(g.tint), fill, fill);
            if (g == Group.FOOD) chip.setId(R.id.practiceChip);
            groups.addView(chip);
        }
        groups.addView(Ui.chip(activity, "+ " + activity.getString(R.string.new_group), activity.getColor(R.color.ink), activity.getColor(R.color.surface), activity.getColor(R.color.line)));
    }

    private void settings(Practice practice, ViewGroup stage) {
        View page = inflate(R.layout.settings, stage);
        text(page, R.id.title, R.string.settings);
        ViewGroup looks = page.findViewById(R.id.looks);
        int ink = activity.getColor(R.color.ink), surface = activity.getColor(R.color.surface), line = activity.getColor(R.color.line);
        for (int look : new int[] { R.string.look_phone, R.string.look_light, R.string.look_dark })
            looks.addView(Ui.choice(activity, activity.getString(look), look == R.string.look_phone, ink, surface, line));
        text(page, R.id.aiState, R.string.ai_off);
        if (practice == Practice.BACKED_UP) ((TextView) page.findViewById(R.id.backupState)).setText(activity.getString(R.string.backup_last, daysAgo(0)));
        else text(page, R.id.backupState, R.string.backup_never);
    }

    private String daysAgo(int days) {
        return DateUtils.formatDateTime(activity, System.currentTimeMillis() - days * DateUtils.DAY_IN_MILLIS, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_ABBREV_MONTH);
    }

    private void tile(Practice practice, Group g, ViewGroup mosaic) {
        List<Reel> reels = practice.reels(g);
        View tile = Ui.tile(activity, mosaic);
        tile.setBackground(GroupColors.tileOf(activity, activity.getColor(g.fill)));
        text(tile, R.id.name, g.name);
        TextView count = tile.findViewById(R.id.count);
        count.setText(String.valueOf(reels.size()));
        count.setTextColor(activity.getColor(g.tint));
        boolean largest = mosaic.getChildCount() == 0;
        String newest = activity.getString(reels.get(0).name), line = largest ? activity.getString(R.string.latest, newest) : newest;
        ((TextView) tile.findViewById(R.id.line)).setText(practice.toCheck(reels.get(0)) ? activity.getString(R.string.check_and_latest, activity.getString(R.string.to_check, 1), line) : line);
        if (g == Group.TRAVEL) tile.setId(R.id.practiceTile);
        mosaic.addView(tile);
    }

    private void cards(Practice practice, List<Reel> reels, boolean inGroup, ViewGroup page) {
        LinearLayout rows = new LinearLayout(activity);
        rows.setId(R.id.practiceReels);
        rows.setOrientation(LinearLayout.VERTICAL);
        page.addView(rows);
        for (int first = 0, columns = CardRow.columns(activity); first < reels.size(); first += columns) {
            CardRow row = new CardRow(activity);
            int cards = Math.min(columns, reels.size() - first);
            for (int c = 0; c < cards; c++) fill(row.getChildAt(c), practice, reels.get(first + c), inGroup);
            row.use(cards);
            rows.addView(row);
        }
    }

    private void fill(View row, Practice practice, Reel r, boolean inGroup) {
        Group g = practice.groupOf(r);
        int tint = activity.getColor(g.tint);
        boolean check = practice.toCheck(r);
        View card = row.findViewById(R.id.card);
        card.setMinimumHeight(Ui.dp(activity, inGroup ? GROUP_CARD_DP : CARD_DP));
        card.setBackground(GroupColors.rowOf(activity, activity.getColor(g.fill)));
        text(row, R.id.name, r.name);
        TextView group = row.findViewById(R.id.group), date = row.findViewById(R.id.date), tags = row.findViewById(R.id.tags);
        group.setText(g.name);
        group.setTextColor(tint);
        group.setVisibility(inGroup ? View.GONE : View.VISIBLE);
        date.setText(daysAgo(r.daysAgo));
        date.setVisibility(check && Ui.largeText(activity) ? View.GONE : View.VISIBLE);
        if (inGroup) tags.setText("#" + activity.getString(r.tags).replace(" ", " #")); else tags.setVisibility(View.GONE);
        row.findViewById(R.id.check).setVisibility(check ? View.VISIBLE : View.GONE);
        ((TextView) row.findViewById(R.id.edit)).setTextColor(tint);
    }

    private static void text(View in, int id, int string) {
        TextView t = in.findViewById(id);
        t.setText(string);
        if (t instanceof EditText) t.setSaveEnabled(false); // Android would put typed text back over the next screen
    }
}
