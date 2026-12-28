package dev.local.appvolume;

import android.accessibilityservice.AccessibilityService;
import android.animation.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.media.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.view.accessibility.*;
import android.view.animation.PathInterpolator;
import android.widget.LinearLayout;
import java.util.*;
import java.util.concurrent.*;

/**
 * When One UI's volume panel opens, one slider for each app with sound (playing or paused) appears beside it and leaves
 * with it; opened wide with "…" the panel is alone. Volumes are
 * kept per app and set again after a restart. The panel itself is not changed. The root helper takes some memory, so it only
 * runs while something plays and a minute longer.
 */
public final class PanelService extends AccessibilityService {
    private static final long STAY = 3000, SLIDE = 350; // the panel's own times
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Map<Integer, Integer> wanted = new ConcurrentHashMap<>(); // uid, volume not sent yet
    private final Runnable leave = this::timeUp;
    private final Rect panel = new Rect(), found = new Rect();
    private Link link;
    private SharedPreferences saved;
    private volatile LinearLayout row;
    private boolean touching, closing;
    private int state;
    private long pressed = -STAY;
    private AudioManager audio;
    private WindowManager.LayoutParams place;
    private ValueAnimator slide;
    private int asked;
    private String title;

    @Override protected void onServiceConnected() {
        link = new Link(this);
        saved = getSharedPreferences("volumes", MODE_PRIVATE);
        registerReceiver(off, new IntentFilter(Intent.ACTION_SCREEN_OFF));
        title = "Volume";
        try { // the panel's name in the phone's language
            Context ui = createPackageContext("com.android.systemui", 0);
            int id = ui.getResources().getIdentifier("volume_panel_view_title", "string", "com.android.systemui");
            if (id != 0) title = ui.getString(id);
        } catch (Exception e) { Log.w("AppVolume", e.toString()); }
        audio = getSystemService(AudioManager.class);
        registerReceiver(louder, new IntentFilter("android.media.VOLUME_CHANGED_ACTION"));
        audio.registerAudioPlaybackCallback(sound, main);
        sound.onPlaybackConfigChanged(audio.getActivePlaybackConfigurations());
    }

    // ---- the helper

