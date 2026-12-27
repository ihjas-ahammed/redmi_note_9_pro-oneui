package dev.local.macros;

import android.app.AlertDialog;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.util.*;
import dev.local.macros.WatchScript.Action;
import static dev.local.macros.Main.*;

/** Editor and library cards for scripts. Recordings can be shared across scripts. */
final class Scripts {
    private static final String VOICE_HINT = "WhatsApp · Leave the phone unlocked. Speak when Recording appears. Hang up to send the voice note to Miles and return Home.";
    private static String hint(Properties m) { return Miles.voice(m) ? VOICE_HINT : MILES_HINT; }
    private static final String MILES_HINT = "WhatsApp · Leave the phone unlocked. Speak in English when Listening appears. Hang up to send the text to Miles and return Home. Google can process audio online.";
    private final Main ui;
    Scripts(Main ui) { this.ui = ui; }

    String using(String recording) {
        for (String n : names()) if (WatchScript.uses(Floater.readMeta(ui, n), recording)) return n;
        return null;
    }

    private List<String> names() {
        List<String> result = new ArrayList<>();
        String[] files = ui.dir().list((d, f) -> f.endsWith(".meta"));
        if (files != null) for (String f : files) {
            String n = f.substring(0, f.length() - 5);
            if (WatchScript.isScript(Floater.readMeta(ui, n))) result.add(n);
        }
        Collections.sort(result);
        return result;
    }

    // Separate exact matches keep empty slots local, even if 45 is edited later.
    private boolean playbackCodes(boolean install) {
        String[] files = ui.dir().list((d, f) -> f.endsWith(".meta"));
        if (files == null) return false;
        Set<String> missing = new LinkedHashSet<>();
        for (int i = 0; i < 10; i++) missing.add("45" + i);
        for (String file : files) {
            Properties m = Floater.readMeta(ui, file.substring(0, file.length() - 5));
            String code = m.getProperty("number", "");
            if (!code.matches("45[0-9]")) continue;
            if (WatchScript.playbackSlot(m) < 0 || !missing.remove(code)) {
                if (install) Toast.makeText(ui, code + " is already assigned", Toast.LENGTH_LONG).show();
                return false;
            }
        }
        if (!install) return missing.isEmpty();
        for (String code : missing) {
            if (Floater.taken(ui, "Watch_Play_" + code)) {
                Toast.makeText(ui, "Name in use for " + code, Toast.LENGTH_LONG).show();
                return false;
            }
        }
        for (String code : missing) {
            Properties m = new Properties();
            m.setProperty("number", code);
            m.setProperty(WatchScript.PLAYBACK, "1");
            if (!Floater.writeMeta(ui, "Watch_Play_" + code, m)) return false;
        }
        return true;
    }

    void library(LinearLayout list, String[] files) {
        TextView add = ui.button("+  Watch script", SURFACE, GREEN);
        add.setOnClickListener(v -> edit(null, files));
        list.addView(add);
        boolean playback = playbackCodes(false);
        if (playback) list.addView(ui.caption("Watch Recorder playback  ·  450 newest → 459 tenth newest"), ui.below(10));
        for (String n : names()) {
            Properties m = Floater.readMeta(ui, n);
            LinearLayout card = ui.panel();
            String code = m.getProperty("number", "");
            card.addView(ui.label(n.replace('_', ' '), 19, TEXT, true));
            card.addView(ui.label((code.isEmpty() ? "No dial code" : "Dial " + code)
                    + ("1".equals(m.getProperty(WatchAudio.MIC)) ? "  ·  Audio + mic" : "  ·  Audio"), 15, GREEN, true), ui.below(6));
            for (Action a : Action.values()) {
                String link = WatchScript.recording(m, a);
                if (!link.isEmpty()) card.addView(ui.caption(a.label + "   ·   " + link.replace('_', ' ')), ui.below(4));
            }
            boolean recorder = "1".equals(m.getProperty(WatchScript.RECORDER));
            if (Miles.enabled(m)) card.addView(ui.caption(hint(m)), ui.below(6));
            if (recorder) card.addView(ui.caption("Watch Recorder  ·  Mute to pause, hang up to save"), ui.below(6));
            if (recorder && !playback) {
                TextView enable = ui.button("Enable playback 450–459", SURFACE, GREEN);
                enable.setOnClickListener(v -> { if (playbackCodes(true)) ui.refresh(); });
                card.addView(enable, ui.below(10));
            }
            LinearLayout row = ui.line();
            TextView edit = ui.button("Edit script", SURFACE, TEXT);
            edit.setOnClickListener(v -> edit(n, files));
            TextView record = ui.button("Record group", GREEN, INK);
            record.setOnClickListener(v -> group(n));
            row.addView(edit, ui.weight(0));
            if (!recorder && !Miles.enabled(m)) row.addView(record, ui.weight(8));
            card.addView(row, ui.below(12));
            list.addView(card, ui.below(12));
        }
    }

