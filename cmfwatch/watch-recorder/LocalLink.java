package dev.local.watchrecorder;

import android.content.*;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.telecom.*;
import java.io.File;
import java.io.IOException;

/** Answer our own local VoIP connection while the watch still owns SCO.
 * No SIM, network destination, assistant or phone account chosen by the user. */
public final class LocalLink extends ConnectionService {
    private static volatile Session current;
    private abstract static class Session extends Connection {
        String owner;
        abstract void finish(boolean hangup);
        @Override public void onDisconnect() { finish(true); }
        @Override public void onReject() { finish(false); }
        @Override public void onAbort() { finish(false); }
    }
    private static String pending;
    private static final Handler main = new Handler(Looper.getMainLooper());

    static boolean watch(AudioDeviceInfo d) {
        return d != null && d.getType() == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
                && String.valueOf(d.getProductName()).startsWith("CMF Watch Pro 2");
    }

    public static boolean ready(Context c) {
        AudioManager a = c.getSystemService(AudioManager.class);
        Connection link = current;
        return link != null && link.getState() == Connection.STATE_ACTIVE
                && a.getMode() == AudioManager.MODE_IN_COMMUNICATION && watch(a.getCommunicationDevice());
    }

    private static boolean miles(String token) {
        return token != null && token.startsWith("macro-note-");
    }

    private static String displayName(Context context, String token) {
        return miles(token) ? "Miles" : context.getApplicationInfo().loadLabel(context.getPackageManager()).toString();
    }

    public static void begin(Context c, String token) throws IOException {
        begin(c, token, miles(token) ? "Miles" : token != null && token.startsWith("macro-") ? "macro" : "45");
    }

