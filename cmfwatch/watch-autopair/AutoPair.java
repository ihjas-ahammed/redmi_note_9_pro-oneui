package dev.local.autopair;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.system.Os;

/**
 * Pairs a Bluetooth device without any on-screen confirmation.
 * Run as root (adbd or init): app_process / dev.local.autopair.AutoPair <MAC> [timeoutSeconds]
 * Drops to the system uid first, because the Bluetooth stack checks the caller's package/uid.
 * Exit codes: 0 bonded (or already bonded), 1 failed/timeout, 2 bad arguments.
 */
public final class AutoPair {
    static final String PAIRING_REQUEST = "android.bluetooth.device.action.PAIRING_REQUEST";
    static BluetoothDevice device;
    static BluetoothAdapter adapter;
    static Context ctx;
    static Handler h;
    static long deadline;
    static int attempts;

    static void log(String s) {
        System.out.println(s);
        android.util.Log.w("AutoPair", s);
    }

    public static void main(String[] a) throws Exception {
        if (a.length < 1 || !BluetoothAdapter.checkBluetoothAddress(a[0].toUpperCase())) {
            System.err.println("usage: AutoPair <MAC> [timeoutSeconds]");
            System.exit(2);
        }
        final String addr = a[0].toUpperCase();
        int timeout = a.length > 1 ? Integer.parseInt(a[1]) : 120;
        if (Os.getuid() == 0) { Os.setgid(1000); Os.setuid(1000); }
        Looper.prepareMainLooper();
        Class<?> at = Class.forName("android.app.ActivityThread");
        // A bare app_process skips this; without it the Bluetooth service binder is never registered
        // and BluetoothManager.getAdapter() returns null.
        try { at.getMethod("initializeMainlineModules").invoke(null); } catch (Throwable e) { log("mainline init: " + e); }
        Object t = at.getMethod("systemMain").invoke(null);
        ctx = (Context) at.getMethod("getSystemContext").invoke(t);
        h = new Handler(Looper.getMainLooper());
        deadline = System.currentTimeMillis() + timeout * 1000L;
        adapter = ctx.getSystemService(BluetoothManager.class).getAdapter();
        if (adapter == null) { log("no adapter"); System.exit(1); }

        IntentFilter f = new IntentFilter();
        f.addAction(PAIRING_REQUEST);
        f.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
        f.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);
        ctx.registerReceiver(new BroadcastReceiver() {
            @Override public void onReceive(Context c, Intent i) {
                BluetoothDevice d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice.class);
                if (d == null || !addr.equalsIgnoreCase(d.getAddress())) return;
                if (PAIRING_REQUEST.equals(i.getAction())) {
                    int variant = i.getIntExtra("android.bluetooth.device.extra.PAIRING_VARIANT", -1);
                    log("pairing request, variant " + variant + " -> auto confirm");
                    try {
                        d.getClass().getMethod("setPairingConfirmation", boolean.class).invoke(d, true);
                        if (isOrderedBroadcast()) abortBroadcast();   // keep the confirmation dialog away
                    } catch (Throwable e) { log("confirm failed: " + e); }
                } else {
                    int st = i.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1);
                    log("bond state " + st);
                    if (st == BluetoothDevice.BOND_BONDED) { log("PAIRED"); System.exit(0); }
                }
            }
        }, f, null, h, Context.RECEIVER_EXPORTED);

        device = adapter.getRemoteDevice(addr);
        h.post(AutoPair::step);
        Looper.loop();
    }

    static int confirms;
    static void confirm() {
        try {
            device.getClass().getMethod("setPairingConfirmation", boolean.class).invoke(device, true);
            if (confirms++ == 0) log("pairing pending -> confirming");
        } catch (Throwable e) { log("confirm error: " + e); }
    }

    static void step() {
        try {
            if (System.currentTimeMillis() > deadline) { log("timeout"); System.exit(1); }
            if (!adapter.isEnabled()) { log("waiting for Bluetooth"); h.postDelayed(AutoPair::step, 2000); return; }
            int bs = device.getBondState();
            if (bs == BluetoothDevice.BOND_BONDED) { log("already bonded"); System.exit(0); }
            if (bs == BluetoothDevice.BOND_BONDING) {
                // Samsung's Settings starts its own pairing dialog (no interceptable broadcast), so approve
                // the pending request directly, exactly as its "Pair" button does. Harmless if none is pending.
                confirm();
                h.postDelayed(AutoPair::step, 500);
                return;
            }
            attempts++;
            log("createBond attempt " + attempts + " -> " + device.createBond());
            h.postDelayed(AutoPair::step, 1500);    // then keep checking; retry createBond if nothing forms
        } catch (Throwable e) {
            log("error: " + e);
            h.postDelayed(AutoPair::step, 3000);
        }
    }
}
