# CMF Watch Pro 2 — custom watchfaces (no Nothing X app)

See `README.md` for the repo map and the phone-side work (call toggles, Muse Watch, WhatsApp fix, kernel investigation).

Build `.bin` watchfaces ourselves and install them with the **reCMF** app (dev.recmf.debug).
Nothing X and Gadgetbridge are disabled on the phone. Only one app can talk to the watch at a time.

## Working rules (from the user)
- When the user says **save**, commit the current task's changes here, then sync that commit's changes into `cmfwatch/` in `~/redmi_note_9_pro-oneui`, commit there and push `origin/main` to `https://github.com/ihjas-ahammed/redmi_note_9_pro-oneui.git`. The two repositories have separate histories. Fetch first, preserve unrelated edits in both checkouts, check the staged diff for private data and verify the remote commit after pushing.
- The user does the taps on the phone and watch themselves ("just make me do it"). We build and push files.
- Show a preview and wait for the user's OK before building or pushing a final `.bin`.
- Save previews to `~/Downloads/` and to the phone's `/sdcard/Download/`.
- Phone adb: `adb connect 192.168.31.2:5555`. If it's offline, the phone is asleep or off Wi-Fi: tell the user.
- The env is the venv: `venv/bin/python -I` (lz4, pillow, numpy).
- Never publish private data (email, PIN, Wi-Fi passwords).

## Layout
- `tools/cmfface.py spec.json out.bin`: the builder. A spec lists elements: `image` (static or `source` pick), `number`, `hand`; plus `name` and `preview` (a 270×270 thumb).
- `tools/render.py file.bin [out.png]`: validates (Gadgetbridge checks) and renders. Set the shown values with env `SAMPLE='{"hexid":val,...}'`.
- `tools/ui.sh`: adb UI helper (dump | tap "Text" | shot). `tools/elements.py`, `dump.py`, `extract.py`: inspect existing bins.
- `samples/`: official Nothing faces. `community/`: community faces. Both are useful for format reference.
- `fonts/GoogleSansFlex.ttf` (OFL), a variable font with axes ROND, opsz, slnt, wdth, wght.
- `apk/`: gb.apk, gbn.apk, recmf.apk.
- Format reference: `tools/FMC_FORMAT_NOTES.md` (the full FMC notes; the key facts are below).

## .bin format (decoded and verified)
- **Layout:** 36-byte header, then the tree, then the images, then a footer that repeats the header.
- **Header fields:** crc32raw(header[4:36]+tree), `01 00 00 00`, name[15], `0x0a`, bodyLen = filelen − 36, resLen, crc32raw(resources).
- **crc32raw:** polynomial 0xEDB88320, init 0, no final xor.
- **Tree:** `20 len [21 len (86 name64) (28 preview) elements]`.
  - Official faces also carry a **`22` node = AOD screen** next to `21`. Our builder does NOT write it yet.
- **Element:** `kind len (01 len x y w h 00*5 src16 max24 61 count16 off32 size16*count) [extra]`.
- **Element kinds:**
  - 0x30: an image, or an image picked by `idx = value % N`.
  - 0x60: a number made of digit images, drawn left to right at the same y. It can't rotate, has no centring, and has extra `40 flag`.
  - 0x70: a hand.
  - 0x81: an arc. The builder doesn't support it.
- **Images:** LVGL header `cf | w<<10 | h<<21`, datalen, then an LZ4 block. cf4 = RGB565, cf5 = RGB565 + A8. Every list must be contiguous; repeated entries are stored again.

**Sources:**

| Source | ID |
|---|---|
| hour, follows the 12/24h setting | 0x01 |
| hour, forced 24h | 0x07 |
| hour tens / ones, 12h | 0x02 / 0x03 |
| hour tens / ones, 24h | 0x05 / 0x06 |
| minute | 0x0b |
| minute tens / ones | 0x0c / 0x0d |
| hour / minute / second hands | 0x0a / 0x0e / 0x12 |
| AM/PM | 0x13 |
| month | 0x15 |
| day | 0x17 |
| weekday, 0 = Sun | 0x18 |
| steps | 0x19 |
| heart rate | 0x1a |
| SpO2 | 0x1b |
| battery | 0x24 |
| steps % of goal | 0x25 |

