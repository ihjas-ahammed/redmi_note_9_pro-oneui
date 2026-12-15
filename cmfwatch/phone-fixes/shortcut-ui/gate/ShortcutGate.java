package dev.local.callui;

import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.telecom.Call;
import android.telecom.InCallService;
import android.telephony.TelephonyManager;
import android.util.Log;
import java.util.IdentityHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Main-looper adapter for Samsung's two UI callbacks. Never changes a Telecom call. */
public final class ShortcutGate extends Call.Callback {
    private static final IdentityHashMap<Call, ShortcutGate> pending = new IdentityHashMap<>();
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Executor reader = Executors.newSingleThreadExecutor();
    private static final Uri STATUS = Uri.parse("content://dev.local.hotspot.shortcuts");
    private static final String TAG = "ShortcutUI";
    private final InCallService service;
    private final Call call;
    private final String code;
    private final long created;
    private final Runnable timeout = () -> {
        Log.w(TAG, "No acknowledgement before deadline");
        show();
    };
    private boolean acknowledged;

    private ShortcutGate(InCallService service, Call call, String code) {
        this.service = service;
        this.call = call;
        this.code = code;
        created = SystemClock.elapsedRealtime() - (System.currentTimeMillis() - call.getDetails().getCreationTimeMillis());
    }

    private static String candidate(Call.Details d) {
        if (d == null || d.getCallDirection() != Call.Details.DIRECTION_OUTGOING
                || d.getState() != Call.STATE_CONNECTING
                || (d.getCallProperties() & (Call.Details.PROPERTY_NETWORK_IDENTIFIED_EMERGENCY_CALL
                | Call.Details.PROPERTY_EMERGENCY_CALLBACK_MODE | Call.Details.PROPERTY_SELF_MANAGED
                | Call.Details.PROPERTY_IS_EXTERNAL_CALL | Call.Details.PROPERTY_CONFERENCE)) != 0)
            return null;
        Uri u = d.getHandle();
        if (u == null || !"tel".equals(u.getScheme()) || u.getFragment() != null) return null;
        String s = u.getSchemeSpecificPart();
        return s != null && s.matches("(?:[0-9]{1,8}|00[0-9]{1,40})") ? s : null;
    }

    public static boolean defer(InCallService service, Call call) {
        if (pending.containsKey(call)) return true;
        try {
            String code = candidate(call.getDetails());
            if (code == null) {
                Call.Details d = call.getDetails();
                if (d != null && d.getCallDirection() == Call.Details.DIRECTION_OUTGOING)
                    Log.w(TAG, "Stock outgoing state=" + d.getState() + " properties=" + d.getCallProperties());
                return false;
            }
            if (service.getSystemService(TelephonyManager.class).isEmergencyNumber(code)) return false;
            ShortcutGate g = new ShortcutGate(service, call, code);
            long age = SystemClock.elapsedRealtime() - g.created;
            if (age < 0 || age > 3000) {
                Log.w(TAG, "Creation time outside window");
                return false;
            }
            Log.w(TAG, "Waiting for shortcut decision");
            pending.put(call, g);
            call.registerCallback(g, main);
            main.postDelayed(g.timeout, 1000);
            g.poll();
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "Stock fallback " + e.getClass().getSimpleName());
            removed(call);
            return false;
        }
    }

    private void poll() {
        if (pending.get(call) != this || acknowledged) return;
        reader.execute(() -> {
            try {
                Bundle b = service.getContentResolver().call(STATUS, "accepted", null, null);
                long time = b == null ? 0 : b.getLong("time");
                boolean matched = b != null && time >= created && time <= SystemClock.elapsedRealtime()
                        && code.equals(b.getString("code"));
                main.post(() -> {
                    if (pending.get(call) != this) return;
                    if (matched) {
                        acknowledged = true;
                        main.removeCallbacks(timeout);
                        Log.w(TAG, "Confirmed local shortcut");
                    } else main.postDelayed(this::poll, 55);
                });
            } catch (RuntimeException e) {
                Log.w(TAG, "Status unavailable " + e.getClass().getSimpleName());
                main.post(this::show);
            }
        });
    }

    private void show() {
        if (pending.get(call) != this || !removed(call)) return;
        // Pass this call to Samsung exactly once.
        Log.w(TAG, "Returned to Samsung state=" + call.getDetails().getState());
        Stock.add(service, call);
    }

    @Override public void onStateChanged(Call c, int state) {
        if (state != Call.STATE_CONNECTING && state != Call.STATE_DISCONNECTING
                && state != Call.STATE_DISCONNECTED) show();
    }

    @Override public void onDetailsChanged(Call c, Call.Details details) {
        int state = details.getState();
        if (state != Call.STATE_DISCONNECTING && state != Call.STATE_DISCONNECTED
                && !code.equals(candidate(details))) show();
    }

    public static boolean removed(Call call) {
        ShortcutGate g = pending.remove(call);
        if (g == null) return false;
        main.removeCallbacks(g.timeout);
        call.unregisterCallback(g);
        return true;
    }
}
