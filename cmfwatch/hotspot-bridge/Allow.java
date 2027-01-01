package dev.local.hotspot;

import ai.meta.miles.api.MilesApi;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

/**
 * Asks once whether this app may use the watch in Miles. It has no other screen, so root opens it:
 * am start -n dev.local.hotspot/.Allow
 */
public final class Allow extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) return; // the page of Miles is still open
        if (MilesApi.isAvailable(this)) MilesApi.connect(this, 1, MilesApi.READ, MilesApi.CONTROL);
        else done("Install the newest Miles first");
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        new Thread(() -> {
            String s;
            try { s = MilesApi.access(this).contains(MilesApi.CONTROL) ? "Call Toggles may use the watch" : "Not allowed: 00 cannot change the replies"; }
            catch (MilesApi.MilesException e) { s = e.getMessage(); }
            String said = s;
            runOnUiThread(() -> done(said));
        }).start();
    }
    private void done(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); finish(); }
}
