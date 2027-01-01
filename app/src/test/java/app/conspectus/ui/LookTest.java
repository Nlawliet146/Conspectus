package app.conspectus.ui;

import static org.junit.Assert.*;

import android.app.UiModeManager;
import android.content.Context;
import app.conspectus.R;
import app.conspectus.settings.SettingsActivity;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {31, 34})
public class LookTest {
    private final Context app = RuntimeEnvironment.getApplication();

    @Test public void followsThePhoneUntilTheUserChooses() { assertEquals(Look.PHONE, Look.chosen(app)); }

    @Test public void tappingAChoiceTellsAndroidAndIsRemembered() {
        SettingsActivity settings = Robolectric.setupActivity(SettingsActivity.class);
        FlowLayout looks = settings.findViewById(R.id.looks);
        looks.getChildAt(2).performClick();
        assertEquals(Look.DARK, Look.chosen(app));
        assertEquals(UiModeManager.MODE_NIGHT_YES, Shadows.shadowOf(app.getSystemService(UiModeManager.class)).getApplicationNightMode());
        assertTrue(looks.getChildAt(2).isSelected());
        assertFalse(looks.getChildAt(0).isSelected());
    }
}
