package app.conspectus.library;

import static org.junit.Assert.*;
import static app.conspectus.ui.BackgroundTest.settle;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import app.conspectus.R;
import app.conspectus.ai.AnalystException;
import app.conspectus.capture.SaveActivity;
import app.conspectus.lookup.DuplicateNotice;
import app.conspectus.reels.ListedReel;
import app.conspectus.reels.Reel;
import app.conspectus.reels.SqliteReels;
import app.conspectus.settings.AiSettings;
import app.conspectus.settings.AiSettingsActivity;
import app.conspectus.sorting.Groups;
import app.conspectus.ui.LetterBarTest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w400dp-h900dp")
public class HomeScreenTest {
    private static final String LINK = "https://www.instagram.com/reel/";
    private SqliteReels store;
    private long clock = 1_800_000_000_000L;

    /** The store outlives a test, as it outlives a screen in the app. */
    @Before public void emptyTheStore() {
        store = SqliteReels.get(RuntimeEnvironment.getApplication());
        for (ListedReel r : store.find(null, "")) store.delete(store.byId(r.id));
        ai().edit().putBoolean("intro_done", true).commit();
    }

    private static SharedPreferences ai() { return RuntimeEnvironment.getApplication().getSharedPreferences("ai", 0); }

    private Reel save(String group, String name) {
        Reel r = new Reel();
        r.url = LINK + "Code" + clock + "/"; r.group = group; r.name = name; r.savedAt = clock++;
        store.save(r);
        return r;
    }
    private static MainActivity home() {
        MainActivity a = Robolectric.setupActivity(MainActivity.class);
        settle();
        return a;
    }
    private static String text(View v, int id) { return ((TextView) v.findViewById(id)).getText().toString(); }
    private static List<String> tiles(MainActivity a) {
        ViewGroup mosaic = a.findViewById(R.id.mosaic);
        List<String> out = new ArrayList<>();
        for (int i = 0; i < mosaic.getChildCount(); i++) out.add(text(mosaic.getChildAt(i), R.id.name) + "|" + text(mosaic.getChildAt(i), R.id.line));
        return out;
    }
    private static View card(MainActivity a, int i) { ListView l = a.findViewById(R.id.list); return l.getAdapter().getView(i, null, l); }

    @Test public void aDamagedLibraryIsSaidAndCanBeRestored() throws java.io.IOException {
        java.io.File database = new java.io.File(store.getReadableDatabase().getPath());
        store.close();
        java.nio.file.Files.write(database.toPath(), "this is no database, whatever it was before".getBytes());
        MainActivity a = home();
        Dialog said = ShadowDialog.getLatestDialog();
        assertEquals(a.getString(R.string.damaged_title), shadowOf((android.app.AlertDialog) said).getTitle());
        ((android.app.AlertDialog) said).getButton(Dialog.BUTTON_POSITIVE).performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(Intent.ACTION_OPEN_DOCUMENT, shadowOf(a).getNextStartedActivityForResult().intent.getAction());
        store.damageSettled();
    }

    @Test public void largestGroupComesFirstAndToSortKeepsItsPlace() {
        save("Food", "Momos");
        for (int i = 0; i < 3; i++) save("Travel", "Trip " + i);
        for (int i = 0; i < 2; i++) save("Tech", "Excel " + i);
        Reel doubtful = save("Food", "Dosa"); doubtful.check = true; store.save(doubtful);
        save("Home", "Plants"); save("Music", "Guitar"); save(Groups.UNSORTED, "Odd");
        assertEquals(Arrays.asList("Travel|Latest: Trip 2", "To sort|Needs a group", "Food|1 to check", "Tech|Excel 1", "Music|Guitar", "...|1 more group"), tiles(home()));
    }

    @Test public void withoutReelsTheHomeScreenShowsHowToStart() {
        MainActivity a = home();
        assertEquals(View.VISIBLE, a.findViewById(R.id.firstReel).getVisibility());
        assertEquals(View.VISIBLE, a.findViewById(R.id.linkBox).getVisibility());
        for (int hidden : new int[]{R.id.search, R.id.mosaic, R.id.heading, R.id.empty}) assertEquals(View.GONE, a.findViewById(hidden).getVisibility());
    }

