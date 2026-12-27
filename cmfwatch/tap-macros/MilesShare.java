package dev.local.macros;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;
import java.io.File;

/** Started only by the root helper (not exported): share one clip to the Miles chat in WhatsApp. */
public final class MilesShare extends Activity {
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            String name = getIntent().getStringExtra("clip");
            String jid = getIntent().getStringExtra("jid");
            if (state != null || name == null || !name.matches(AudioShare.NAME) || jid == null || !jid.matches("[0-9-]{1,40}@(bot|s\\.whatsapp\\.net|g\\.us|lid)"))
                throw new IllegalArgumentException("Invalid Miles clip");
            File f = new File(AudioShare.dir(this), name);
            if (!f.isFile()) throw new IllegalArgumentException("Clip missing");
            Uri uri = AudioShare.uri(f);
            Intent send = new Intent(Intent.ACTION_SEND)
                    .setComponent(new ComponentName("com.whatsapp", "com.whatsapp.contact.ui.picker.ExternalShareAlias"))
                    .setType(AudioShare.mime(name))
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .putExtra("jid", jid)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            send.setClipData(ClipData.newRawUri("", uri));
            startActivity(send);
        } catch (Exception e) {
            Toast.makeText(this, "Voice message: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        finish();
    }
}
