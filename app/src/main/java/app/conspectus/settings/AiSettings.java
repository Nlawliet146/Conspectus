package app.conspectus.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;
import app.conspectus.ai.Analyst;
import app.conspectus.ai.AnalystException;
import app.conspectus.ai.GeminiAnalyst;
import app.conspectus.sorting.Groups;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.spec.GCMParameterSpec;

/** The user's AI key, encrypted with a key that never leaves the phone. Not part of any backup (see res/xml). */
public final class AiSettings {
    private static final String TAG = "ConspectusSettings", FILE = "ai", SAVED_KEY = "key", PROBLEM = "problem", LIMIT_ENDS = "limit_ends", DISMISSED = "limit_dismissed", LIMITED_AT = "limited_at", FAILS = "fails", OUT_DISMISSED = "out_dismissed", INTRO_DONE = "intro_done";
    /** Where a Google account gets its free key. */
    public static final String MAKE_KEY = "https://aistudio.google.com/apikey";
    /** From limitNotice: Gemini keeps failing and Google gave no reason. */
    public static final long UNKNOWN_RESET = Long.MAX_VALUE;
    /** A single failure is normal and not worth a warning. */
    private static final int MANY_FAILS = 3;
    /** Google's reset time is only an expectation, so a new try now and then decides. */
    private static final long TRY_AGAIN_MS = 10 * 60 * 1000;
    private static final String STORE = "AndroidKeyStore", ALIAS = "conspectus-ai", CIPHER = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12, TAG_BITS = 128;
    private final SharedPreferences prefs;

    public AiSettings(Context c) { prefs = c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    public boolean connected() { return prefs.contains(SAVED_KEY); }

    /** True until the step that offers a free key was finished or skipped once. */
    public boolean introDue() { return !connected() && !prefs.getBoolean(INTRO_DONE, false); }
    public void introDone() { prefs.edit().putBoolean(INTRO_DONE, true).apply(); }

    /**
     * Checks a pasted key with Google and keeps it if it is real. Takes a moment, so never call it on the main thread.
     * @return what was wrong with it, or null when it is connected
     * @throws GeneralSecurityException or IOException when this phone cannot store it safely
     */
    public AnalystException.Reason connect(String key) throws GeneralSecurityException, IOException {
        try {
            analystFor(key).checkKey();
        } catch (AnalystException e) {
            // Being over a limit still means that the key is real.
            if (e.reason != AnalystException.Reason.LIMIT_REACHED && e.reason != AnalystException.Reason.BUSY) return e.reason;
        }
        save(key);
        introDone();
        return null;
    }

    /** The AI to ask, or null when none is connected, its key was refused or its limit was reached minutes ago. */
    public Analyst analyst() {
        if (problem() == AnalystException.Reason.KEY_REFUSED || !worthAsking()) return null;
        String key = read();
        return key == null ? null : analystFor(key);
    }

    private boolean worthAsking() {
        long ago = System.currentTimeMillis() - prefs.getLong(LIMITED_AT, 0);
        return limitEndsAt() == 0 || ago < 0 || ago >= TRY_AGAIN_MS;
    }

    /** True when the AI is connected but did not answer last time, for a reason that passes. */
    public boolean out() { return connected() && problem() != null && problem() != AnalystException.Reason.KEY_REFUSED; }

    /** When the free requests are expected to start again, in milliseconds, or 0 when the limit is not reached. */
    public long limitEndsAt() {
        long ends = prefs.getLong(LIMIT_ENDS, 0);
        return connected() && ends > System.currentTimeMillis() ? ends : 0;
    }

    static Analyst analystFor(String key) { return new GeminiAnalyst(GeminiAnalyst.GOOGLE, key, Groups.UNSORTED); }

    /**
     * Not 0 while a warning should show that the user has not dismissed: UNKNOWN_RESET when Gemini keeps failing without a reason,
     * any other number when the daily limit is reached. That number is a guess at the time, so never show it.
     */
    public long limitNotice() {
        long ends = limitEndsAt();
        if (ends != 0) return prefs.getLong(DISMISSED, 0) == ends ? 0 : ends;
        return out() && prefs.getInt(FAILS, 0) >= MANY_FAILS && !prefs.getBoolean(OUT_DISMISSED, false) ? UNKNOWN_RESET : 0;
    }

    /** Keeps the warning away until Gemini has worked again, or the limit is next reached. */
    public void dismissLimitNotice() { prefs.edit().putLong(DISMISSED, limitEndsAt()).putBoolean(OUT_DISMISSED, true).apply(); }

    /** What went wrong last, or null when the AI last answered. */
    public AnalystException.Reason problem() {
        String p = prefs.getString(PROBLEM, null);
        AnalystException.Reason r = p == null ? null : AnalystException.Reason.valueOf(p);
        return r == AnalystException.Reason.LIMIT_REACHED && limitEndsAt() == 0 ? null : r;
    }

    public void answered() { prefs.edit().remove(PROBLEM).remove(LIMIT_ENDS).remove(FAILS).remove(OUT_DISMISSED).apply(); }

    public void failed(AnalystException.Reason r) {
        SharedPreferences.Editor e = prefs.edit().putString(PROBLEM, r.name()).putInt(FAILS, prefs.getInt(FAILS, 0) + 1);
        if (r == AnalystException.Reason.LIMIT_REACHED) {
            long now = System.currentTimeMillis();
            e.putLong(LIMITED_AT, now);
            if (limitEndsAt() == 0) e.putLong(LIMIT_ENDS, FreeLimit.resetAfter(now));
        }
        e.apply();
    }

    void save(String key) throws GeneralSecurityException, IOException {
        Cipher c = Cipher.getInstance(CIPHER);
        c.init(Cipher.ENCRYPT_MODE, secret());
        byte[] iv = c.getIV(), hidden = c.doFinal(key.getBytes(StandardCharsets.UTF_8)), both = new byte[IV_BYTES + hidden.length];
        System.arraycopy(iv, 0, both, 0, IV_BYTES);
        System.arraycopy(hidden, 0, both, IV_BYTES, hidden.length);
        prefs.edit().putString(SAVED_KEY, Base64.encodeToString(both, Base64.NO_WRAP)).remove(PROBLEM).remove(LIMIT_ENDS).remove(FAILS).remove(OUT_DISMISSED).apply();
    }

    void remove() { prefs.edit().clear().putBoolean(INTRO_DONE, true).apply(); }

    private String read() {
        String saved = prefs.getString(SAVED_KEY, null);
        if (saved == null) return null;
        try {
            byte[] both = Base64.decode(saved, Base64.NO_WRAP);
            Cipher c = Cipher.getInstance(CIPHER);
            c.init(Cipher.DECRYPT_MODE, secret(), new GCMParameterSpec(TAG_BITS, both, 0, IV_BYTES));
            return new String(c.doFinal(both, IV_BYTES, both.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            Log.w(TAG, "Saved key cannot be read: " + e.getClass().getSimpleName());
            remove(); // the user has to paste it again
            return null;
        }
    }

    private static Key secret() throws GeneralSecurityException, IOException {
        KeyStore s = KeyStore.getInstance(STORE);
        s.load(null);
        Key k = s.getKey(ALIAS, null);
        if (k != null) return k;
        KeyGenerator g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, STORE);
        g.init(new KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).setKeySize(256).build());
        return g.generateKey();
    }
}
