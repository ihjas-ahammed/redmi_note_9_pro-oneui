package dev.local.macros;

import ai.meta.miles.api.MilesApi;
import android.app.*;
import android.content.*;
import android.graphics.Rect;
import android.os.*;
import android.provider.Settings;
import android.view.WindowManager;
import java.io.File;
import java.util.LinkedHashSet;

/** Test is a short session; Run stays on until stopped or toggled by dialling 9. The keys come from Miles, which holds the watch. */
public final class WatchKeys extends Service {
    private static final String CHANNEL = "watch_keys";
    static WatchKeys active;
    static Runnable listener;
    static String status = "Ready to test", last = "No keys received yet";
    static final LinkedHashSet<Integer> seen = new LinkedHashSet<>();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable timeout = () -> lost("No response. Check the watch in Miles.");
    private final Runnable connect = this::connect;
    // Miles ends a session after 16 minutes, so ask for a new one before that.
    private final Runnable renew = () -> { hangUp(); again(5000); };
    private boolean renewing, announced;
    private int count;
    private volatile int line; // which session counts
    private MilesApi.WatchSession keys;
    private boolean run, ready, busy;
    private volatile boolean closed;
    private long lastAction, deadline;
    private final Crown crown = new Crown();
    private String opened; // 662, 6621 or 663: "whatsapp", "search" or "claude", else null
    private volatile WatchMode mode; // dial 66 (scroll), 33 (reply), 44 (books) or 661 (Spotify), 11 (Miles) or 664 (water); shortcuts are paused while one is on
    private String modeName;
    private boolean testApps;
    private boolean modeOnly; // shortcuts were off when the mode started
    private String lingering; // held off just now ("run" for the shortcuts): another hold turns it back on
    private final Runnable lingerEnd = this::lingerEnd;

    @Override public IBinder onBind(Intent i) { return null; }

    /** Nothing is on that a reminder would disturb. The shortcuts of 9 go on after it. */
    static boolean free() { return active == null || active.run && !active.closed && active.mode == null && active.lingering == null; }
    /** A reminder comes and goes without buzzing the phone or telling about the shortcuts. */
    private boolean quiet() { return "water".equals(modeName); }

