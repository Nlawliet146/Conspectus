package app.conspectus.ui;

import static org.junit.Assert.*;

import android.content.Context;
import app.conspectus.R;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class GroupColorsTest {
    private final Context app = RuntimeEnvironment.getApplication();

    @Test public void noTwoGroupsShareAColourWhileOneIsFree() {
        int colours = app.getResources().getStringArray(R.array.group_names).length - 1;
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < colours; i++) seen.add(GroupColors.fill(app, "Group " + i));
        assertEquals(colours, seen.size());
        assertFalse(seen.contains(GroupColors.fill(app, "To sort")));
        assertTrue(seen.contains(GroupColors.fill(app, "One too many")));
    }

    @Test public void aGroupKeepsItsColour() {
        assertEquals(app.getColor(R.color.food_fill), GroupColors.fill(app, "Food")); // the one next to its name
        int anime = GroupColors.fill(app, "Anime");
        GroupColors.fill(app, "Meme");
        assertEquals(anime, GroupColors.fill(app, "Anime"));
        GroupColors.renamed(app, "Anime", "Cartoons");
        assertEquals(anime, GroupColors.fill(app, "Cartoons"));
    }
}