**Limits:**
- No tap or interaction support.
- Watch 3 Pro procedural widgets can boot-loop a Pro 2. Don't use them.
- Curved text works only as a pre-rendered pick per value. Steps can't curve.
- Largest face installed so far: 258 KB. FMC tested the Pro 2 up to about 1.955 MB.
- Upload: Gadgetbridge fails with reply 10. reCMF works (it uses cmd 9075, mode 03, newId = max+1).

## Faces
- `faces/dotgrid/`: Dot Grid. **Installed and working** on the watch.
- `faces/azure/`: Azure Stack. `AzureStack.bin` (blue, 210 KB) was pushed. The user never reported whether it installed. `make_assets.py` still has an unrequested hourly-background edit; the user said "no need".
- `faces/stack4/`: **Pastel Stack** (current work), based on the user's photo `reference.png`.
  - `fit.py` fits the digits to the photo and writes `fit.json`: GSF size 166, wght 925, wdth 108, stroke 7, rot −16, plus the palette and offsets.
  - `make_assets.py [--24h]` writes `png/` and `spec.json`. `build.sh [out.bin]` builds, renders the thumb, rebuilds and renders the previews (`PREVIEW_DIR` env sets where they go).
  - **Current design**, after the user's requests:
    - Big staggered pastel digits (12h, leading zero).
    - Top: centred, level row of blue calendar icon + grey weekday (right-aligned) + white date.
    - Left (x ≤ 92, y 177): battery icon that fills with the charge (coral at ≤ 20%) and the value.
    - Right (icons at x 348, values at x 375): pink heart + bpm (row y 162), purple steps + count (row y 192).
    - Bottom: a thin steps-goal arc (track + purple progress, source 0x25).
    - Values are soft white; icons use the digit pastels.
  - `PastelStack.bin` (456 KB) was built and pushed to the phone's Download, along with `PastelStack_preview.png` (3 states + AOD). **No install result reported yet.**
  - `aod_preview.py HHMM out.png [date]` renders the AOD look: outline digits and a dim date, about 5% of pixels lit. **Preview only.**

## Phone soft reboots (2026-12-13)

The last two watchdog restarts followed failures to start Chrome's native-only renderer. The kernel stayed up. On Chrome 158.0.8127.107, the root-owned `/data/local/chrome-command-line` (0644) now contains `_ --javaless-renderers=disable`. No kernel flash was needed. With a page open, check `adb shell 'ps -A | grep com.android.chrome:sandboxed'` for `SandboxedProcessService0`. All ten local JavaScript tests passed across three launches. Long-term stability and persistence after a full reboot remain unverified. See README for logs and rollback.

## Phone performance (24 Dec 2026)

Two kernel bugs found: a lock leaked by reading `/proc/vmallocinfo` (never read it on the current kernel) and a shared task flag that makes memory pressure read about 97%. See [causes, patches and the ROM check tool](phone-fixes/rom-check/README.md). `kernel-src/boot-psi-vmap.img` fixes both. It is **flashed but not booted yet**: the user said no reboot. After the user reboots, run `phone-fixes/rom-check/rom-check.sh`. [`perf.sh`](phone-fixes/perf/perf.sh) on odmfix now also starts `qccsyshal` (GPS assistance), stops `ss_conn_daemon2_service` and mutes the libnav and FeatureUtil logs. The [thermal bridge](phone-fixes/thermal-bridge/README.md) reports skin temperature to Android. Backups: `~/miatoll-backups/odmfix-before-{perf,thermal,freezerec}-*.img`.

**Open: screen freezes** (two, user-reported, one on 23 Dec 20:28 in a video app). Cause unknown. The [recorder](phone-fixes/freeze-recorder/README.md) saves state to `/data/local/freeze` when the power key is held. After the next freeze, read that first.

## Phone-side apps (watch quick replies, dial codes)

Details in `README.md` and `docs/quick-reply-notes.md`. Build each app with its `build.sh`, then `adb install -r`.

