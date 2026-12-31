import android.os.*;

/**
 * Asks Call Toggles, as the Bluetooth app does before a watch dial becomes a call, what it would do with each number.
 * It only asks ("quick"), so nothing is dialled or run. taken=true: no call. Run it through check.sh.
 */
public class DialCheck {
    static final String FROM = "dev.local.hotspot.shortcuts";

    public static void main(String[] numbers) throws Exception {
        Object am = Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
        Object holder = Class.forName("android.app.IActivityManager").getMethod("getContentProviderExternal", String.class, int.class, IBinder.class, String.class)
                .invoke(am, FROM, 0, new Binder(), "check");
        Object provider = holder.getClass().getField("provider").get(holder);
        android.system.Os.setgid(1002);
        android.system.Os.setuid(1002); // the Bluetooth app: nobody else gets an answer
        for (String n : numbers) {
            long t = SystemClock.elapsedRealtime();
            Bundle b = (Bundle) Class.forName("android.content.IContentProvider").getMethod("call", android.content.AttributionSource.class, String.class, String.class, String.class, Bundle.class)
                    .invoke(provider, new android.content.AttributionSource.Builder(1002).setPackageName("com.android.bluetooth").build(), FROM, "quick", n, null);
            System.out.println(n + " taken=" + (b != null && b.getBoolean("quick")) + " " + (SystemClock.elapsedRealtime() - t) + " ms");
        }
        System.exit(0);
    }
}
