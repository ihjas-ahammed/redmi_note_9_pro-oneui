package dev.local.hotspot;

import android.content.Context;
import android.os.Looper;

/** Runs the hotspot toggle with system privileges: app_process / dev.local.hotspot.Shell */
public final class Shell {
    public static void main(String[] a) throws Exception {
        Looper.prepareMainLooper();
        Class<?> at = Class.forName("android.app.ActivityThread");
        Object t = at.getMethod("systemMain").invoke(null);
        Context c = (Context) at.getMethod("getSystemContext").invoke(t);
        Hotspot.skipWriteCheck = true;
        Hotspot.toggle(c, msg -> { System.out.println(msg); System.exit(0); });
        Looper.loop();
    }
}
