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
    private static final String TAG = "ConspectusSettings", FILE = "ai", SAVED_KEY = "key", PROBLEM = "problem";
    private static final String STORE = "AndroidKeyStore", ALIAS = "conspectus-ai", CIPHER = "AES/GCM/NoPadding";
    private static final int IV_BYTES = 12, TAG_BITS = 128;
    private final SharedPreferences prefs;

    public AiSettings(Context c) { prefs = c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    public boolean connected() { return prefs.contains(SAVED_KEY); }

    /** The AI to ask, or null when none is connected or its key was refused. */
    public Analyst analyst() {
        if (problem() == AnalystException.Reason.KEY_REFUSED) return null;
        String key = read();
        return key == null ? null : analystFor(key);
    }
    static Analyst analystFor(String key) { return new GeminiAnalyst(GeminiAnalyst.GOOGLE, key, Groups.UNSORTED); }

    /** What went wrong last, or null when the AI last answered. */
    public AnalystException.Reason problem() {
        String p = prefs.getString(PROBLEM, null);
        return p == null ? null : AnalystException.Reason.valueOf(p);
    }
    public void setProblem(AnalystException.Reason r) {
        if (r != problem()) prefs.edit().putString(PROBLEM, r == null ? null : r.name()).apply();
    }

    void save(String key) throws GeneralSecurityException, IOException {
        Cipher c = Cipher.getInstance(CIPHER);
        c.init(Cipher.ENCRYPT_MODE, secret());
        byte[] iv = c.getIV(), hidden = c.doFinal(key.getBytes(StandardCharsets.UTF_8)), both = new byte[IV_BYTES + hidden.length];
        System.arraycopy(iv, 0, both, 0, IV_BYTES);
        System.arraycopy(hidden, 0, both, IV_BYTES, hidden.length);
        prefs.edit().putString(SAVED_KEY, Base64.encodeToString(both, Base64.NO_WRAP)).remove(PROBLEM).apply();
    }

    void remove() { prefs.edit().clear().apply(); }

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
