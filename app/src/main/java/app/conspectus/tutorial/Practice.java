package app.conspectus.tutorial;

import app.conspectus.R;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** What the practice library looks like at one moment. It is made up, and never touches the saved reels. */
enum Practice {
    START, SHARED, LINK_PASTED, SAVED, FOOD_PICKED, MOVED, BACKED_UP;

    enum Group {
        TRAVEL(R.string.practice_travel, R.color.travel_fill, R.color.travel_tint),
        FOOD(R.string.practice_food, R.color.food_fill, R.color.food_tint),
        ANIME(R.string.practice_anime, R.color.style_fill, R.color.style_tint),
        MEME(R.string.practice_meme, R.color.funny_fill, R.color.funny_tint),
        FITNESS(R.string.practice_fitness, R.color.fitness_fill, R.color.fitness_tint);

        final int name, fill, tint;
        Group(int name, int fill, int tint) { this.name = name; this.fill = fill; this.tint = tint; }
    }

    enum Reel {
        MOMOS(R.string.practice_momos, R.string.practice_momos_tags, Group.TRAVEL, 0),
        SHIMLA(R.string.practice_shimla, R.string.practice_shimla_tags, Group.TRAVEL, 0),
        LUFFY(R.string.practice_luffy, 0, Group.ANIME, 1),
        CAT(R.string.practice_cat, 0, Group.MEME, 2),
        YOGA(R.string.practice_yoga, 0, Group.FITNESS, 2),
        PANEER(R.string.practice_paneer, 0, Group.FOOD, 3);

        final int name, tags, daysAgo;
        private final Group group;
        Reel(int name, int tags, Group group, int daysAgo) { this.name = name; this.tags = tags; this.group = group; this.daysAgo = daysAgo; }
    }

    /** Newest first. */
    List<Reel> reels() {
        List<Reel> out = new ArrayList<>(Arrays.asList(Reel.values()));
        if (!has(SAVED)) out.remove(Reel.MOMOS);
        if (!has(SHARED)) out.remove(Reel.SHIMLA);
        return out;
    }

    List<Reel> reels(Group group) {
        List<Reel> out = new ArrayList<>();
        for (Reel r : reels()) if (groupOf(r) == group) out.add(r);
        return out;
    }

    /** Largest first, as on the home screen. */
    List<Group> groups() {
        List<Group> out = new ArrayList<>(Arrays.asList(Group.values()));
        out.sort(Comparator.comparing(g -> -reels(g).size()));
        return out;
    }

    Group groupOf(Reel r) { return r == Reel.MOMOS && has(MOVED) ? Group.FOOD : r.group; }
    /** The app was not sure about the momos until the user moved them. */
    boolean toCheck(Reel r) { return r == Reel.MOMOS && !has(MOVED); }
    private boolean has(Practice earlier) { return compareTo(earlier) >= 0; }
}