- **Patched reCMF** (`recmf-patch/`): `python3 recmf-patch/build.py WORKDIR` (needs baksmali/smali 2.5.2 jars in `WORKDIR/tools`, PATH with `sdk/android-16`). Signed with our own key (`key.p12`, not in git). First install needs a full uninstall, which loses the pairing key: clear data and re-pair. Later updates: `pm install -r`. It syncs quick replies to the watch (0x9073, per-chunk leading `1`, max 10 per set, 100 bytes each), adds the Reply button (payload[1] bit 1), handles the watch's reply (0xA06E, answers 0x906E) and dedupes notifications by key + time + text.
- **Reply files** (in `/data/data/dev.recmf.debug/files/`): `quick_replies.txt` (up to 100 lines = 10 sets of 10), `qr_set` (active set, 0-9), `qr_first` (typed or saved phrase, goes first). reCMF re-sends when any change.
- **Dial codes from the watch** (Call Toggles, `hotspot-bridge/Redirect.java`; the call never dials):
  - `00` = next reply set (wraps).
  - `00` + keypad digits = typed word first in the next set. 1=abcd 2=efg 3=hij 4=klm 5=nop 6=qrs 7=tuv 8=wxy 9=z; n presses = nth letter, `0` ends a letter, `00` inside = space.
  - `000` + code = saved phrase (Tap Macros -> Saved phrases, file `dev.local.macros/files/phrases.txt`) first in the next set.
  - Tap Macros rejects macro codes 1-6 and anything starting with `00`.
- **Confirmation chime** (`Chime.java`): synthesised two-note chime (low note on error), played through the watch over the Bluetooth hands-free (SCO) link while the call is still held, before hang-up. The watch link is only listed during the call; no phone fallback (stays silent). Level is `mix[i] * 4675` (tuned by the user, do not change without asking). The call-stream volume is set to 20% for the chime and restored afterwards. Needs BLUETOOTH_CONNECT granted: `pm grant dev.local.hotspot android.permission.BLUETOOTH_CONNECT`.
- **Dial `1`** (`Music.java`, updated 2026-12-13). Dial from the watch and keep its dial screen open. The helper uses the existing CMF hands-free link and Spotify's local media session. It stops 30 seconds before the shared Telecom deadline (now 24 hours). The phone reads `telecom.user_defined_call_redirection_timeout` before redirection starts. Macros must leave it alone. The helper sends a heartbeat every 5 seconds over loopback ADB with a 20-second idle timeout. The link is lost on cancellation. Avoid trying to reopen it in a loop.
  - One UI mutes existing players during dialing. A PLAYING session can still be silent. Check the active Spotify track and its gain in `dumpsys media.audio_flinger`, plus the SCO output and `logcat -s Hotspot123`. The system-UID helper restores gain only on Spotify's active media player when client volume alone is muted on the CMF route.
  - The watch ended phone-initiated SCO after about 0.5 s, including a self-managed Telecom test that also took focus from Spotify. That test account was unregistered. A 202-second watch test passed both old cutoffs, automatically resumed the next track at 164 seconds, and released SCO on a mid-track Spotify pause. Acoustic output and watch hang-up behavior need user confirmation.