    /** Tap Macros' scroll mode: place our own call to the watch, with nothing dialled. Not while any call is on. */
    public static void call(Context c, String token) throws IOException {
        AudioManager a = c.getSystemService(AudioManager.class);
        if (current != null || pending != null || a.getMode() != AudioManager.MODE_NORMAL || !placed(token)
                || !token.matches("[a-zA-Z0-9-]+")) throw new IOException("Phone is busy");
        TelecomManager tm = c.getSystemService(TelecomManager.class);
        PhoneAccountHandle h = new PhoneAccountHandle(new ComponentName(c, LocalLink.class), "CMF-Recording");
        tm.registerPhoneAccount(PhoneAccount.builder(h, "Recording")
                .setCapabilities(PhoneAccount.CAPABILITY_SELF_MANAGED).addSupportedUriScheme("watchrec").build());
        Bundle b = new Bundle();
        b.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, h);
        pending = token;
        main.postDelayed(() -> { if (token.equals(pending)) pending = null; }, 6000);
        try { tm.placeCall(Uri.parse("watchrec:Recording"), b); }
        catch (RuntimeException e) { pending = null; throw new IOException(e); }
    }

    private static boolean placed(String token) { return token != null && token.startsWith("macro-rec-"); }

    @Override public Connection onCreateOutgoingConnection(PhoneAccountHandle h, ConnectionRequest request) {
        if (!placed(pending)) return Connection.createFailedConnection(new DisconnectCause(DisconnectCause.ERROR));
        return connect(request, true);
    }

    static void begin(Context c, String token, String code) throws IOException {
        AudioManager a = c.getSystemService(AudioManager.class);
        if (current != null || pending != null || a.getMode() != AudioManager.MODE_IN_CALL
                || !watch(a.getCommunicationDevice()) || token == null || !token.matches("[a-zA-Z0-9-]+"))
            throw new IOException("Dial from the CMF watch first");
        TelecomManager tm = c.getSystemService(TelecomManager.class);
        PhoneAccountHandle h = new PhoneAccountHandle(new ComponentName(c, LocalLink.class), miles(token) ? "CMF-Miles" : "CMF");
        tm.registerPhoneAccount(PhoneAccount.builder(h, displayName(c,token))
                .setCapabilities(PhoneAccount.CAPABILITY_SELF_MANAGED).addSupportedUriScheme("watchrec").build());
        Bundle b = new Bundle();
        b.putParcelable(TelecomManager.EXTRA_INCOMING_CALL_ADDRESS, Uri.parse("watchrec:" + code));
        pending = token;
        main.postDelayed(() -> { if (token.equals(pending)) pending = null; }, 6000);
        tm.addNewIncomingCall(h, b);
    }

    @Override public Connection onCreateIncomingConnection(PhoneAccountHandle h, ConnectionRequest request) {
        return connect(request, false);
    }

    private Connection connect(ConnectionRequest request, boolean outgoing) {
        String token = pending;
        pending = null;
        if (token == null || current != null) return Connection.createFailedConnection(new DisconnectCause(DisconnectCause.ERROR));
        File flag = new File(getFilesDir(), token);
        Session link = new Session() {
            @Override void finish(boolean hangup) {
                if (current != this) return;
                current = null;
                // Only Telecom's disconnect request can commit a transcript.
                // Local cleanup, route loss and watchdog expiry must cancel it.
                if (!hangup || !(miles(token) || placed(token))
                        || !flag.renameTo(new File(flag + ".hangup"))) flag.delete();
                setDisconnected(new DisconnectCause(DisconnectCause.LOCAL));
                destroy();
            }

            // With earbuds connected too, Android may pick those. Ask for the watch by name.
            private CallEndpoint wanted, now;
            private void pick() {
                if (!placed(token) || wanted == null || current != this || wanted.equals(now)) return;
                requestCallEndpointChange(wanted, getMainExecutor(), new OutcomeReceiver<>() {
                    @Override public void onResult(Void v) {}
                    @Override public void onError(CallEndpointException e) { android.util.Log.w("LocalLink", "watch route: " + e); }
                });
            }
            @Override public void onAvailableCallEndpointsChanged(java.util.List<CallEndpoint> all) {
                for (CallEndpoint e : all) if (e.getEndpointType() == CallEndpoint.TYPE_BLUETOOTH
                        && String.valueOf(e.getEndpointName()).startsWith("CMF Watch Pro 2")) wanted = e;
                pick();
            }
            @Override public void onCallEndpointChanged(CallEndpoint e) { now = e; if (getState() == STATE_ACTIVE) pick(); }
        };
        link.owner = token;
        current = link;
        link.setConnectionProperties(Connection.PROPERTY_SELF_MANAGED);
        link.setConnectionCapabilities(Connection.CAPABILITY_MUTE);
        link.setAudioModeIsVoip(true);
        link.setAddress(request.getAddress(), TelecomManager.PRESENTATION_ALLOWED);
        link.setCallerDisplayName(displayName(this,token), TelecomManager.PRESENTATION_ALLOWED);
        link.setInitializing();
        if (outgoing) link.setDialing(); else link.setRinging();
        main.postDelayed(() -> {
            if (current != link) return;
            link.setActive();
            if (!outgoing) link.setAudioRoute(CallAudioState.ROUTE_BLUETOOTH);
        }, 300);
        main.post(new Runnable() {
            final long start = SystemClock.elapsedRealtime();
            long lastReady = start;
            boolean connected;
            public void run() {
                if (current != link) return;
                long now = SystemClock.elapsedRealtime();
                if (ready(LocalLink.this)) {
                    lastReady = now;
                    if (!connected) {
                        try { connected = flag.createNewFile(); }
                        catch (IOException e) { link.finish(false); return; }
                    }
                }
                boolean stale = token.startsWith("macro-") && connected
                        && System.currentTimeMillis() - flag.lastModified() > 15000;
                if (stale || now - lastReady > (connected ? 1200 : 6000) || (connected && !flag.exists())
                        || now - start >= 86400000L) link.finish(false);
                else main.postDelayed(this, 150);
            }
        });
        return link;
    }

    // A recording may still be publishing when another watch call starts.
    public static boolean ready(Context c, String token) {
        Session link = current;
        return link != null && token.equals(link.owner) && ready(c) && link == current;
    }

    public static void stop(String token) {
        if (token.equals(pending)) pending = null;
        if (current != null && token.equals(current.owner)) current.finish(false);
    }

    public static void stop() {
        pending = null;
        if (current != null) current.finish(false);
    }
}