    @Test public void tappingAReelOpensItAndEditEditsIt() {
        Reel r = save("Travel", "Shimla");
        MainActivity a = home();
        shadowOf(a.getPackageManager()).addActivityIfNotPresent(new ComponentName("com.instagram.android", "x"));
        card(a, 0).findViewById(R.id.open).performClick();
        Intent opened = shadowOf(a).getNextStartedActivity();
        assertEquals(r.url, opened.getDataString());
        assertEquals("com.instagram.android", opened.getPackage());
        card(a, 0).findViewById(R.id.edit).performClick();
        assertEquals(r.id, shadowOf(a).getNextStartedActivity().getLongExtra(SaveActivity.REEL_ID, 0));
    }

    @Test public void pastedLinkIsSavedOnceAndBadLinkStaysInTheBox() {
        MainActivity a = home();
        EditText link = a.findViewById(R.id.link);
        link.setText("look " + LINK + "DAbc_12-x/?igsh=1");
        a.findViewById(R.id.saveLink).performClick();
        settle();
        assertEquals("", link.getText().toString());
        assertEquals(1, store.find(null, "").size());
        assertEquals(a.getString(R.string.looking), text(card(a, 0), R.id.date));

        link.setText(LINK + "DAbc_12-x/");
        a.findViewById(R.id.saveLink).performClick();
        assertEquals(1, store.find(null, "").size());
        assertTrue(text(a.findViewById(R.id.banner), R.id.linkMessage).startsWith("Reel already there"));

        link.setText("hello");
        a.findViewById(R.id.saveLink).performClick();
        assertEquals("hello", link.getText().toString());
        assertEquals(a.getString(R.string.bad_link), text(a.findViewById(R.id.banner), R.id.linkMessage));
    }

    @Test public void searchShowsResultsInsteadOfGroups() {
        save("Travel", "Shimla"); save("Food", "Momos");
        MainActivity a = home();
        ((EditText) a.findViewById(R.id.search)).setText("shim");
        settle();
        assertEquals(View.GONE, a.findViewById(R.id.mosaic).getVisibility());
        assertEquals("Shimla", text(card(a, 0), R.id.name));
        assertEquals(1, ((ListView) a.findViewById(R.id.list)).getAdapter().getCount());
    }

    private static List<String> names(Activity a) {
        ListView l = a.findViewById(R.id.list);
        List<String> out = new ArrayList<>();
        for (int i = l.getHeaderViewsCount(); i < l.getAdapter().getCount(); i++) out.add(((ListedReel) l.getAdapter().getItem(i)).name);
        return out;
    }
    private static void tapLetter(Activity a, char letter) { LetterBarTest.tap(a.findViewById(R.id.letters), letter); settle(); }