- **Tap Macros** (`tap-macros/`) runs v4.13, installed in place. Macros are on the first tab, quick replies and phrases on Replies, and crown mapping on Watch keys. **Switch to watch audio** (`watchaudio=1` in the macro's metadata) opts a watch-dialled macro into monitoring its app's audio through the final clip. A phone replay with a dial code can also switch via the floating control and a matching watch dial. See `WatchAudio.java`, `Handoff.java` and README. Keep the timeout read in `Root.sh` because this root process cannot access the Settings provider directly. The playback overlay avoids recorded gesture starts. Existing recordings and settings were preserved.
  - v3.1 passed the root preflight up to the missing watch link check, simulated audio idle checks and `tests/PlaybackPositionTest.java`. A read-only check of the old and new recordings confirmed the overlay moves clear of the new recording's first tap. Full watch replay of a new recording with audio is still unverified.
  - Use Macros → + Watch script → Save & record group. The movable panel records one action at a time without leaving the target app. A script is a standalone `.meta` with `script=1`, a dial code and links to existing recordings for start, end, volume up/down and mute/unmute. Only Start opens an app. `watchmic=1` requests the communication route on scripts and audio macros. `linkvolume=1` optionally mirrors call volume changes to media. See README for limits. Host tests in `tap-macros/tests/run.sh` passed. The group recorder, physical tap blocking and live watch controls were tested on the phone. The script test used temporary code 46, now removed.
  - **Miles (35)** sends one voice clip per call on hang-up; see the Miles section below. Leave the original **Trigger Miles (55)** macro unchanged.
  - **Watch Recorder 1.4** (`watch-recorder/`) uses a local self-managed VoIP call. Code 45 records the CMF mic, watch mute pauses, unmute resumes and hang-up saves. Codes 450 through 459 select the newest through tenth newest published clips owned by the app. Tap Macros creates the ten `watchplay=1` metadata files from **Enable playback 450–459**. Confirm assignments before dialing. Unmatched numbers may place a real call. See `docs/watch-recorder-handoff.md` for the stuck watch call screen and automatic Calls profile recovery. Leave the phone's assistant alone.
  - **14 Dec 2026 recording update.** Watch Recorder 1.3, Tap Macros 4.8.2 and Call Toggles 1.1 installed in place. Dial 45 starts the private microphone foreground service in `Recording.java`. The silent notification has pause, resume and save controls. The watch still controls mute and hang-up. The launcher only opens the library. The recorder uses a partial wake lock. Dark lets the screen sleep after handoff. Playback codes still use their activity. Host tests passed, installed APK hashes matched, microphone and notification permissions, code 45 and call redirection role checked. See the Dec 15 results below.
  - **13 Dec 2026 verification.** Installed the signed aapt2 builds in place. Both APK hashes match the phone. The user confirmed 450 and 451 played through the CMF. Both sessions ended by watch hang-up and the Calls profile reconnected. Automatic end-of-file cleanup still needs a full-length watch test. Checked an empty 459 directly on the phone and verified all ten dial entries. Original macros are unchanged. The normal two-minute idle timeout is restored. Replay keeps the screen awake. Experimental tap blocking supports single-finger macros, with Volume Down or Power to abort.
- Not confirmed on the watch yet: the second message after a reply (dedupe fix), and long lists on the watch screen. Backups in `/home/ihjas/miatoll-work/backups/` hold the watch key: delete when no longer needed.
- Find-watch (`am startservice -n dev.recmf.debug/dev.recmf.service.WatchService -a dev.recmf.action.FIND_WATCH`) works but the user dislikes its sound.

## Redmi and Watch Recorder, 15 Dec 2026

- Watch Recorder 1.4 installed in place. Tap a clip to play it. Use **⋮ → Share** for the Android chooser with read access to that clip, or **⋮ → Delete** and confirm permanent removal by filename. The list refreshes and 450–459 follow the newest remaining clips. The installed APK hash matched, all saved clips remained and both permissions were granted. Simulated menu, sharing and confirmed deletion checks passed. No personal clip was shared or deleted during verification.
- Call Toggles 1.2 confirms assigned shortcuts to the phone UID. Samsung Phone remains the default for regular calls. Keep CMF call controls and the recorder notification. The revised filter matched all 14 macro assignments. Two watch dials of 45 at 07:41 passed with the screen off and on. The first wake was the power button. Other shortcut families and ordinary calls passed simulations only.
- After the user confirmed the trial and requested persistence, we backed up odmfix and the APKs, installed the startup service and returned odmfix to read-only. See [startup, backup and rollback](phone-fixes/shortcut-ui/README.md). The current RAM trial stays active until shutdown. Future boots load the checked copy after boot completion. The isolated loader and simulated crash fallback passed. No reboot has been performed. To disable, use root ADB to create `/data/adb/cmf-ui/disabled` before reboot.
- Keep Samsung DressRoom enabled for Wallpaper and style. AOD and stay-awake while charging are off. The [Bluetooth pairing fix](phone-fixes/bt-bonds/README.md) is mounted.
- **16 Dec 2026.** Installed the [Bluetooth stereo fix](phone-fixes/bt-audio/README.md) after seven native crashes on A2DP startup. The Redmi software audio provider initialized and both watch links reconnected. The user confirmed earbuds playback with both watch links connected. An isolated rehearsal reproduced the live hashes and a raw odmfix read verified all nine files. Confirm the next normal boot.

## Screen-off watch dials (Call Toggles 1.3, 16 Dec 2026)

- **Goal.** Keep watch actions dark if the screen was off. Leave brightness mode and level alone.
- **Implementation.** Redirect starts `dev.local.hotspot.Dark <id> <ui|noui>` via loopback adb. After an app wake the helper powers off just the panel so taps, accessibility and WhatsApp work. Code 45 releases the helper after background handoff. Code 35 uses CPU wake locks and keeps the helper watching for the WhatsApp wake after hang-up. A real call writes `.abort`.
- **Exits:** user power press (unexpected sleep) or user wake (reason not 2/6/19; read from `dumpsys power` `mLastWakeUpReason`, since `getLastWakeUp` doesn't exist here) ends it; 2 h limit. Pressing power once or twice always restores the screen.
- **Verified:** panel off keeps Android awake (Settings opened, screencap and `input tap` worked), ~474 mA → ~215–243 mA. Dry runs ui/noui/power-button passed; a real watch dial logged `start … ui`, `panel off`, `released`, `end: done`, on the older version. Both Dec 16 handoff tests kept brightness at 80 in manual mode. Lock screen is disabled on this phone (`locksettings get-disabled` true), so no keyguard after wakes.
- **Caution:** never run panel/screen experiments while the user may be in a watch session (a 21:21 test disrupted one). Check `dumpsys audio` mode and ask first.

## Miles voice clip (35), Tap Macros 4.10, 16 Dec 2026

- **Flow.** Dial 35 from the CMF with the phone unlocked, wait for the **Miles · Recording** notification, speak and hang up. **Discard** cancels without sharing. The private `MilesAudio` foreground service records one clip per call without opening an activity. After hang-up the root helper shares `files/miles/<token>.ogg` to the Miles chat (`MilesShare` activity + non-exported `AudioShare` provider, WhatsApp `ExternalShareAlias` with the `jid` extra), presses OK only on the exact **Share with Miles?** dialog, then returns Home. Miles replies to the audio.
- **Verification.** 4.10 synthetic recording, hang-up, discard and link-loss checks passed. A live send on 4.10 remains untested. Dec 13 live runs at 20:54 and 20:55 logged `Voice clip`, `Confirmed share with Miles`, `Voice note sent, returned Home`.
- **4.9 mute-to-send was removed (user request).** Watch mute = 250 ms of exact zeros, but pauses in speech also gave zeros, so one session (21:22) sent clips 1-4 within 11 s ("loop"). Don't reuse the zero rule for splitting speech. 4.8.1 has versionCode 15 so it installs over 4.9. Note: a panel-off test at 21:21 also ran during a user session and may have disrupted it.
- **Dead ends (don't retry).** WhatsApp's own recorder: "Can't record voice messages during a phone call" during the dial-35 session and via Muse Watch's voice-button mic route. Root `am start` share fails: WhatsApp has no access to a MediaStore URI granted by root; the share must come from the owning app.
- **Typed dictation** (4.7) is still available with `milestext=1` in the private `Miles_Dictation.meta`. Its last live test stopped before Send, cause unknown. Keep the meta and any audio out of git.

## Next steps (pending)
1. Hear back how Pastel Stack installs or looks on the watch, and adjust.
2. If the user wants the AOD: add `22` (AOD screen) support to `tools/cmfface.py`. Copy the structure from the official samples' `22` nodes and validate before pushing. The AOD's assets come from the `aod_preview.py` logic.
3. Optional: a 24h build (`ARGS=--24h build.sh`). The user only asked about it, so it hasn't been built.

## Firmware research — paused at the user's request

Resume only when the user asks. All work so far used a downloaded stock image. Nothing was flashed to the watch. Its installed version and a reliable recovery method remain unverified.

### Local files

- `firmware/JX402_V1.0.0.73.bin` is the Watch Pro 2 stock image from [FMC Watch Utils](https://github.com/fmctools/cmf-watch-utils). Board `jx402_01_3089c`. SHA-256 matched the Git LFS pointer and both AOTA containers passed CRC checks.
- `firmware/utils/` contains the toolkit. Its firmware binaries may be Git LFS pointers. Use the image above. Outer partitions are in `firmware/extracted/`. Inner TEMP entries were already uncompressed, so we read them with `Image.stored()` and verified both against the XML checksums. See `firmware/TEMP/raw/app.bin`, `sdfs.bin` and `firmware/inventory.txt`.
- `firmware/files/` contains extracted filesystems. Look under `res/` for `bt_watch.res` (graphics), `bt_watch.sty` (layouts) and `bt_watch.eng` (English strings), `sdfs_k/` for logos and sounds, `fonts/` for fonts and watchfaces, and `res_e/` for animations.
- Open `firmware/graphics/index.html` for 2,192 interface graphics and 3 logo images. All exported PNGs passed pixel comparisons. Open `firmware/layouts.html` to search 181 scenes by text or picture ID. `firmware/layouts.csv` maps nodes to resources. Scenes can include alternate states. Raw coordinates do not necessarily reflect runtime placement.
- Regenerate from the project root with `venv/bin/python -I firmware/export_graphics.py` and `venv/bin/python -I firmware/layouts.py`.

### Browser emulator

- [Local emulator](http://127.0.0.1:18765/emulator/watch-pro-2/) uses the cached stock files in `firmware/preview/site/`. Check `systemctl --user is-active cmf-watch-preview`. If the transient service has stopped, run `venv/bin/python -I firmware/preview/serve.py` from the project root and keep it running.
- [Hosted emulator](https://cmf.arnv.dev/emulator/watch-pro-2/) reached the CMF boot logo after the 90-second warning. Local startup reached firmware execution with external requests blocked. Its app.bin matched the extracted executable. Full menu navigation, modified firmware and hardware recovery remain untested. Local files speed up loading, but CPU emulation still runs in WebAssembly.

### Ideas for later

- A proposed Nothing OS-inspired theme would use black backgrounds, white dot-matrix headings, red accents, circular icons and Google Sans body text. The user has not chosen a theme. Other candidates include quick settings, charging graphics, boot logos, sounds, fonts, labels and built-in watchfaces.
- First confirm the stock emulator reaches the menus. Then trace one visible icon to its scene and picture ID, verify a byte-identical unmodified resource round trip, and test one replacement on a copy in the emulator. Keep the original image intact.
- Layout changes need testing. New apps, replies, gestures, widgets and data sources are speculative and may require executable changes. No physical firmware update is authorized. Establish recovery options and get explicit approval before any device flashing.

## Idle crown and keys (2026-12-21)

- User chose **keys only**, no call, no factory mode, no audio changes. Keep dial shortcuts intact. Goal is configurable phone mappings while normal watch actions still work. See [offline findings](tools/idle_watch/README.md) and decoder. JX402 1.0.0.73 image, installed watch version unknown. The firmware's normal input log can run over BLE without a call or AP mode. Use the existing authenticated reCMF connection only. No independent BLE client.
- Emulated CW/CCW 0x1e/1f, probable short release 0x04000001. Other key phases and actual hardware delivery unverified. 13 of 24 synthetic events flushed before stop. Expect batching and possible latency, wake lock and battery cost. Discard unrelated diagnostic records, never save raw logs. Verify timing with actions off first.
- Audio research paused. No factory tests on hardware. SETAPMODE may stop BLE advertising and stays enabled after a simulated audio disconnect. Off requested advertising restart in emulation. No published recovery guarantee found. Do not enable it for keys. No firmware flash.
- Installed Tap Macros **4.13** (20) and patched reCMF **0.2.453** (453) via in-place updates with matching signatures. APKs at `tap-macros/TapMacros.apk` and `out/idle/apk/patched/recmf-qr.apk`. Previous APKs under ignored `out/idle/*.before.apk`. reCMF authenticated again, its CROWN receiver registered, Android mode normal. No uninstall, clearing data or re-pairing.
- **Tap Macros → Watch keys → Test keys** (2 min, no actions). Turn several steps each way, click, check count/last code. Stop before mapping. Run lasts up to 15 min, with a Stop notification. Persistent mappings support recorded macros, app launches, scrolling and Android keys. Extra codes appear when learned. Local watch actions still apply. Phone ignores locked/asleep input, busy actions and rapid bursts. A macro already started has its own Stop pill.
- Implementation in `recmf-patch/java/qr/CrownLink.java` plus `build.py` hooks, shared `tools/idle_watch/CrownDecoder.java`, `tap-macros/{KeyPanel,WatchKeys,KeyCommand}.java`. Control via sender-identified broadcast and private Messenger with reCMF UID check. Only while opted in, queue log CCCD and 0x20 start, 0x21 stop, then unsubscribe. No second GATT, no raw logs saved. Hardware events, delays and battery impact still need the user's physical test.
- Passed `PYTHONPATH=out/idle/lib venv/bin/python tools/idle_watch/check.py`, `bash tap-macros/tests/run.sh` and all 128 installed relay checks from `bash recmf-patch/tests/run.sh`. Build reCMF using `PATH="$PWD/../sdk/android-16:$PATH" python3 recmf-patch/build.py "$PWD/out/idle/apk"` (tools symlink to out/relay/tools). No change to the existing dial workflows.
- Verified both installed APK hashes against builds. A separate phone process loaded both installed APKs and checked diagnostic vs normal characteristic routing, the Kotlin queue method and operation constructors, Tap Macros activity/service construction and a media-key command without executing it. This was an isolated check. Next step is the physical Test keys session.
