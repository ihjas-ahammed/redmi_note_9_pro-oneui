package dev.local.macros;

import android.content.Context;
import android.os.Looper;
import android.os.PowerManager;

/** One system context per app_process, shared with the optional audio monitor. */
final class ReplayPower implements AutoCloseable {
    private static Context system;
    private final PowerManager.WakeLock lock;

    static Context context() throws Exception {
        if (system == null) {
            Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            at.getMethod("initializeMainlineModules").invoke(null);
            system = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return system;
    }

    ReplayPower(boolean background) throws Exception {
        PowerManager pm = context().getSystemService(PowerManager.class);
        int flags = background ? PowerManager.PARTIAL_WAKE_LOCK
                : PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ON_AFTER_RELEASE;
        lock = pm.newWakeLock(flags, background ? "TapMacros:WatchRecorder" : "TapMacros:Playback");
        lock.acquire();
    }

    @Override public void close() { lock.release(); }
}
