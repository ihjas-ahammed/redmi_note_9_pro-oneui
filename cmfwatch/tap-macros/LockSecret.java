package dev.local.macros;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** The lock password, encrypted with a key that never leaves Android Keystore. */
final class LockSecret {
    private static final String ALIAS = "lock_password";

    private static SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey) store.getKey(ALIAS, null);
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }

    static boolean saved(Context c) { return LockWidget.prefs(c).contains("data"); }

    static void save(Context c, String password) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key());
        byte[] data = cipher.doFinal(password.getBytes(StandardCharsets.UTF_8));
        LockWidget.prefs(c).edit()
                .putString("iv", Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP))
                .putString("data", Base64.encodeToString(data, Base64.NO_WRAP)).commit();
    }

    static String load(Context c) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128,
                Base64.decode(LockWidget.prefs(c).getString("iv", ""), Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(LockWidget.prefs(c).getString("data", ""),
                Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }

    static void clear(Context c) { LockWidget.prefs(c).edit().remove("data").remove("iv").commit(); }

    /** Single-quoted for the shell. */
    static String quote(String s) { return "'" + s.replace("'", "'\\''") + "'"; }
}
