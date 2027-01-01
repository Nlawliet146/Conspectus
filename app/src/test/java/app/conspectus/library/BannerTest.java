package app.conspectus.library;

import static app.conspectus.ui.BackgroundTest.settle;
import static org.junit.Assert.*;

import android.view.ContextThemeWrapper;
import android.view.View;
import app.conspectus.R;
import app.conspectus.ui.Background;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class BannerTest {
    @Test public void theSameBannerIsMadeOnlyOnce() {
        layOut(600);
        settle();
        layOut(600);
        assertTrue("the next screen uses the one there is", Background.idle());
        layOut(640);
        assertFalse("another size needs new ones", Background.idle());
        settle();
    }

    private static void layOut(int height) {
        new Banner(new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.AppTheme), null).layout(0, 0, 1000, height);
    }
}
