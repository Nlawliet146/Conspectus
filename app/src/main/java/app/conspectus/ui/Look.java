package app.conspectus.ui;

import android.app.UiModeManager;
import android.content.Context;
import android.content.SharedPreferences;

/** Whether the app is dark or light. The user chooses; until then it follows the phone. */
public enum Look {
    PHONE(UiModeManager.MODE_NIGHT_AUTO), LIGHT(UiModeManager.MODE_NIGHT_NO), DARK(UiModeManager.MODE_NIGHT_YES);

    private static final String FILE = "look", CHOSEN = "chosen";
    private final int mode;

    Look(int mode) { this.mode = mode; }

    /** Android applies the choice but has no way to ask for it, so the app keeps it too. */
    public static Look chosen(Context c) { return valueOf(prefs(c).getString(CHOSEN, PHONE.name())); }

    /** Android redraws the open screens in the new colours, and remembers the choice for the next start. */
    public void choose(Context c) {
        prefs(c).edit().putString(CHOSEN, name()).apply();
        c.getSystemService(UiModeManager.class).setApplicationNightMode(mode);
    }

    private static SharedPreferences prefs(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }
}