    void edit(String existing, String[] files) {
        boolean creating = existing == null;
        Properties m = creating ? new Properties() : Floater.readMeta(ui, existing);
        LinearLayout box = ui.column();
        EditText title = ui.field("", "Script name", false);
        if (creating) box.addView(title);
        EditText num = ui.field(m.getProperty("number", ""), "Optional dial code", true);
        num.setContentDescription("Script dial code");
        box.addView(num, ui.below(8));
        boolean miles = Miles.enabled(m);
        box.addView(ui.caption(miles ? hint(m) : "Dial from the watch to start. Keep the dial screen open. Ending the link runs End call."), ui.below(8));
        Switch recorder = ui.toggle("Use Watch Recorder", "1".equals(m.getProperty(WatchScript.RECORDER)));
        if (!miles) {
            box.addView(recorder);
            box.addView(ui.caption("Requires Watch Recorder. Uses its built-in mute and hang-up controls instead of tap recordings."));
        }
        LinearLayout options = ui.column();
        if (!miles) box.addView(options);
        options.setVisibility(recorder.isChecked() ? View.GONE : View.VISIBLE);
        recorder.setOnCheckedChangeListener((b,on) -> options.setVisibility(on ? View.GONE : View.VISIBLE));
        Switch mic = ui.micSwitch(m);
        options.addView(mic);
        options.addView(ui.caption(MIC_HINT));
        Switch linkVolume = ui.toggle("Link media volume", "1".equals(m.getProperty(WatchScript.LINK_VOLUME)));
        options.addView(linkVolume, ui.below(6));
        options.addView(ui.caption("Each call volume change also moves phone media volume one step. The new level stays after hang-up."));
        Switch block = ui.guardSwitch(m);
        options.addView(block, ui.below(6));
        options.addView(ui.caption(GUARD_HINT));
        options.addView(ui.label("Action recordings", 16, TEXT, true), ui.below(18));
        options.addView(ui.caption("Start call opens the app. Other actions replay taps there. Turn on the watch mic for mute actions. Tap Macros checks for silence without saving audio. Other mic apps may interrupt detection."), ui.below(5));
        List<String> choices = new ArrayList<>();
        choices.add("");
        for (String f : files) choices.add(f.substring(0, f.length() - 4));
        List<String> labels = new ArrayList<>(choices);
        labels.set(0, "No recording");
        Map<Action, Spinner> fields = new EnumMap<>(Action.class);
        for (Action a : Action.values()) {
            Spinner sp = new Spinner(ui);
            sp.setAdapter(new ArrayAdapter<>(ui, android.R.layout.simple_spinner_dropdown_item, labels));
            sp.setContentDescription(a.label);
            sp.setMinimumHeight(ui.dp(48));
            sp.setSelection(Math.max(0, choices.indexOf(WatchScript.recording(m, a))));
            fields.put(a, sp);
            LinearLayout row = ui.line();
            row.addView(ui.label(a.label, 14, TEXT, false), ui.dp(104), -2);
            row.addView(sp, ui.weight(0));
            options.addView(row, ui.below(2));
        }
        options.addView(ui.caption("For a single mute toggle, choose the same recording for Mute and Unmute."), ui.below(6));
        TextView group = ui.button("Save & record group", GREEN, INK);
        options.addView(group, ui.below(14));
        AlertDialog.Builder builder = new AlertDialog.Builder(ui, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(creating ? "New watch script" : existing.replace('_', ' '))
                .setView(ui.form(box)).setPositiveButton("Save", null).setNegativeButton("Cancel", null);
        if (!creating) builder.setNeutralButton("Delete", null);
        AlertDialog dialog = builder.create();
        dialog.show();
        if (!creating) dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
            new AlertDialog.Builder(ui, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Delete script?").setMessage("Your recordings will stay in the library.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (d, w) -> {
                    if (new File(ui.dir(), existing + ".meta").delete()) {
                        dialog.dismiss();
                        ui.refresh();
                    } else Toast.makeText(ui, "Could not delete script", Toast.LENGTH_SHORT).show();
                }).show());
        View.OnClickListener save = v -> {
            String n = creating ? title.getText().toString().trim().replaceAll("[^A-Za-z0-9_-]", "_") : existing;
            if (creating && (n.isEmpty() || Floater.taken(ui, n))) {
                title.setError(n.isEmpty() ? "Enter a script name" : "Name already used");
                title.requestFocus();
                return;
            }
            if (!ui.saveCode(n, num, m, false)) return;
            m.setProperty(WatchScript.KIND, "1");
            m.setProperty(WatchAudio.OPTION, "1");
            m.setProperty(WatchScript.RECORDER, recorder.isChecked() ? "1" : "0");
            m.setProperty(TouchGuard.OPTION, block.isChecked() ? "1" : "0");
            m.setProperty(WatchAudio.MIC, recorder.isChecked() || mic.isChecked() ? "1" : "0");
            m.setProperty(WatchScript.LINK_VOLUME, linkVolume.isChecked() ? "1" : "0");
            for (Action a : Action.values()) {
                int index = fields.get(a).getSelectedItemPosition();
                if (index <= 0 || recorder.isChecked()) m.remove(a.key);
                else m.setProperty(a.key, choices.get(index));
            }
            if (Floater.writeMeta(ui, n, m)) {
                dialog.dismiss();
                ui.refresh();
                if (v == group) group(n);
            }
        };
        group.setOnClickListener(save);
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(save);
    }

