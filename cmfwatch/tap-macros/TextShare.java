package dev.local.macros;

import android.app.Activity;
import android.content.*;
import android.widget.Toast;

/** Started only by the root helper (not exported): offers the message WhatsApp has just copied to other apps, Claude first. */
public final class TextShare extends Activity {
    private boolean done;

    @Override public void onWindowFocusChanged(boolean focus) { // the clipboard is only readable in front
        if (!focus || done) return;
        done = true;
        ClipData clip = getSystemService(ClipboardManager.class).getPrimaryClip();
        CharSequence text = clip == null || clip.getItemCount() == 0 ? null : clip.getItemAt(0).getText();
        // Never something copied earlier.
        if (text == null || text.length() == 0 || System.currentTimeMillis() - clip.getDescription().getTimestamp() > 8000)
            Toast.makeText(this, "The message was not copied", Toast.LENGTH_LONG).show();
        else {
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text.toString());
            Intent choose = Intent.createChooser(send, null);
            Intent claude = new Intent(send).setPackage("com.anthropic.claude");
            ComponentName to = claude.resolveActivity(getPackageManager());
            if (to != null) choose.putExtra(Intent.EXTRA_INITIAL_INTENTS, new Intent[]{claude.setComponent(to)});
            startActivity(choose);
        }
        finish();
    }
}
