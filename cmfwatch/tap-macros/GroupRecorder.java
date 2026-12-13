package dev.local.macros;

import android.content.Intent;
import android.view.Gravity;
import android.widget.*;
import java.io.File;
import java.io.IOException;
import java.util.Properties;
import dev.local.macros.WatchScript.Action;

/** Keep the action chooser over the same app between takes. */
final class GroupRecorder {
    private final Floater f;
    private final Intent setup;
    private final String script;
    private final String pkg;
    private boolean bottom;
    private File pending;

    GroupRecorder(Floater f, Intent setup) {
        this.f = f;
        this.setup = setup;
        script = f.name;
        pkg = setup.getStringExtra("pkg");
    }

    private TextView button(String title, int color, Runnable click) {
        TextView v = new TextView(f);
        v.setText(title);
        v.setTextSize(14);
        v.setTextColor(color);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(f.dp(46));
        v.setPadding(f.dp(9), 0, f.dp(9), 0);
        v.setOnClickListener(view -> click.run());
        return v;
    }

    void open() {
        if (pkg == null) { menu(); return; }
        f.stop.setVisibility(android.view.View.GONE);
        f.label.setText("Opening app…");
        new Thread(() -> {
            try {
                Floater.openApp(pkg, setup.getStringExtra("act"), setup.getBooleanExtra("fresh", false));
                f.ui.post(this::menu);
            } catch (Exception e) {
                f.ui.post(() -> {
                    Toast.makeText(f, "Could not open app", Toast.LENGTH_LONG).show();
                    f.dismiss();
                });
            }
        }).start();
    }

    private void menu() {
        if (!Floater.running) return;
        f.pill.removeAllViews();
        f.pill.setOrientation(LinearLayout.VERTICAL);
        f.pill.setPadding(f.dp(12), f.dp(6), f.dp(12), f.dp(6));
        LinearLayout top = new LinearLayout(f);
        top.addView(button("Record action", Main.TEXT, this::collapse));
        top.addView(button(bottom ? "Move ↑" : "Move ↓", Main.DIM, () -> {
            bottom = !bottom;
            f.layout.gravity = (bottom ? Gravity.BOTTOM : Gravity.TOP) | Gravity.CENTER_HORIZONTAL;
            f.wm.updateViewLayout(f.pill, f.layout);
            menu();
        }));
        top.addView(button("Done", Main.GREEN, f::dismiss));
        f.pill.addView(top);
        Properties m = Floater.readMeta(f, script);
        LinearLayout row = null;
        for (Action a : Action.values()) {
            if (a.ordinal() % 2 == 0) {
                row = new LinearLayout(f);
                f.pill.addView(row, -1, -2);
            }
            boolean linked = !WatchScript.recording(m, a).isEmpty();
            TextView v = button((linked ? "✓  " : "●  ") + a.label, linked ? Main.GREEN : Main.RED, () -> take(a));
            row.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        }
        f.pill.addView(button("Collapse", Main.DIM, this::collapse));
    }

    private void collapse() {
        f.pill.removeAllViews();
        f.pill.addView(button("Record next  ▾", Main.GREEN, this::menu));
    }

    private void take(Action action) {
        String base = script + "_" + action.name().toLowerCase(java.util.Locale.ROOT);
        String next = base;
        for (int i = 2; Floater.taken(f, next); i++) next = base + "_" + i;
        final String name = next;
        Properties meta = new Properties();
        if (action == Action.START && pkg != null) {
            for (String k : new String[]{"pkg", "act", "label"}) meta.setProperty(k, setup.getStringExtra(k));
            meta.setProperty("fresh", setup.getBooleanExtra("fresh", false) ? "1" : "0");
        }
        if (!Floater.writeMeta(f, name, meta)) return;
        f.pill.removeAllViews();
        f.pill.setOrientation(LinearLayout.HORIZONTAL);
        f.pill.addView(f.dot);
        f.pill.addView(f.label);
        f.pill.addView(f.stop);
        f.label.setText("Starting…");
        f.dot.setTextColor(Main.DIM);
        f.stop.setVisibility(android.view.View.GONE);
        File file = new File(Floater.macroDir(f), name + ".mac");
        File flag = new File(file + ".take");
        try {
            if (!flag.createNewFile()) throw new IOException("Recording already open");
        } catch (IOException e) {
            new File(Floater.macroDir(f), name + ".meta").delete();
            Toast.makeText(f, "Could not start recording", Toast.LENGTH_LONG).show();
            menu();
            return;
        }
        pending = flag;
        new Thread(() -> {
            try {
                String result = AdbShell.run("CLASSPATH=" + f.getPackageCodePath()
                        + " app_process /system/bin dev.local.macros.Root take " + file.getAbsolutePath(),
                        () -> f.ui.post(() -> {
                            if (pending != flag) return;
                            f.label.setText(action.label);
                            f.dot.setTextColor(Main.RED);
                            f.stop.setText("Stop & save");
                            f.stop.setVisibility(android.view.View.VISIBLE);
                            f.stop.setOnClickListener(v -> stop(flag));
                        }));
                if (!result.contains("recording /dev/input/")) throw new IOException("Recorder unavailable or busy");
            } catch (Exception e) {
                f.ui.post(() -> Toast.makeText(f, "Recorder: " + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                flag.delete();
                f.ui.post(() -> {
                    if (pending != flag) return;
                    pending = null;
                    save(action, name, file);
                });
            }
        }).start();
    }

    private void stop(File flag) {
        try (java.io.FileOutputStream out = new java.io.FileOutputStream(flag)) {
            out.write(1);
            f.stop.setVisibility(android.view.View.GONE);
            f.label.setText("Saving…");
        } catch (IOException e) {
            f.label.setText("Try again");
        }
    }

    void close() {
        if (pending != null) pending.delete();
        pending = null;
    }

    private void save(Action action, String name, File file) {
        String message = "Nothing recorded";
        if (file.length() > 8) {
            Properties m = Floater.readMeta(f, script);
            m.setProperty(action.key, name);
            message = WatchScript.isScript(m) && Floater.writeMeta(f, script, m)
                    ? "Saved " + action.label : "Saved recording without linking";
        } else {
            file.delete();
            new File(Floater.macroDir(f), name + ".meta").delete();
        }
        Toast.makeText(f, message, Toast.LENGTH_SHORT).show();
        menu();
    }
}