    void group(String script) {
        LinearLayout box = ui.column();
        Properties m = Floater.readMeta(ui, script);
        Properties start = Floater.readMeta(ui, WatchScript.recording(m, Action.START));
        ui.appPkg = start.getProperty("pkg");
        ui.appAct = start.getProperty("act");
        ui.appLabel = start.getProperty("label");
        ui.appStay = "1".equals(start.getProperty("stay"));
        ui.appTile = ui.button("", SURFACE, TEXT);
        ui.appTile.setOnClickListener(v -> ui.pickApp());
        ui.fresh = new CheckBox(ui);
        ui.fresh.setText("Restart app for Start call");
        ui.fresh.setTextColor(TEXT);
        ui.fresh.setChecked(!"0".equals(start.getProperty("fresh")));
        ui.showApp();
        box.addView(ui.caption("Open this app once. Choose an action on the floating panel, record taps, then stop and choose the next action. You can move between screens while stopped."));
        box.addView(ui.appTile, ui.below(10));
        box.addView(ui.fresh);
        box.addView(ui.caption("Recording again replaces the link and keeps your earlier recording. The panel records taps only."), ui.below(8));
        new AlertDialog.Builder(ui, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Record group").setView(ui.form(box)).setNegativeButton("Cancel", null)
                .setPositiveButton("Open recorder", (d, w) -> ui.start("group", script)).show();
    }
}
