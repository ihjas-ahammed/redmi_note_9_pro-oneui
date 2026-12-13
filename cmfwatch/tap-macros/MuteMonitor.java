package dev.local.macros;

import android.app.*;
import android.content.Intent;
import android.media.*;
import android.os.*;
import android.widget.Toast;
import dev.local.watchrecorder.LocalLink;
import dev.local.watchrecorder.Mute;
import java.io.*;

/** The CMF mutes the uplink locally. Only expose one state bit to the macro.
 * Never store audio. Stop if capture is silenced or moves off the watch. */
public final class MuteMonitor extends Service {
    private volatile boolean stopped;
    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        String channel = "watch-buttons";
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(channel, "Watch controls", NotificationManager.IMPORTANCE_LOW));
        startForeground(45, new Notification.Builder(this,channel)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now).setContentTitle("Watch mute control")
                .setContentText("Checking for mute on the watch mic. No audio saved.").setOngoing(true).build());
        new Thread(()->monitor(i.getStringExtra("token"),id),"watch-mute").start();
        return START_NOT_STICKY;
    }

    private void monitor(String token, int id) {
        File muted = new File(getFilesDir(), token + ".muted");
        File active = new File(getFilesDir(),token);
        AudioRecord mic = null;
        try {
            long until = SystemClock.elapsedRealtime()+6500;
            while (!stopped && !active.exists() && SystemClock.elapsedRealtime()<until) Thread.sleep(60);
            if (stopped || !active.exists() || !LocalLink.ready(this)) return;
            AudioManager audio = getSystemService(AudioManager.class);
            AudioDeviceInfo input = null;
            for (AudioDeviceInfo d : audio.getDevices(AudioManager.GET_DEVICES_INPUTS))
                if (d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_SCO) input=d;
            if (input == null) throw new IOException("Watch input missing");
            mic = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,16000,
                    AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,16000);
            if (!mic.setPreferredDevice(input)) throw new IOException("Cannot select watch mic");
            mic.startRecording();
            Mute gate = new Mute();
            byte[] data = new byte[1600];
            while (!stopped && active.exists() && LocalLink.ready(this)) {
                int n = mic.read(data,0,data.length);
                AudioDeviceInfo route = mic.getRoutedDevice();
                AudioRecordingConfiguration config = mic.getActiveRecordingConfiguration();
                if (n<=0 || route==null || route.getId()!=input.getId() || (config!=null && config.isClientSilenced()))
                    throw new IOException("Mic busy or watch disconnected");
                boolean was = gate.paused();
                gate.accept(data,n);
                if (was != gate.paused()) {
                    if (gate.paused()) muted.createNewFile();
                    else muted.delete();
                }
            }
        } catch (Exception e) {
            if (active.exists() && LocalLink.ready(this))
                getMainExecutor().execute(()->Toast.makeText(this,"Watch mute unavailable. Check microphone access.",Toast.LENGTH_LONG).show());
        } finally {
            if (mic != null) mic.release();
            muted.delete();
            stopSelf(id);
        }
    }
    @Override public void onDestroy() { stopped=true; super.onDestroy(); }
}
