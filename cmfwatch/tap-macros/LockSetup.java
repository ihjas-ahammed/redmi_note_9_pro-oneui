package dev.local.macros;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.Toast;

/** Asks for the lock password once, checks it with Android, then turns the widget OFF. */
public class LockSetup extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        EditText field = new EditText(this);
        field.setHint("Lock screen password or PIN");
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Auto-unlock")
                .setMessage("Stored encrypted on this phone. While the widget says OFF, anyone who wakes the phone gets in.")
                .setView(field)
                .setPositiveButton("Verify & turn off lock", (d, w) -> verify(field.getText().toString()))
                .setNegativeButton("Cancel", (d, w) -> finish())
                .setOnCancelListener(d -> finish())
                .show();
    }

    private void verify(String password) {
        if (password.isEmpty()) { finish(); return; }
        new Thread(() -> {
            String error = null;
            try {
                String result = AdbShell.run("locksettings verify --old " + LockSecret.quote(password));
                if (result.contains("verified successfully")) LockSecret.save(this, password);
                else error = "Android did not accept that password";
            } catch (Exception e) {
                error = "Could not check it (is adb on port 5555?)";
            }
            final String message = error;
            runOnUiThread(() -> {
                if (message == null) LockWidget.set(this, true);
                else Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                finish();
            });
        }).start();
    }
}