    @Test public void aLetterSortsByNameAndNewestFirstGoesBack() {
        for (String name : new String[]{"shimla", "Élan", "10 tips", "\uD83C\uDFD4 Manali", "Eggs", "दिल्ली"}) save("Travel", name);
        MainActivity a = home();
        List<String> newest = names(a);
        tapLetter(a, 'M');
        assertEquals(Arrays.asList("Eggs", "Élan", "\uD83C\uDFD4 Manali", "shimla", "10 tips", "दिल्ली"), names(a));
        for (int hidden : new int[]{R.id.banner, R.id.mosaic}) assertEquals(View.GONE, a.findViewById(hidden).getVisibility());
        a.findViewById(R.id.newestFirst).performClick();
        settle();
        assertEquals(newest, names(a));
        assertEquals(View.VISIBLE, a.findViewById(R.id.mosaic).getVisibility());
        tapLetter(a, 'E');
        a.onBackPressed();
        settle();
        assertEquals(newest, names(a));
        assertFalse(a.isFinishing());
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land") public void aLetterGoesToItsReelsOnAShortPhone() { aLetterGoesToItsReels(); }
    @Test public void aLetterGoesToItsReels() {
        for (int i = 0; i < 40; i++) for (String name : new String[]{"Zoo", "Momos", "Apples"}) save("Travel", name + i);
        MainActivity a = home();
        tapLetter(a, 'M');
        assertTrue(topName(a).startsWith("Momos"));
        tapLetter(a, 'N'); // nothing there, so the next one
        assertTrue(topName(a).startsWith("Zoo"));
    }
    /** The reel where the list stops fading. */
    private static String topName(Activity a) {
        ListView list = a.findViewById(R.id.list);
        return text(list.getChildAt(list.pointToPosition(1, list.getVerticalFadingEdgeLength() + 1) - list.getFirstVisiblePosition()), R.id.name);
    }

    @Test public void theOrderByNameSurvivesTurningThePhoneAndASearch() {
        save("Travel", "Apples"); save("Travel", "Zoo"); save("Travel", "Momos");
        ActivityController<GroupActivity> screen = Robolectric.buildActivity(GroupActivity.class, new Intent().putExtra(GroupActivity.GROUP, "Travel")).setup();
        settle();
        assertEquals(View.GONE, screen.get().findViewById(R.id.byName).getVisibility());
        tapLetter(screen.get(), 'Z');
        screen.recreate();
        settle();
        EditText search = screen.get().findViewById(R.id.search);
        search.setText("o");
        settle();
        assertEquals(Arrays.asList("Momos", "Zoo"), names(screen.get()));
        assertEquals(View.GONE, screen.get().findViewById(R.id.letters).getVisibility());
        search.setText("");
        settle();
        assertEquals(Arrays.asList("Apples", "Momos", "Zoo"), names(screen.get()));
        assertEquals(View.VISIBLE, screen.get().findViewById(R.id.byName).getVisibility());
    }

    @Test public void deletingTheLastReelByNameLeadsBackToTheStart() {
        Reel r = save("Travel", "Apples");
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();
        settle();
        tapLetter(screen.get(), 'A');
        store.delete(store.byId(r.id));
        screen.pause().resume();
        settle();
        assertEquals(View.GONE, screen.get().findViewById(R.id.letters).getVisibility());
        assertEquals(View.VISIBLE, screen.get().findViewById(R.id.firstReel).getVisibility());
        save("Travel", "Zoo");
        screen.pause().resume();
        settle();
        assertEquals(View.VISIBLE, screen.get().findViewById(R.id.mosaic).getVisibility());
    }

    @Test public void aHugeWordInSearchFindsNothingAndBreaksNothing() {
        save("Travel", "Shimla");
        MainActivity a = home();
        ((EditText) a.findViewById(R.id.search)).setText(new String(new char[60_000]).replace('\0', 'a'));
        settle();
        assertEquals(View.VISIBLE, a.findViewById(R.id.empty).getVisibility());
    }

    @Test public void tilesFollowTheLibrary() {
        save("Travel", "Shimla"); save("Food", "Momos"); save("Tech", "Excel");
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();
        settle();
        View first = ((ViewGroup) screen.get().findViewById(R.id.mosaic)).getChildAt(0);
        assertEquals(4, tiles(screen.get()).size());
        store.deleteGroup("Tech"); store.deleteGroup("Food"); save("Travel", "Manali");
        screen.pause().resume();
        settle();
        assertEquals(Arrays.asList("Travel|Latest: Manali", "To sort|Needs a group", "...|All groups"), tiles(screen.get()));
        assertSame("updated, not rebuilt", first, ((ViewGroup) screen.get().findViewById(R.id.mosaic)).getChildAt(0));
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land") public void aSearchSurvivesTurningAShortPhone() { aSearchSurvivesTurningThePhone(); }
    @Test public void aSearchSurvivesTurningThePhone() {
        save("Travel", "Shimla"); save("Food", "Momos");
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();
        ((EditText) screen.get().findViewById(R.id.search)).setText("shim");
        screen.recreate();
        settle();
        ListView list = screen.get().findViewById(R.id.list);
        assertEquals(1, list.getAdapter().getCount() - list.getHeaderViewsCount());
    }

    @Test public void aVeryLongNameDoesNotFillTheScreenWithTheMessage() {
        Reel r = save("Travel", new String(new char[Reel.MAX_NAME]).replace('\0', 'a'));
        assertTrue(DuplicateNotice.text(RuntimeEnvironment.getApplication(), r).length() < 110);
        assertTrue(DuplicateNotice.text(RuntimeEnvironment.getApplication(), save("Travel", "Shimla Trip")).endsWith("Shimla Trip"));
    }

    @Test public void aMessageSurvivesTurningThePhone() {
        ActivityController<MainActivity> screen = Robolectric.buildActivity(MainActivity.class).setup();
        ((EditText) screen.get().findViewById(R.id.link)).setText("hello");
        screen.get().findViewById(R.id.saveLink).performClick();
        screen.recreate();
        TextView message = screen.get().findViewById(R.id.linkMessage);
        assertEquals(View.VISIBLE, message.getVisibility());
        assertEquals(screen.get().getString(R.string.bad_link), message.getText().toString());
    }

    @Test public void aHalfTypedGroupNameSurvivesTurningThePhone() {
        ActivityController<GroupActivity> screen = Robolectric.buildActivity(GroupActivity.class, new Intent().putExtra(GroupActivity.GROUP, "Travel")).setup();
        screen.get().findViewById(R.id.action).performClick();
        Dialog first = ShadowDialog.getLatestDialog();
        ((EditText) first.getCurrentFocus()).setText("Trips in");
        screen.recreate();
        Dialog second = ShadowDialog.getLatestDialog();
        assertFalse(first.isShowing());
        assertTrue(second != first && second.isShowing());
        assertEquals("Trips in", ((EditText) second.getCurrentFocus()).getText().toString());
    }

    @Test @Config(qualifiers = "w640dp-h360dp-land") public void shortScreenScrollsAsAWhole() {
        save("Travel", "Shimla");
        MainActivity a = home();
        assertEquals(1, ((ListView) a.findViewById(R.id.list)).getHeaderViewsCount());
        assertEquals("Travel|Latest: Shimla", tiles(a).get(0));
    }

    @Test public void firstVisitLeadsThroughTheKeyStepOnce() {
        ai().edit().clear().commit();
        assertEquals(WelcomeActivity.class.getName(), started(home()).getComponent().getClassName());
        WelcomeActivity welcome = Robolectric.setupActivity(WelcomeActivity.class);
        welcome.findViewById(R.id.start).performClick();
        ActivityController<AiSettingsActivity> keyStep = Robolectric.buildActivity(AiSettingsActivity.class, started(welcome)).setup();
        keyStep.get().findViewById(R.id.skip).performClick();
        assertTrue(keyStep.get().isFinishing());
        keyStep.destroy();
        assertNull(started(home()));
    }
    private static Intent started(Activity a) { return shadowOf(a).getNextStartedActivity(); }

    @Test public void limitWarningStaysAwayOnceRead() {
        AiSettings settings = new AiSettings(RuntimeEnvironment.getApplication());
        ai().edit().putString("key", "x").commit();
        settings.failed(AnalystException.Reason.LIMIT_REACHED);
        MainActivity a = home();
        Dialog box = ShadowDialog.getLatestDialog();
        assertTrue(box.isShowing());
        box.findViewById(R.id.limits).performClick();
        assertEquals(a.getString(R.string.limit_page), shadowOf(a).getNextStartedActivity().getDataString());
        assertFalse(box.isShowing());
        shadowOf(Looper.getMainLooper()).idle(); // delivers the cancel
        ShadowDialog.reset();
        home();
        assertNull(ShadowDialog.getLatestDialog());
    }

    @Test public void aGroupIsRenamedAndDeletedFromItsPage() {
        save("Food", "Momos");
        GroupActivity page = Robolectric.buildActivity(GroupActivity.class, new Intent().putExtra(GroupActivity.GROUP, "Food")).setup().get();
        settle();
        assertEquals("1", text(page.findViewById(R.id.root), R.id.titleCount));
        page.findViewById(R.id.action).performClick();
        AlertDialog box = (AlertDialog) ShadowDialog.getLatestDialog();
        ((EditText) box.getCurrentFocus()).setText("Street food");
        press(box, AlertDialog.BUTTON_POSITIVE);
        assertEquals("Street food", text(page.findViewById(R.id.root), R.id.title));
        assertEquals("Street food", store.find(null, "").get(0).group);

        page.findViewById(R.id.action).performClick();
        press((AlertDialog) ShadowDialog.getLatestDialog(), AlertDialog.BUTTON_NEUTRAL);
        press((AlertDialog) ShadowDialog.getLatestDialog(), AlertDialog.BUTTON_POSITIVE);
        assertTrue(page.isFinishing());
        assertEquals(Groups.UNSORTED, store.find(null, "").get(0).group);
    }
    private static void press(AlertDialog box, int button) { box.getButton(button).performClick(); shadowOf(Looper.getMainLooper()).idle(); }

    @Test @Config(qualifiers = "w360dp-h780dp") public void largeTextScrollsTheWholeScreen() {
        assertEquals(0, ((ListView) home().findViewById(R.id.list)).getHeaderViewsCount());
        RuntimeEnvironment.setFontScale(1.3f);
        save("Travel", "Shimla");
        assertEquals(1, ((ListView) home().findViewById(R.id.list)).getHeaderViewsCount());
    }

    @Test @GraphicsMode(GraphicsMode.Mode.NATIVE) public void aLongLinkWrapsInsteadOfScrollingSideways() {
        EditText link = home().findViewById(R.id.link);
        link.setText(LINK + "DAbc_12-x/?igsh=MWx0dGV4dA==");
        shadowOf(Looper.getMainLooper()).idle();
        assertTrue(link.getLineCount() > 1);
        assertFalse(link.canScrollHorizontally(1));
    }

    @Test public void toSortIsLastSoItsColourIsNeverBorrowed() {
        List<String> coloured = Arrays.asList(RuntimeEnvironment.getApplication().getResources().getStringArray(R.array.group_names));
        assertEquals(Groups.UNSORTED, coloured.get(coloured.size() - 1));
    }

    @Test public void aRefusedKeyIsSaidOnTheHomeScreen() {
        ai().edit().putString("key", "x").commit();
        assertEquals(View.GONE, home().findViewById(R.id.notice).getVisibility());
        new AiSettings(RuntimeEnvironment.getApplication()).failed(AnalystException.Reason.KEY_REFUSED);
        MainActivity a = home();
        assertEquals(a.getString(R.string.notice_key), text(a.getWindow().getDecorView(), R.id.notice));
        assertEquals(View.VISIBLE, a.findViewById(R.id.notice).getVisibility());
        a.findViewById(R.id.notice).performClick();
        assertEquals(new ComponentName(a, AiSettingsActivity.class), shadowOf(a).getNextStartedActivity().getComponent());
        ai().edit().clear().commit();
    }

    @Test public void onceTheKeyWorksTheFirstVisitOnlyOffersToGoOn() {
        ai().edit().putString("key", "x").commit();
        Activity a = Robolectric.buildActivity(AiSettingsActivity.class, AiSettingsActivity.firstVisit(RuntimeEnvironment.getApplication())).setup().get();
        assertEquals(View.VISIBLE, a.findViewById(R.id.done).getVisibility());
        for (int gone : new int[]{R.id.make, R.id.key, R.id.connect, R.id.skip}) assertEquals(View.GONE, a.findViewById(gone).getVisibility());
        a.findViewById(R.id.done).performClick();
        assertTrue(a.isFinishing());
        ai().edit().clear().commit();
    }
}
