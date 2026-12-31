package com.android.bluetooth.hfp;

import android.content.ContentProviderClient;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.TelephonyManager;
import android.util.Log;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

/**
 * Runs inside the Bluetooth app. A watch dial that is a plain Call Toggles shortcut, or a word typed into an open text
 * box (any length, with * and #), is handled without becoming a call, so nothing pauses music or shows a call screen. Anything else, any doubt and any error: dial as usual.
 */
public final class DialGate {
    private static final Uri SHORTCUTS = Uri.parse("content://dev.local.hotspot.shortcuts");
    private static final String TAG = "CmfDial";
    private static final int WAIT = 900; // ms; covers a cold start of Call Toggles

    /** Called before Bluetooth starts a call. True: handled, do not call. */
    public static boolean take(Context c, String number) {
        try {
            if (number == null || !number.matches("[0-9*#]{1,40}")) return false;
            if (c.getSystemService(TelephonyManager.class).isEmergencyNumber(number)) return false;
            FutureTask<Boolean> ask = new FutureTask<>(() -> {
                Bundle b = call(c, "quick", number);
                return b != null && b.getBoolean("quick");
            });
            new Thread(ask, "cmf-dial-ask").start();
            if (!Boolean.TRUE.equals(ask.get(WAIT, TimeUnit.MILLISECONDS))) return false;
            // The connection stays open while the shortcut runs, so Android keeps Call Toggles awake.
            new Thread(() -> {
                try { call(c, "run", number); } catch (Throwable t) { Log.w(TAG, "Shortcut ended: " + t); }
            }, "cmf-dial-run").start();
            Log.w(TAG, "Shortcut without a call");
            return true;
        } catch (Throwable t) {
            Log.w(TAG, "Dialling normally: " + (t.getCause() == null ? t : t.getCause()));
            return false;
        }
    }

    private static Bundle call(Context c, String method, String number) throws Exception {
        ContentProviderClient p = c.getContentResolver().acquireUnstableContentProviderClient(SHORTCUTS);
        if (p == null) return null;
        try { return p.call(method, number, null); } finally { p.close(); }
    }
}
