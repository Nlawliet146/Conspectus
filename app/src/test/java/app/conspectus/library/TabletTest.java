package app.conspectus.library;

import static app.conspectus.ui.BackgroundTest.settle;
import static org.junit.Assert.*;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridView;
import android.widget.ListView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.capture.SaveActivity;
import app.conspectus.capture.ShareActivity;
import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import app.conspectus.ui.LetterBarTest;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "sw800dp-w800dp-h1280dp")
public class TabletTest {
    private SqliteReels store;
    private long clock = 1_800_000_000_000L;

    @Before public void emptyTheStore() {
        store = SqliteReels.get(RuntimeEnvironment.getApplication());
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        RuntimeEnvironment.getApplication().getSharedPreferences("ai", 0).edit().putBoolean("intro_done", true).commit();
    }

    private void save(String name) {
        Reel r = new Reel();
        r.url = "https://www.instagram.com/reel/Tab" + clock + "/"; r.group = "Travel"; r.name = name; r.savedAt = clock++;
        store.save(r);
    }
    private static <A extends Activity> A open(Class<A> screen) {
        A a = Robolectric.buildActivity(screen, new Intent().putExtra(GroupActivity.GROUP, "Travel")).setup().get();
        settle();
        return a;
    }
    private static ViewGroup row(Activity a, int i) { ListView l = a.findViewById(R.id.list); return (ViewGroup) l.getAdapter().getView(i, null, l); }
    private static String name(View card) { return ((TextView) card.findViewById(R.id.name)).getText().toString(); }

    @Test public void reelsAreInTwoColumnsAndAnOddOneKeepsItsSize() {
        save("Goa"); save("Manali"); save("Shimla");
        for (Activity a : new Activity[]{open(MainActivity.class), open(GroupActivity.class)}) {
            assertEquals(2, ((ListView) a.findViewById(R.id.list)).getAdapter().getCount());
            assertEquals("Shimla", name(row(a, 0).getChildAt(0)));
            assertEquals("Manali", name(row(a, 0).getChildAt(1)));
            assertEquals("Goa", name(row(a, 1).getChildAt(0)));
            assertEquals(View.INVISIBLE, row(a, 1).getChildAt(1).getVisibility());
        }
    }

    @Test public void aRowThatIsUsedAgainShowsBothReels() {
        save("Goa"); save("Manali"); save("Shimla");
        MainActivity a = open(MainActivity.class);
        ListView list = a.findViewById(R.id.list);
        ViewGroup again = (ViewGroup) list.getAdapter().getView(0, row(a, 1), list);
        assertEquals(View.VISIBLE, again.getChildAt(1).getVisibility());
        assertEquals("Manali", name(again.getChildAt(1)));
    }

    @Test @Config(qualifiers = "sw800dp-w1280dp-h800dp-land") public void aLetterGoesToItsReelsOnATurnedTablet() { aLetterGoesToItsReels(); }
    @Test public void aLetterGoesToItsReels() {
        for (int i = 0; i < 41; i++) for (String name : new String[]{"Zoo", "Momos", "Apples"}) save(name + i);
        MainActivity a = open(MainActivity.class);
        LetterBarTest.tap(a.findViewById(R.id.letters), 'M');
        settle();
        ListView list = a.findViewById(R.id.list);
        ViewGroup top = (ViewGroup) list.getChildAt(list.pointToPosition(1, list.getVerticalFadingEdgeLength() + 1) - list.getFirstVisiblePosition());
        assertTrue(name(top.getChildAt(0)).startsWith("Apples")); // 41 of them, so the last one shares its row
        assertTrue(name(top.getChildAt(1)).startsWith("Momos"));
    }

    @Test public void largeTextGetsTheWholeWidth() {
        RuntimeEnvironment.setFontScale(2);
        save("Goa"); save("Manali");
        assertEquals(1, row(open(GroupActivity.class), 0).getChildCount());
    }

    @Test public void allGroupsHasThreeColumns() { assertEquals(3, ((GridView) open(GroupsActivity.class).findViewById(R.id.grid)).getNumColumns()); }

    @Test public void fieldsStayNarrowInTheMiddle() {
        SaveActivity a = open(SaveActivity.class);
        View name = a.findViewById(R.id.name), column = (View) name.getParent();
        assertEquals(560, name.getWidth());
        assertEquals(column.getWidth(), name.getLeft() + name.getRight());
        assertEquals(560, a.findViewById(R.id.save).getWidth());
    }

    @Test public void tabletsStayUpright() { assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, open(MainActivity.class).getRequestedOrientation()); }
    @Test public void sharingDoesNotTurnInstagram() { assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, open(ShareActivity.class).getRequestedOrientation()); }
    @Test @Config(qualifiers = "sw400dp-w400dp-h900dp") public void phonesCanTurn() { assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, open(MainActivity.class).getRequestedOrientation()); }
}
