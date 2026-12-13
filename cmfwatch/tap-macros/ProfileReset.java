package dev.local.macros;

import android.bluetooth.*;
import android.content.Context;
import android.media.AudioManager;
import android.os.Looper;
import android.os.SystemClock;
import android.telecom.TelecomManager;
import android.telephony.*;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/** Work around the CMF's stale in-call UI after a local call handoff.
 * See docs/watch-recorder-handoff.md. Only the Calls profile gets cycled. */
public final class ProfileReset implements BluetoothProfile.ServiceListener {
    private static final String FILES = "/data/data/dev.local.watchrecorder/files/";
    private final CountDownLatch ready = new CountDownLatch(1);
    private volatile BluetoothHeadset headset;

    public void onServiceConnected(int kind, BluetoothProfile profile) {
        headset = (BluetoothHeadset)profile;
        ready.countDown();
    }
    public void onServiceDisconnected(int kind) { headset = null; }

    static File flag(String token) {
        boolean macro = token.startsWith("macro-");
        java.util.UUID.fromString(token.startsWith("macro-note-") ? token.substring(11)
                : macro ? token.substring(6) : token);
        return new File(macro ? "/data/data/dev.local.macros/files/" : FILES, token);
    }

    static void schedule(String token) throws Exception {
        flag(token);
        Root.sh("CLASSPATH=$(pm path dev.local.macros | cut -d: -f2) setsid nohup app_process /system/bin "
                + "dev.local.macros.ProfileReset " + token
                + " >/data/local/tmp/tm-profile-reset.log 2>&1 </dev/null & sleep 0.25");
    }

    private boolean idle(Context c) {
        TelecomManager calls = c.getSystemService(TelecomManager.class);
        if (calls.isInCall() || c.getSystemService(AudioManager.class).getMode() != 0) return false;
        TelephonyManager radio = c.getSystemService(TelephonyManager.class);
        for (SubscriptionInfo s : c.getSystemService(SubscriptionManager.class).getActiveSubscriptionInfoList())
            if (radio.createForSubscriptionId(s.getSubscriptionId()).getCallStateForSubscription() != 0) return false;
        return true;
    }

    private void reset(Context c) throws Exception {
        BluetoothAdapter bt = c.getSystemService(BluetoothManager.class).getAdapter();
        if (!bt.getProfileProxy(c,this,BluetoothProfile.HEADSET) || !ready.await(4,TimeUnit.SECONDS)) return;
        BluetoothHeadset h = headset;
        if (h == null) return;
        try {
            BluetoothDevice watch = null;
            for (BluetoothDevice d : h.getConnectedDevices()) {
                if (!String.valueOf(d.getName()).startsWith("CMF Watch Pro 2")) continue;
                if (watch != null) return;
                watch = d;
            }
            if (watch == null || !idle(c) || h.isAudioConnected(watch)) {
                System.out.println("Skipped reset because watch is absent or phone busy");
                return;
            }
            if (!(boolean)BluetoothHeadset.class.getMethod("disconnect",BluetoothDevice.class).invoke(h,watch)) return;
            for (int i=0;i<40 && h.getConnectionState(watch)!=BluetoothProfile.STATE_DISCONNECTED;i++)
                Thread.sleep(100);
            Thread.sleep(1300);
            if (h.getConnectionState(watch)==BluetoothProfile.STATE_DISCONNECTED)
                BluetoothHeadset.class.getMethod("connect",BluetoothDevice.class).invoke(h,watch);
            for (int i=0;i<80 && h.getConnectionState(watch)!=BluetoothProfile.STATE_CONNECTED;i++)
                Thread.sleep(100);
            System.out.println("CMF Calls profile connected: "+(h.getConnectionState(watch)==BluetoothProfile.STATE_CONNECTED));
        } finally { bt.closeProfileProxy(BluetoothProfile.HEADSET,h); }
    }

    public static void main(String[] args) throws Exception {
        File active = flag(args[0]);
        long until = SystemClock.elapsedRealtime()+86410000L;
        while (active.exists()) {
            if (SystemClock.elapsedRealtime() > until) return;
            Thread.sleep(300);
        }
        Thread.sleep(1100);
        Context c = ReplayPower.context();
        new Thread(()->{
            try { new ProfileReset().reset(c); }
            catch (Exception e) { e.printStackTrace(); }
            finally { System.exit(0); }
        }).start();
        Looper.loop();
    }
}