    private void update(String text) {
        status = text;
        if (listener != null) listener.run();
    }
    /** Opens a new line to the keys of the watch in Miles. What an older one still says does not count. */
    private void listen() {
        int mine = ++line;
        new Thread(() -> {
            try {
                MilesApi.WatchSession s = MilesApi.watchKeys(this, new MilesApi.WatchListener() {
                    private boolean mine() { return !closed && active == WatchKeys.this && mine == line; }
                    @Override public void onStarted() { if (mine()) started(); }
                    @Override public void onKey(int code) { if (mine() && ready) key(code); }
                    @Override public void onEnded(String why) { if (mine()) lost(why); }
                });
                synchronized (crown) { if (!closed && mine == line) { keys = s; return; } }
                s.close(); // not wanted any more
            } catch (MilesApi.MilesException e) { main.post(() -> { if (!closed && mine == line) lost(String.valueOf(e.getMessage())); }); }
        }, "watch keys").start();
    }
    private void hangUp() {
        synchronized (crown) {
            line++;
            if (keys != null) keys.close();
            keys = null;
        }
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i == null || "stop".equals(i.getAction())) {
            if (active == this) finish("Stopped"); else stopSelf();
            return START_NOT_STICKY;
        }
        if ("taken".equals(i.getAction())) { // from Panel: the power button took the phone back
            if (active != this || mode == null) { if (active != this) stopSelf(); return START_NOT_STICKY; }
            mode.taken();
            endMode(false);
            return START_NOT_STICKY;
        }
        if ("dial".equals(i.getAction()) || "link".equals(i.getAction())) { // a word from Call Toggles; link is a test. Root only
            if (active == null) {
                getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(CHANNEL, "Watch keys", NotificationManager.IMPORTANCE_LOW));
                startForeground(47, notice());
            } else active.startForeground(47, active.notice());
            if ("dial".equals(i.getAction())) KeypadLink.dial(this, CHANNEL, i.getStringExtra("digits")); else KeypadLink.test(this);
            if (active == null) { stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }
            return START_NOT_STICKY;
        }
        testApps = i.getBooleanExtra("apps", false); // test hook: show the app list whatever is open
        boolean special = i.getAction() != null && WatchMode.ALL.contains(i.getAction());
        if (active == this && run && (special || "key".equals(i.getAction()))) {
            startForeground(47, notice());
            if (!special) key(i.getIntExtra("code", 0)); // test hook, root only: this service is not exported
            else if (mode != null && i.getAction().equals(modeName)) {
                String to = i.getStringExtra("go");
                // The same code again exits. 6621 is for searching once more.
                if (to == null || !(mode instanceof ScrollMode) || !to.equals("search") && to.equals(opened)) endMode(false);
                else ((ScrollMode) mode).go(opened = to);
            } else {
                unlinger();
                if (mode != null) mode.close(false);
                opened = i.getStringExtra("go");
                startMode(i.getAction());
                if (ready && !announced && !quiet()) { announced = true; buzz(true); }
            }
            return START_NOT_STICKY;
        }
        if ("key".equals(i.getAction())) { // a test key with nothing on
            if (active == null) { startForeground(47, notice()); stopForeground(STOP_FOREGROUND_REMOVE); stopSelf(); }
            return START_NOT_STICKY;
        }
        if (active != null || closed) return START_NOT_STICKY;
        run = special || "run".equals(i.getAction());
        active = this;
        last = "Waiting for the first key";
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Watch keys", NotificationManager.IMPORTANCE_LOW));
        if (!nm.areNotificationsEnabled() || nm.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE) {
            finish("Allow Watch keys notifications to use Stop");
            return START_NOT_STICKY;
        }
        if (run && !"water".equals(i.getAction())) getSystemService(NotificationManager.class).cancel(48);
        startForeground(47, notice());
        if (special) { modeOnly = true; opened = i.getStringExtra("go"); startMode(i.getAction()); }
        deadline = run ? Long.MAX_VALUE : SystemClock.elapsedRealtime() + 120000L;
        if (!run) main.postDelayed(() -> finish("Session ended"), 120000L);
        connect();
        return START_NOT_STICKY;
    }

    private Notification notice() {
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, WatchKeys.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent show = PendingIntent.getActivity(this, 47, new Intent(this, Main.class)
                .putExtra("keys", true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, CHANNEL).setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setOngoing(true).setOnlyAlertOnce(true)
                .setContentTitle(run ? "Watch shortcuts ON" : "Testing watch keys")
                .setContentText(run ? "Hold crown or dial 9 to turn off" : "Actions off · 2 minutes")
                .setContentIntent(show).addAction(new Notification.Action.Builder(null, "Stop", stop).build()).build();
    }

    private void connect() {
        if (closed) return;
        renewing = false;
        ready = false;
        update("Connecting through Miles…");
        main.removeCallbacks(timeout);
        main.postDelayed(timeout, 15000);
        listen();
    }

    private void again(long delay) {
        renewing = true;
        ready = false;
        main.removeCallbacks(timeout);
        main.removeCallbacks(renew);
        main.removeCallbacks(connect);
        main.postDelayed(connect, delay);
    }

    /** A test ends; a running session keeps trying, e.g. after the watch was out of range. */
    private void lost(String message) {
        if (!run) { finish(message); return; }
        update(message + " · retrying");
        hangUp();
        again(message.startsWith("Someone") ? 2500 : 30000); // Miles needs a moment to end the session before
    }

    private void offNotice() {
        PendingIntent show = PendingIntent.getActivity(this, 48, new Intent(this, Main.class)
                .putExtra("keys", true).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        getSystemService(NotificationManager.class).notify(48, new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setOngoing(true).setOnlyAlertOnce(true)
                .setContentTitle("Watch shortcuts OFF").setContentText("Dial 9 on the watch to turn on")
                .setContentIntent(show).build());
    }

    // Miles skips ongoing notifications, so the watch gets its own short plain one.
    private void ping(boolean on) { ping(on, false); }

    private void ping(boolean on, boolean again) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.cancel(49);
        nm.notify(49, new Notification.Builder(this, CHANNEL)
                .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth).setTimeoutAfter(10000)
                .setContentTitle(on ? "Watch shortcuts ON" : "Watch shortcuts OFF")
                .setContentText(on ? "Hold crown or dial 9 to turn off" : again ? WatchCard.bye(true) : "Dial 9 to turn on").build());
    }

    // One buzz: shortcuts on. Two: off.
    private void buzz(boolean on) {
        getSystemService(Vibrator.class).vibrate(on ? VibrationEffect.createOneShot(350, 255)
                        : VibrationEffect.createWaveform(new long[]{0, 200, 150, 200}, new int[]{0, 255, 0, 255}, -1),
                VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ACCESSIBILITY));
    }

    void finish(String message) {
        if (closed) return;
        closed = true;
        if (mode != null) { mode.close(false); mode = null; KeypadLink.stop(); }
        if (announced) { buzz(false); ping(false); }
        if (run && !(modeOnly && quiet())) offNotice();
        main.removeCallbacksAndMessages(null);
        if (active == this) {
            active = null;
            hangUp();
            update(message);
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }
    @Override public void onDestroy() {
        if (!closed && active == this) finish("Stopped");
        super.onDestroy();
    }

    private void started() {
        if (SystemClock.elapsedRealtime() >= deadline) { finish("Session ended"); return; }
        main.removeCallbacks(timeout);
        ready = true;
        if (run) {
            main.removeCallbacks(renew);
            main.postDelayed(renew, 14 * 60000L);
            if (mode != null) mode.ready();
            if (!announced && !(mode != null && quiet())) { announced = true; buzz(true); if (mode == null) ping(true); }
        }
        update(run ? "Listening · mappings on" : "Listening · test only");
    }

    private void key(int code) {
        android.util.Log.w("WatchKey", "key 0x" + Integer.toHexString(code));
        if (seen.size() < 40) seen.add(code);
        last = (++count) + " received  ·  " + KeyPanel.name(code) + "  ·  0x" + Integer.toHexString(code);
        if (listener != null) listener.run();
        if (!run) return;
        int click = crown.key(code, SystemClock.elapsedRealtime());
        if (lingering != null) {
            if (click == Crown.HELD) comeBack();
            return;
        }
        if (mode != null) {
            if (click == Crown.HELD) {
                if (crown.wasEarly()) mode.notDouble();
                if (mode.hold()) endMode(true);
            }
            else if (code == Crown.FORWARD) mode.turn(1);
            else if (code == Crown.BACK) mode.turn(-1);
            else if (click > 0) mode.click(click);
            return;
        }
        // Holding the crown turns shortcuts off.
        if (click == Crown.HELD) {
            if (announced) { announced = false; buzz(false); ping(false, true); }
            linger("run");
            return;
        }
        act(getSharedPreferences("watchKeys", 0).getString(Integer.toString(code), ""));
    }

    private void startMode(String name) {
        modeName = name;
        KeypadLink.start(this, () -> mode);
        if (name.equals("reply")) mode = new ReplyMode(this, CHANNEL, () -> { if (mode instanceof ReplyMode) endMode(false); });
        else if (name.equals("books")) mode = new BooksMode(this, CHANNEL, crown, () -> { if (mode instanceof BooksMode) endMode(false); });
        else if (name.equals("spotify")) mode = new SpotifyMode(this, CHANNEL, crown);
        else if (name.equals("miles")) mode = new MilesMode(this, CHANNEL, crown, () -> { if (mode instanceof MilesMode) endMode(false); });
        else if (name.equals("water")) mode = new WaterMode(this, CHANNEL, "due".equals(opened), () -> { if (mode instanceof WaterMode) endMode(false); });
        else if (name.equals("letter")) mode = new LetterMode(this, () -> { if (mode instanceof LetterMode) endMode(false); });
        else mode = new ScrollMode(this, CHANNEL, testApps, crown, opened);
        if (ready) mode.ready();
    }

    /** Leaves the mode and puts the watch shortcuts back as they were. */
    private void endMode(boolean held) {
        mode.close(held);
        mode = null;
        KeypadLink.stop();
        if (held) linger(modeName);
        else modeOver();
    }

    private void modeOver() {
        if (modeOnly) { announced = false; run = false; finish("Watch mode off"); }
        else if (!quiet()) buzz(true);
    }

    // For five seconds after holding something off, holding again brings it back without dialling.

    private void linger(String what) {
        unlinger();
        lingering = what;
        main.postDelayed(lingerEnd, 5000);
    }
    private void unlinger() { lingering = null; main.removeCallbacks(lingerEnd); }

    private void lingerEnd() {
        String what = lingering;
        lingering = null;
        if ("run".equals(what)) finish("Turned off by crown hold"); else modeOver();
    }

    private void comeBack() {
        String what = lingering;
        unlinger();
        opened = null;
        if (what.equals("run")) { announced = true; buzz(true); ping(true, false); }
        else { buzz(true); startMode(what); }
    }

    private boolean allowed() {
        return !closed && SystemClock.elapsedRealtime() < deadline
                && getSystemService(PowerManager.class).isInteractive()
                && !getSystemService(KeyguardManager.class).isKeyguardLocked();
    }

    private void act(String action) {
        if (action.isEmpty() || busy || Floater.running || !allowed()) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastAction < 120) return; // collapse buffered bursts
        lastAction = now;
        if (action.startsWith("macro:")) {
            String name = action.substring(6);
            if (!name.matches("[A-Za-z0-9_-]+") || !new File(Floater.macroDir(this), name + ".mac").isFile()
                    || !Settings.canDrawOverlays(this) || WatchScript.isScript(Floater.readMeta(this, name))) {
                finish("Check saved macro and overlay permission");
                return;
            }
            // Watch buttons run at once: no countdown or floating pill. The helper's own
            // input lock ignores a press while another macro is still playing.
            Handoff.request(name).delete();
            new Thread(() -> {
                try { if (allowed()) AdbShell.run(Floater.rootCmd(this, "run " + name + " 0")); }
                catch (Exception e) { main.post(() -> finish("Phone input service unavailable")); }
            }, "WatchMacro").start();
            return;
        }
        Rect bounds = getSystemService(WindowManager.class).getMaximumWindowMetrics().getBounds();
        String cmd = KeyCommand.build(action, bounds.centerX(), bounds.centerY());
        if (cmd == null) { finish("Choose a new mapping"); return; }
        busy = true;
        new Thread(() -> {
            try {
                if (allowed() && !"done".equals(AdbShell.run(cmd + " >/dev/null 2>&1 && echo done")))
                    main.post(() -> finish("Android rejected this action"));
            } catch (Exception e) { main.post(() -> finish("Phone input service unavailable")); }
            finally { main.post(() -> busy = false); }
        }, "WatchKey").start();
    }
}
