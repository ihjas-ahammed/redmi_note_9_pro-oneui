package dev.local.hotspot;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.SystemClock;

/** Short-lived acknowledgement for the phone UI. Never receives dialled numbers from the UI. */
public final class ShortcutStatus extends ContentProvider {
    private static volatile Bundle last;

    static void accepted(String code, long time) {
        Bundle b = new Bundle();
        b.putString("code", code);
        b.putLong("time", time);
        last = b;
        android.util.Log.w("ShortcutUI", "Accepted after " + (SystemClock.elapsedRealtime()-time) + "ms");
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (last == b) last = null;
        }, 3000);
    }

    @Override public Bundle call(String method, String arg, Bundle extras) {
        if (Binder.getCallingUid() != 1001 || !"accepted".equals(method))
            throw new SecurityException("Phone only");
        Bundle b = last;
        android.util.Log.w("ShortcutUI", b == null ? "Waiting for acknowledgement" : "Acknowledgement delivered");
        if (b == null || SystemClock.elapsedRealtime() - b.getLong("time") > 3000) return Bundle.EMPTY;
        return new Bundle(b);
    }

    @Override public boolean onCreate() { return true; }
    @Override public Cursor query(Uri u, String[] columns, String s, String[] args, String sort) { return null; }
    @Override public int delete(Uri u, String s, String[] args) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] args) { return 0; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public String getType(Uri u) { return null; }
}
