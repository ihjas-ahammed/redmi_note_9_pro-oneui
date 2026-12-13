package dev.local.watchrecorder;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.database.Cursor;
import android.provider.MediaStore;
import java.text.DateFormat;
import java.util.Date;
import android.graphics.drawable.GradientDrawable;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Locale;

public class Main extends Activity {
    /** Only the local root helper can start a recording. Launcher opens the library. */
    public static final class Start extends Main {}
    static final int WHITE = 0xfffafafa, DIM = 0xffaeaeb4, RED = 0xffff6256;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView status, timer, hint;
    private Button pause, stop;
    private Meter wave;
    private volatile boolean closing, manual, muted;
    private volatile long elapsed;
    private volatile int level;
    private boolean live;
    private Uri last;

    int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    TextView label(String s, int size, int color) {
        TextView v = new TextView(this);
        v.setText(s); v.setTextColor(color); v.setTextSize(size);
        v.setGravity(Gravity.CENTER);
        return v;
    }
    Button button(String s, int color, int text) {
        Button b = new Button(this);
        b.setText(s); b.setTextSize(16); b.setAllCaps(false); b.setTextColor(text);
        GradientDrawable g = new GradientDrawable();g.setCornerRadius(dp(28));g.setColor(color);
        b.setBackgroundTintList(null); b.setBackground(g);
        return b;
    }
    private class Meter extends View {
        final int[] bars = new int[51];
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        Meter() { super(Main.this); p.setStrokeCap(Paint.Cap.ROUND); }
        void step() {
            System.arraycopy(bars, 1, bars, 0, bars.length - 1);
            bars[bars.length - 1] = manual || muted ? 0 : level;
            invalidate();
        }
        protected void onDraw(Canvas c) {
            float spacing = getWidth() / (float)bars.length, y = getHeight()/2f;
            p.setStrokeWidth(spacing*.47f);
            for(int i=0;i<bars.length;i++){
                float x=spacing*(i+.5f), h=Math.max(1,y*(float)Math.sqrt(bars[i]/32768.0));
                p.setColor(bars[i] == 0 ? 0xff53535a : RED);
                c.drawLine(x,y-h,x,y+h,p);
            }
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (this instanceof Playback) return;
        if (!(this instanceof Start) || b != null) {
            library();
            return;
        }
        LinearLayout box = layout();
        box.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,1));
        status = label("CMF Watch Pro 2", 17, RED);
        box.addView(status);
        timer = label("00:00", 64, WHITE);
        timer.setTypeface(Typeface.create("sans-serif-light",0));timer.setFontFeatureSettings("tnum");
        box.addView(timer);
        wave = new Meter();box.addView(wave, -1, dp(160));
        hint = label("", 15, DIM); hint.setMinHeight(dp(82));
        box.addView(hint);
        box.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,1));
        pause = button("Pause", 0xff29292e, WHITE);
        stop = button("Stop & save", RED, 0xff2f0602);
        box.addView(pause, -1, dp(56));
        box.addView(new Space(this), -1, dp(12));
        box.addView(stop, -1, dp(56));
        setContentView(box);
        String saved = getSharedPreferences("clips",0).getString("last",null);
        if (saved != null) last = Uri.parse(saved);
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0) {
            idle("Allow microphone access, then dial again.");
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},1);
            return;
        }
        try {
            LocalLink.begin(this, getIntent().getStringExtra("token"));
            live = true;
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            status.setText("Connecting to watch…");
            hint.setText("Mute on the watch to pause.\nHang up to save.");
            pause.setOnClickListener(v -> { manual = !manual; pause.setText(manual ? "Resume" : "Pause"); });
            stop.setOnClickListener(v -> stopping());
            waitForLink(SystemClock.elapsedRealtime()+7000);
        } catch (Exception e) { idle(e.getMessage()); }
    }

    private void waitForLink(long until) {
        if (closing || SystemClock.elapsedRealtime()>until) {
            LocalLink.stop(); idle("No active watch connection"); return;
        }
        if (!LocalLink.ready(this)) {
            ui.postDelayed(()->waitForLink(until),100); return;
        }
        new Thread(this::capture, "watch-mic").start();
        tick();
    }

    private void tick() {
        if (!live) return;
        timer.setText(duration());
        status.setText(closing ? "Saving…" : manual ? "Paused" : muted ? "Watch muted  ·  Paused" : "●   Recording");
        wave.step();
        ui.postDelayed(this::tick, 80);
    }

    private String duration() {
        long t = elapsed / 1000;
        return String.format(Locale.US, "%02d:%02d", t/60, t%60);
    }

    private void capture() {
        AudioManager am = getSystemService(AudioManager.class);
        AudioRecord mic = null;
        String result = "No audio received";
        try (Clip clip = new Clip(this)) {
            AudioDeviceInfo input = null;
            for (AudioDeviceInfo d : am.getDevices(AudioManager.GET_DEVICES_INPUTS))
                if (d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_SCO) input = d;
            if (input == null) throw new IOException("Watch mic unavailable");
            mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, Clip.RATE,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, 16000);
            if (!mic.setPreferredDevice(input)) throw new IOException("Could not select watch mic");
            mic.startRecording();
            Mute gate = new Mute();
            byte[] buf = new byte[640];
            long lastFrame = SystemClock.elapsedRealtime();
            while (!closing) {
                int n = mic.read(buf, 0, buf.length, AudioRecord.READ_NON_BLOCKING);
                if (n < 0 || SystemClock.elapsedRealtime()-lastFrame > 2000) break;
                if (n == 0) { Thread.sleep(8); continue; }
                lastFrame = SystemClock.elapsedRealtime();
                AudioDeviceInfo route = mic.getRoutedDevice();
                if (route == null || route.getId() != input.getId() || !LocalLink.ready(this)) break;
                AudioRecordingConfiguration c = mic.getActiveRecordingConfiguration();
                if (c != null && c.isClientSilenced()) break;
                boolean write = gate.accept(buf,n);
                muted = gate.paused();
                if (manual || !write) continue;
                int peak = 0;
                for (int i=1;i<n;i+=2) peak=Math.max(peak, Math.abs((buf[i]<<8)|(buf[i-1]&255)));
                level = peak;
                clip.write(buf,n);
                elapsed = clip.millis();
            }
            mic.stop(); mic.release(); mic=null;
            Uri saved = clip.save(this);
            if (saved != null) {
                last = saved;
                getSharedPreferences("clips",0).edit().putString("last",saved.toString()).apply();
                result = "Saved in Recordings / Voice Recorder";
            }
        } catch (Exception e) {
            result = "Recording failed · "+e.getMessage();
            android.util.Log.e("WatchRecorder","Recording failed",e);
        } finally {
            if (mic != null) mic.release();
        }
        String message = result;
        ui.post(()->{ LocalLink.stop();idle(message); });
    }

    private void idle(String message) {
        live = false;
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        status.setText(elapsed > 0 ? "CMF Watch Pro 2" : "Ready");
        timer.setText(duration());
        hint.setText(message);
        pause.setVisibility(last == null ? View.GONE : View.VISIBLE);
        pause.setText("Play last recording");
        pause.setOnClickListener(v -> play(last));
        stop.setText("All recordings"); stop.setEnabled(true);
        stop.setOnClickListener(v -> library());
    }

    LinearLayout layout() {
        LinearLayout box = new LinearLayout(this);
        box.setBackgroundColor(0xff101012); box.setGravity(Gravity.CENTER);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(dp(24), i.top+dp(26), dp(24), i.bottom+dp(30)); return insets;
        });
        TextView title = label("Watch Recorder", 22, WHITE);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        box.addView(title);
        return box;
    }

    private void play(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"audio/mp4")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
        } catch (Exception e) {
            Toast.makeText(this,"Cannot open recording",Toast.LENGTH_LONG).show();
        }
    }

    static final Uri AUDIO = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;

    Cursor recordings() {
        return getContentResolver().query(AUDIO, new String[]{"_id", "date_added", "duration"},
                "owner_package_name=? AND is_pending=0 AND is_trashed=0",
                new String[]{getPackageName()}, "date_added DESC, _id DESC");
    }

    private void library() {
        LinearLayout box = layout();
        TextView guide = label("Dial 45 on the watch", 23, WHITE);
        guide.setTypeface(Typeface.DEFAULT_BOLD);
        guide.setPadding(0, dp(40), 0, dp(6));
        box.addView(guide);
        box.addView(label("Mute to pause  ·  Hang up to save",15,DIM));
        box.addView(label("Playback codes 450–459  ·  Newest first",15,DIM));
        TextView section = label("Recordings",16,RED);
        section.setGravity(Gravity.START);
        section.setPadding(0,dp(40),0,dp(14));
        box.addView(section,-1,-2);
        ScrollView scroll = new ScrollView(this);
        LinearLayout items = new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(items);
        box.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        setContentView(box);
        DateFormat format = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT);
        try (Cursor cursor = recordings()) {
            if (cursor != null) while (cursor.moveToNext()) {
                Uri item = ContentUris.withAppendedId(AUDIO, cursor.getLong(0));
                String date = format.format(new Date(cursor.getLong(1)*1000L));
                long seconds = cursor.getLong(2)/1000;
                LinearLayout row = new LinearLayout(this);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(14),dp(18),dp(14),dp(18));
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(0xff222226);bg.setCornerRadius(dp(18));row.setBackground(bg);
                String code = cursor.getPosition() < 10 ? "45" + cursor.getPosition() : "▶";
                row.addView(label(code, 16, RED),dp(38),-2);
                TextView when = label(date,15,WHITE);
                when.setGravity(Gravity.START);when.setPadding(dp(10),0,dp(6),0);
                row.addView(when,new LinearLayout.LayoutParams(0,-2,1));
                row.addView(label(String.format(Locale.US,"%02d:%02d",seconds/60,seconds%60),14,DIM));
                row.setOnClickListener(v->play(item));
                row.setContentDescription("Play " + date + ", " + code);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
                lp.bottomMargin=dp(10);items.addView(row,lp);
            }
            if (items.getChildCount()==0) items.addView(label("Your first watch recording will appear here.",15,DIM));
        } catch (Exception e) { items.addView(label("Open Recordings / Voice Recorder in My Files.",15,DIM)); }
        box.addView(label("Recordings / Voice Recorder",13,DIM));
    }

    private void stopping() { closing=true; stop.setEnabled(false); }
    @Override protected void onStop() {
        if (live) stopping();
        super.onStop();
    }
}
