package dev.local.macros;

import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.*;
import android.content.pm.ResolveInfo;
import java.util.*;

/** The phone's apps, the ones you spent most time in this week first. */
final class Apps {
    static final class App { String name; ComponentName open; long used; }

    /** Not on the main thread. */
    static List<App> list(Context c) {
        Map<String, Long> used = used(c);
        if (used.isEmpty()) {
            try { AdbShell.run("appops set " + c.getPackageName() + " GET_USAGE_STATS allow"); used = used(c); }
            catch (java.io.IOException e) { android.util.Log.w("Apps", "usage: " + e); }
        }
        List<App> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : c.getPackageManager().queryIntentActivities(launcher, 0)) {
            App a = new App();
            a.name = String.valueOf(r.loadLabel(c.getPackageManager())).trim();
            a.open = new ComponentName(r.activityInfo.packageName, r.activityInfo.name);
            a.used = seen.add(a.open.getPackageName()) ? used.getOrDefault(a.open.getPackageName(), 0L) : 0;
            out.add(a);
        }
        out.sort((x, y) -> x.used != y.used ? Long.compare(y.used, x.used) : x.name.compareToIgnoreCase(y.name));
        return out;
    }

    private static Map<String, Long> used(Context c) {
        long now = System.currentTimeMillis();
        Map<String, Long> out = new HashMap<>();
        List<UsageStats> days = c.getSystemService(UsageStatsManager.class)
                .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 7 * 86400000L, now);
        if (days != null) for (UsageStats s : days) if (s.getTotalTimeInForeground() > 0)
            out.merge(s.getPackageName(), s.getTotalTimeInForeground(), Long::sum);
        return out;
    }

    static String home(Context c) {
        ResolveInfo r = c.getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0);
        return r == null || r.activityInfo == null ? "none" : r.activityInfo.packageName;
    }
}
