package dev.local.watchrecorder;

import android.content.ContentUris;
import android.database.Cursor;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.util.Locale;

/** A local playback call. No microphone or external player is opened. */
public final class Playback extends Main {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private TextView status, timer;
    private Button pause, stop;
    private ProgressBar progress;
    private boolean linked, audible, paused, done;
    private int slot;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        String token = getIntent().getStringExtra("token");
        slot = getIntent().getIntExtra("slot", -1);
        if (state != null || token == null || !token.matches("[a-fA-F0-9-]{36}") || slot < 0 || slot > 9) {
            finish();
            return;
        }
        LinearLayout box = layout();
        box.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,1));
        box.addView(label("45" + slot + "   ·   " + (slot == 0 ? "Latest recording" : "Recording " + (slot + 1)), 18, RED));
        timer = label("00:00", 60, WHITE);
        timer.setFontFeatureSettings("tnum");
        box.addView(timer);
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        box.addView(progress,-1,dp(20));
        status = label("Connecting to watch…",16,DIM);
        status.setMinHeight(dp(80));
        box.addView(status);
        box.addView(new Space(this),new LinearLayout.LayoutParams(-1,0,1));
        pause = button("Pause",0xff29292e,WHITE);
        pause.setEnabled(false);
        pause.setOnClickListener(v -> toggle());
        box.addView(pause,-1,dp(56));
        box.addView(new Space(this),-1,dp(12));
        stop = button("Stop playback",RED,0xff2f0602);
        stop.setOnClickListener(v -> end("Playback stopped"));
        box.addView(stop,-1,dp(56));
        setContentView(box);
        try (Cursor clips = recordings()) {
            if (clips == null || !clips.moveToPosition(slot)) {
                new File(getFilesDir(),token + ".empty").createNewFile();
                end("No recording for 45" + slot);
                return;
            }
            Uri uri = ContentUris.withAppendedId(AUDIO, clips.getLong(0));
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            player.setDataSource(this, uri);
            player.setOnCompletionListener(p -> end("Playback finished"));
            player.setOnErrorListener((p,what,extra) -> { end("Cannot play this recording"); return true; });
            player.prepare();
            progress.setMax(player.getDuration());
            LocalLink.begin(this, token, "45" + slot);
            linked = true;
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            awaitLink(SystemClock.elapsedRealtime()+6500);
        } catch (Exception e) {
            Log.w("WatchPlayback","Setup failed", e);
            end("Cannot start playback on watch");
        }
    }

    private void awaitLink(long deadline) {
        if (LocalLink.ready(this)) {
            // Give the redirection service time to release the original dial.
            handler.postDelayed(this::startOnWatch, 800);
        } else if (SystemClock.elapsedRealtime() >= deadline) end("Watch unavailable");
        else handler.postDelayed(() -> awaitLink(deadline), 100);
    }

    private void startOnWatch() {
        AudioDeviceInfo watch = getSystemService(AudioManager.class).getCommunicationDevice();
        if (!LocalLink.ready(this) || !LocalLink.watch(watch) || !player.setPreferredDevice(watch)) {
            end("Watch unavailable");
            return;
        }
        player.addOnRoutingChangedListener((AudioRouting.OnRoutingChangedListener) r -> {
            if (!done && audible && !paused && !onWatch()) end("Watch disconnected");
        }, handler);
        startMuted();
        tick();
    }

    private boolean onWatch() {
        return LocalLink.ready(this) && LocalLink.watch(player.getRoutedDevice());
    }

    private void startMuted() {
        player.setVolume(0,0);
        player.start();
        verifyRoute(SystemClock.elapsedRealtime()+1200);
    }

    private void verifyRoute(long deadline) {
        if (onWatch()) {
            if (!paused) player.seekTo(0, MediaPlayer.SEEK_CLOSEST);
            paused = false;
            audible = true;
            player.setVolume(1,1);
            pause.setEnabled(true);
            pause.setText("Pause");
            status.setText("Playing on watch  ·  Hang up to stop");
            Log.i("WatchPlayback", "CMF output confirmed for 45" + slot + ", duration " + player.getDuration());
        } else if (SystemClock.elapsedRealtime() >= deadline) end("No watch audio");
        else handler.postDelayed(() -> verifyRoute(deadline), 40);
    }

    private void toggle() {
        if (!LocalLink.ready(this)) { end("Watch disconnected"); return; }
        if (paused) {
            pause.setEnabled(false);
            startMuted();
        } else {
            audible = false;
            paused = true;
            player.pause();
            pause.setText("Resume");
            status.setText("Paused");
        }
    }

    private void tick() {
        if (done) return;
        if (!LocalLink.ready(this) || (audible && !onWatch())) { end("Watch disconnected"); return; }
        int ms = player.getCurrentPosition();
        timer.setText(String.format(Locale.US,"%02d:%02d",ms/60000,ms/1000%60));
        progress.setProgress(ms);
        handler.postDelayed(this::tick,100);
    }

    private void end(String message) {
        if (done) return;
        done = true;
        handler.removeCallbacksAndMessages(null);
        if (player != null) player.release();
        if (linked) LocalLink.stop();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        status.setText(message);
        pause.setVisibility(View.GONE);
        stop.setText("All recordings");
        stop.setOnClickListener(v -> {
            startActivity(new android.content.Intent(this, Main.class));
            finish();
        });
        Log.i("WatchPlayback","45" + slot + " " + message);
    }

    @Override protected void onStop() {
        if (status != null) end("Playback stopped");
        super.onStop();
    }
}
