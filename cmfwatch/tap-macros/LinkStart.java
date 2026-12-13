package dev.local.macros;

import android.app.Activity;
import android.content.Intent;
import android.os.*;
import android.view.Gravity;
import android.widget.*;
import dev.local.watchrecorder.LocalLink;

/** Starts the local watch call and stays visible while recording for Miles. */
public final class LinkStart extends Activity {
    private Dictation dictation;
    private MilesAudio clip;

    @Override protected void onStop() {
        if (dictation != null) dictation.cancel();
        if (clip != null) clip.cancel();
        super.onStop();
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) { finish(); return; }
        boolean mute = getIntent().getBooleanExtra("mute",false);
        String token = getIntent().getStringExtra("token");
        boolean note = token != null && token.startsWith("macro-note-");
        // Voice: record an audio clip for Miles instead of typed dictation.
        boolean voice = note && getIntent().getBooleanExtra("voice",false);
        TextView label = new TextView(this);
        label.setText(mute ? "Connecting watch controls…\nChecking the watch mic for mute" : "Connecting watch controls…");
        label.setTextSize(18);
        label.setGravity(Gravity.CENTER);
        if (note) {
            setTitle("Miles");
            label.setText(voice ? "Miles  ·  Starting voice note…" : "Miles  ·  Starting watch dictation…");
            label.setKeepScreenOn(true);
            label.setPadding(48,48,48,48);
        }
        setContentView(label);
        label.post(() -> {
            try {
                if ((note || mute) && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != 0)
                    throw new java.io.IOException("Allow microphone access for watch audio");
                LocalLink.begin(this,token);
                if (voice) {
                    clip = new MilesAudio(this,label);
                    clip.start(token);
                    return;
                }
                if (note) {
                    dictation = new Dictation(this,label);
                    dictation.start(token);
                    return;
                }
                if (mute) startForegroundService(new Intent(this,MuteMonitor.class).putExtra("token",token));
                label.postDelayed(this::finish,450);
            } catch (Exception e) {
                Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }
}