    private volatile boolean playing;
    private final Runnable rest = () -> io.execute(() -> { if (!playing && row == null) link.close(); });
    private final AudioManager.AudioPlaybackCallback sound = new AudioManager.AudioPlaybackCallback() {
        @Override public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> all) {
            boolean now = false;
            for (AudioPlaybackConfiguration p : all) {
                AudioAttributes a = p.getAudioAttributes();
                now |= (a.getUsage() == AudioAttributes.USAGE_MEDIA || a.getUsage() == AudioAttributes.USAGE_GAME || a.getUsage() == AudioAttributes.USAGE_UNKNOWN)
                        && a.getContentType() != AudioAttributes.CONTENT_TYPE_SONIFICATION;
            }
            if (now == playing) return;
            playing = now;
            if (now) io.execute(() -> { try { connect(); } catch (Exception e) { Log.w("AppVolume", e.toString()); } });
            else restSoon();
        }
    };
    private void restSoon() {
        main.removeCallbacks(rest);
        main.postDelayed(rest, 60000);
    }
    private final BroadcastReceiver off = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { if (row != null) remove(); }
    };
    private final BroadcastReceiver louder = new BroadcastReceiver() { // a key or the panel's own slider: its 3 s start again
        @Override public void onReceive(Context c, Intent i) {
            pressed = SystemClock.uptimeMillis();
            if (row != null && !closing) shownAt(pressed);
        }
    };

    private void connect() throws Exception {
        if (!link.connect()) return;
        for (Map.Entry<String, ?> e : saved.getAll().entrySet()) {
            try { link.set(getPackageManager().getPackageUid(e.getKey(), 0), (Integer) e.getValue()); }
            catch (PackageManager.NameNotFoundException gone) { saved.edit().remove(e.getKey()).apply(); }
        }
    }

    // ---- the real panel

    /** 0: closed, 1: open, 2: opened wide with "…". */
    private int look() {
        int state = 0;
        for (AccessibilityWindowInfo w : getWindows()) {
            CharSequence t = w.getTitle();
            if (w.getType() != AccessibilityWindowInfo.TYPE_SYSTEM || t == null || !title.contentEquals(t)) continue;
            w.getBoundsInScreen(found);
            if (found.width() >= 120 * getResources().getDisplayMetrics().density) return 2;
            state = 1;
        }
        return state;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        int now = look();
        if (now == state && (now != 1 || panel.equals(found))) return;
        int was = state;
        state = now;
        if (now == 1) {
            panel.set(found);
            if (was == 1 && row != null) move(0); else {
                long at = e.getEventTime(); // new windows are reported up to half a second late, the volume at once
                shownAt(at - pressed < 1200 ? pressed : at);
                ask();
            }
        } else if (!closing) {
            if (row != null) close(120); // opened wide, or closed by a touch elsewhere
        }
    }
    @Override public void onInterrupt() {}

    /** The panel leaves 3 s after the last key or touch, so ours starts to leave at the same moment. */
    private void shownAt(long when) {
        main.removeCallbacks(leave);
        main.postAtTime(leave, when + STAY);
    }
    private void timeUp() {
        if (row == null || touching) return;
        int stream = AudioManager.STREAM_MUSIC, v = audio.getStreamVolume(stream);
        if (v == 0 || v == audio.getStreamMaxVolume(stream)) return; // more presses change nothing there: wait until it is gone
        close(SLIDE);
        main.postDelayed(back, 1200);
    }
    private final Runnable back = () -> { if (state == 1 && row == null) ask(); }; // it stayed after all, a finger rests on it

    /** While a finger is on ours the panel is asked to stay too, else it would leave in the middle. */
    private final Runnable hold = new Runnable() {
        @Override public void run() {
            audio.adjustSuggestedStreamVolume(AudioManager.ADJUST_SAME, AudioManager.USE_DEFAULT_STREAM_TYPE, AudioManager.FLAG_SHOW_UI);
            shownAt(SystemClock.uptimeMillis());
            if (touching) main.postDelayed(this, 1000);
        }
    };

    // ---- ours

    private void ask() {
        int turn = ++asked;
        io.execute(() -> {
            List<Link.App> apps = null;
            for (int i = 0; i < 2 && apps == null; i++) {
                try { connect(); apps = link.list(); }
                catch (Exception e) { Log.w("AppVolume", e.toString()); link.close(); }
            }
            List<Link.App> all = apps;
            main.post(() -> { if (turn == asked && state == 1 && all != null) show(all); });
        });
    }

    private void show(List<Link.App> apps) {
        if (row != null) remove();
        boolean night = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        float dp = getResources().getDisplayMetrics().density;
        int space = getSystemService(WindowManager.class).getCurrentWindowMetrics().getBounds().width();
        int most = Math.max(1, Math.min(5, (int) (space / dp / (Pill.WIDTH + 10)) - 2));
        LinearLayout r = new LinearLayout(this);
        r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL); // the one playing is next to the panel
        int pad = Math.round(10 * dp);
        r.setPadding(pad, pad, pad, pad); // room for the shadow
        r.setClipToPadding(false);
        PackageManager pm = getPackageManager();
        for (Link.App a : apps) {
            if (r.getChildCount() == most) break;
            String[] names = pm.getPackagesForUid(a.uid);
            if (names == null) continue;
            ApplicationInfo info = null;
            for (String n : names) try {
                if (info == null || pm.getLaunchIntentForPackage(n) != null) info = pm.getApplicationInfo(n, 0);
            } catch (PackageManager.NameNotFoundException ignored) {}
            if (info == null || info.packageName.equals("com.android.systemui")) continue;
            String name = info.packageName;
            LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-2, -2);
            at.setMarginStart(r.getChildCount() == 0 ? 0 : pad);
            r.addView(new Pill(this, info.loadIcon(pm), info.loadLabel(pm), a.volume, night, new Pill.Listener() {
                @Override public void touched(boolean down) { touching = down; main.removeCallbacks(hold); if (!closing) hold.run(); }
                @Override public void changed(int v, boolean done) { send(a.uid, v); if (done) keep(name, v); }
            }), at);
        }
        if (r.getChildCount() == 0) { restSoon(); return; }
        row = r;
        closing = false;
        place = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS | WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT);
        place.gravity = Gravity.TOP | Gravity.LEFT;
        place.setFitInsetsTypes(0);
        place.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        place.setTitle("App Volume");
        r.measure(0, 0);
        r.setAlpha(0);
        position(1);
        getSystemService(WindowManager.class).addView(r, place);
        slide(1, 0, SLIDE, new PathInterpolator(0.22f, 0.25f, 0, 1), null);
    }

    /** Beside the panel at the same height; away: 0 there, 1 one panel's width to the edge. */
    private void position(float away) {
        float dp = getResources().getDisplayMetrics().density;
        int w = row.getMeasuredWidth(), pad = row.getPaddingLeft(), gap = Math.round(10 * dp);
        int edgeX = Math.round(21.7f * dp), edgeY = Math.round(18.3f * dp); // empty border of the panel's window
        boolean right = panel.centerX() > getSystemService(WindowManager.class).getCurrentWindowMetrics().getBounds().centerX();
        int go = Math.round(panel.width() * away);
        place.x = right ? panel.left + edgeX - w + pad - gap + go : panel.right - edgeX - pad + gap - go;
        place.y = panel.top + edgeY - pad;
    }
    private void move(float away) {
        position(away);
        getSystemService(WindowManager.class).updateViewLayout(row, place);
    }
    private void slide(float from, float to, long ms, TimeInterpolator how, Runnable then) {
        if (slide != null) { slide.removeAllListeners(); slide.cancel(); }
        slide = ValueAnimator.ofFloat(from, to).setDuration(ms);
        slide.setInterpolator(how);
        slide.addUpdateListener(a -> {
            if (row == null) return;
            float away = (Float) a.getAnimatedValue();
            row.setAlpha(1 - away);
            move(away);
        });
        if (then != null) slide.addListener(new AnimatorListenerAdapter() { @Override public void onAnimationEnd(Animator a) { then.run(); } });
        slide.start();
    }

    private void close(long ms) {
        main.removeCallbacks(leave);
        main.removeCallbacks(hold);
        if (row == null || closing) return;
        closing = true;
        if (ms == SLIDE) slide(0, 1, ms, new PathInterpolator(0.7f, 0, 0.83f, 0.83f), this::remove);
        else row.animate().alpha(0).setDuration(ms).withEndAction(this::remove).start();
    }

    private void remove() {
        if (slide != null) { slide.removeAllListeners(); slide.cancel(); slide = null; }
        View r = row;
        row = null;
        touching = closing = false;
        if (r != null) getSystemService(WindowManager.class).removeViewImmediate(r);
        restSoon();
    }

    /** Only the newest of many quick changes is sent. */
    private void send(int uid, int volume) {
        if (wanted.put(uid, volume) != null) return;
        io.execute(() -> {
            Integer v = wanted.remove(uid);
            if (v == null) return;
            try { link.set(uid, v); }
            catch (Exception e) {
                link.close();
                try { connect(); link.set(uid, v); } catch (Exception again) { Log.w("AppVolume", again.toString()); }
            }
        });
    }

    private void keep(String name, int volume) {
        if (volume == 100) saved.edit().remove(name).apply(); else saved.edit().putInt(name, volume).apply();
    }

    @Override public void onDestroy() {
        if (audio != null) { unregisterReceiver(off); unregisterReceiver(louder); audio.unregisterAudioPlaybackCallback(sound); }
        main.removeCallbacksAndMessages(null);
        if (row != null) remove();
        io.execute(link::close);
        io.shutdown();
        super.onDestroy();
    }
}
