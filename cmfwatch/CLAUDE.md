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
| set by the phone (weather, sun times, goals) | see [below](#watchface-limits-and-live-data-from-the-phone-firmware-10073-27-dec-2026) |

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

**Installing:** `adb install --no-incremental -r`; with the `.idsig` beside the APK, adb otherwise installs incrementally.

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

## Watchface limits and live data from the phone (firmware 1.0.0.73, 27 Dec 2026)

Read from the disassembled `app.bin` with [tools/firmware/appdis.py](tools/firmware/appdis.py). The watch reports the same version, **1.0.0.73**. Temperature, weather type, UV, AQI and the comparisons below are in use on the watch (see [Dial](#letter-dial-no-code-now-27-dec-2026)); the rest is not tried unless noted.

**How many faces:** 7 at most = 6 faces + 1 photo album face (id -1). Adding is refused when the list holds more than 6 entries, or already 6 that are not the album (`FUN_100de10c`, `FUN_100dcfa8`). Built-in faces (ids 273-277, 280) share those 6 places. The last face can't be deleted. A full watch takes the whole upload and refuses at the end with `0x0A` (seen on 31 Dec with 6 faces and no album).

**What a face can draw:** digits and pre-made pictures only, no text. The source value drives:
- a picture list: `index = value % count`, **count is one byte, so 255 at most** (`0x101b7810`). Negative values are made positive first.
- a number: decimal digits with one shared 10-picture set.
- meta byte 10 (flags, `0x100daafc`): `flags & 7` compares the value with the signed 24-bit number in meta 11-13 and hides the widget unless it holds: **0 always, 1 ==, 2 !=, 3 >, 4 <, 5 >=, 6 <=** (checked by running `0x101b765a`; 4 and 5 are easy to swap), 7 picks decimal digit n, bit 3 means a constant. Tag `0x02` is a list of such conditions, all of which must hold: count, then 5 bytes each (source, op, number). In a spec: `"when": [[source, op, number], ...]`. No other arithmetic.
- a hand: angle = value in tenths of a degree, 1 picture (or 15). AQI is cut to 99 for a hand and to 999 for a picture list; temperatures are not cut, so °F reaches 31 degrees.

**How often a face redraws:** once a second, unless one of its sources asks for more; the fastest one counts for the whole face. Sources that only do that: `0x81` 20 ms, `0x3d` 50 ms, `0x47` 100 ms, `0x3e` 200 ms, `0x3f` 500 ms. Put a 2x2 dot on `0x3d`. Pictures that did not change are not drawn again.

**Memory:** pictures and screen buffers share 6.8 MB. A picture is unpacked when it becomes visible and dropped when hidden, unless another visible widget uses the same one. Element x is rounded down to even.

**What froze the watch (27 Dec, 21:02):** the first dial that really turned: 462x462 pictures turned as hands, looked at every 20 ms, three loaded, 37 weather messages a second. Which of these did it is unknown. Don't go back to that. After the crash that face was gone from the watch's list. Published faces have up to 161 elements.

**Sources the phone can set.** Getter table at `0x101F371C`, ids 0x00-0x8d. Phone commands are in reCMF's `CmfCommand`.

| Id | Shows | Phone sends | Range |
|---|---|---|---|
| 0x30 | weather type (**not** battery) | weather, today | 0-255, unchecked |
| 0x36 / 0x37 | temperature now, °C / °F | weather, today | byte - 100, so -100..155 |
| 0x5f / 0x60 / 0x61 | now / high / low in the chosen unit | weather, today | same |
| 0x5e | 1 when the unit is °F | unit setting | 0-1 |
| 0x84 / 0x85 | sunrise hour / minute, always 24 h | first of 7 sunrise times | 0-23 / 0-59 |
| 0x86 / 0x87 | sunset hour / minute | same | 0-23 / 0-59 |
| 0x82 / 0x83 | % of the day / night gone | from the above | 0-100 |
| 0x6b | exercise goal, minutes | goals | **30-90** |
| 0x6e | goal in hours | goals | **6-12** |
| 0x25 / 0x26 / 0x27 / 0x49 / 0x6c / 0x6f | goal reached in % | goals | 0-100, depends on activity |

- Weather is one message (`WEATHER_SET_1`): today + 6 days of (type, now, high, low, humidity, AQI u16, UV, wind), 24 hours of (temperature, type), 32 bytes place name, 7 sunrise/sunset times. The watch does not check these. Temperatures read as "no data" while the place name is empty.
- **Goals are checked** (`0x100ce544`) and the whole message is refused outside: steps 2000-30000, distance 1000-99000 m, calories 100-5000, exercise 30-90, stand 6-16, hours 6-12.
- **Weather is only kept in RAM**, so sending it often does not wear the flash. The message is 199 bytes, one Bluetooth packet, and the watch does not answer it.
- UV is `0x8a` (0-255) and AQI `0x8b` (16 bit). Both read 0 while the weather type is 0.
- Not available to faces: humidity, wind, notifications, music, connection state, any text.
- Steps, heart rate, SpO2, sleep and battery come from the watch.

**Sending words through numbers** (costs the real weather, sun times or goals):
- Sunrise + sunset + both goals: 24 x 60 x 24 x 60 x 61 x 7, about 885 million combinations = **6 letters** (A-Z and space) at most, 5 comfortably. As words: 6 slots with 24, 60, 24, 60, 61 and 7 choices.
- With the 3 temperatures and the weather type too: 12 letters at most, about 9 comfortably, or 4 more word slots (156 usable values per temperature, 255 for the type).
- **Best for sentences:** up to 255 finished sentences as pictures, chosen by the weather type alone. Sun times and goals stay real.
- For free text use a notification (below).
- Unknown: whether goals are written to flash each time.

**Installing without tapping (root):** reCMF's `WatchService` takes `-a dev.recmf.action.INSTALL_WATCHFACE --es dev.recmf.extra.WATCHFACE_URI file:///data/data/dev.recmf.debug/cache/X.bin --ei dev.recmf.extra.WATCHFACE_REPLACES INDEX` and `-a dev.recmf.action.SET_WATCHFACE --ei dev.recmf.extra.WATCHFACE_INDEX N` (both count from 0). About 3.4 KB/s.
- **Read the list first, every time.** An index can mean another face than a minute ago. That is how the built-in face 274 was overwritten.
- **Prefer adding.** The watch adds a face when the id to replace is 0. `am start-foreground-service -n dev.local.macros/.FaceAdd --es file PATH` does that and refuses without a free place; without `file` it logs the list (`logcat FaceAdd:W`).
- Check a new face first with [tools/firmware/runface.py](tools/firmware/runface.py): it runs the watch's own weather and face code on the file (needs unicorn and the real `app.bin`, not the git-lfs pointer). Its checks are written for the Dial face; the user does not want the slow browser emulator.

## Watch notification popup (firmware 1.0.0.73)

- `message_msgbox` (`FUN_1006a7a0`): the message sits in a **394 x 138 px** box, font sans32, line height 43. **Three lines show and the rest is cut off with no sign.** The title is one line.
- reCMF passes at most 64 bytes of title and 128 bytes of text, so the box is the real limit: about 60 letters.
- `tap-macros/Lines.java` measures text with the font's own widths (`res/raw/watchfont.bin`, made by [tools/firmware/watchfont.py](tools/firmware/watchfont.py)) for a 340 px box and lets the watch break the lines. **Don't send line breaks:** lines broken on the phone came out misaligned, and the user asked for whole cards instead of line-by-line scrolling.

## Crown modes: 66, 33, 44 (Tap Macros 7.2, Call Toggles 2.4, 27 Dec 2026)

User guide: the **Codes** tab in Tap Macros (`Guide.java`). Keep it short and in step with any change.

- `WatchKeys` holds one `WatchMode`: `ScrollMode` (66, screen reading in `ScreenCursor`, WhatsApp layout in `WhatsApp`), `ReplyMode` (33), `BooksMode` (44, `BookPage` reads Play Books), `MilesMode` (11) or `LetterMode` (no code now, [below](#letter-dial-no-code-now-27-dec-2026)). A mode is a `.meta` with `number` and `cursor`, `reply`, `books` or `letter` = 1. Root helpers talk over `HelperLink`. Only one UiAutomation can exist at a time.
- **Crown codes:** press 0x20000001, click release 0x04000001, long press 0x10000001 (about 0.5 s), hold 0x00200001 (2 s), long release 0x02000001, turn 30 / 31. In a quick series the second release comes late and the third is often lost, so clicks 2 and 3 count on press (`Crown`). One flick of the crown can send two turns 0.25 s apart.
- **What the user wants:** hold = back or exit, hold again within 5 s = back on without dialling, double click = Back or delete, triple = cancel typing. Exiting 66 always goes Home. Letters likeliest first (never A-Z), then numbers, then symbols, space one turn back.
- **While a mode is on** (`Panel`, root): touch is blocked (EVIOCGRAB on `fts_ts`), auto-rotate is off, and a screen that was off stays black. The power button or a ringing call ends the mode and gives everything back. Never remove that failsafe. Code 9 does not block touch; the user was asked and hasn't answered.
- **Lock screen:** the user's lock widget set to OFF means the phone unlocks itself when the screen turns on (`UnlockService`). Never tell the user to unlock. **Only a tap on the widget may turn it off** (user's rule): nothing in the code does so or forgets the password. It waits for the password box, retries when the typing did not arrive (it goes nowhere under Samsung's accidental touch screen, `UnintentionalLcdOn`), and after 2 passwords that Android itself counted as wrong it only pauses until the next manual unlock. After a restart the first unlock is by hand.
- **Black without a flash:** Android lights the backlight about 0.7 s before a helper can cut the panel's power. Hold `/sys/class/backlight/panel0-backlight/bl_power` at 4 from before the wake; Android sets it back to 0 on every display enable, so keep writing it. A normal off/on always restores the light.
- **Launching a helper through loopback adb** needs `& sleep 0.4` at the end. Without it the helper can die with the shell before `setsid` runs. This was the cause of "Phone is locked" and of dials lighting the screen.
- **Play Books:** `books.db` (copied, read, deleted) lists the books. The words of the open page are in the text view `left_page` (and `right_page`), pages turn with the scroll actions of `book_view`. Checked over 8 pages against the book's own text: nothing missing. Scanned books have no words.
- **Recording in 66** makes no call. In a WhatsApp chat, Record waits for the watch's **Assistant** button if its microphone is not open yet ([Watch as speaker and microphone](#watch-as-speaker-and-microphone-in-66-tap-macros-75-muse-watch-20-27-dec-2026)). `VoiceNote` records, click mutes, hold sends, 3 clicks throw away. The clip is shared to the chat's address from Android's shortcut file (`WhatsApp.SHORTCUTS`; dumpsys hides the ids), which holds only about 26 chats, and only a question naming exactly that chat is confirmed. In other apps click looks for pause and hold for stop; if there is none, the crown moves through the buttons. **Not tried by the user yet.** WhatsApp's own recorder refuses during calls and while the watch's microphone is open.
- **Test hooks (root):** `am start-foreground-service -n dev.local.macros/.WatchKeys -a cursor|reply|books|letter`, `-a key --ei code N`, `-a stop`. `BookPage test next,prev` prints lengths and timings only. Don't run them, and don't install, while the user is in a mode: check `dumpsys activity services dev.local.macros/.WatchKeys` for a ServiceRecord and stop there if there is one.
- **Quick codes:** `Fast.java` ends the call in about 40 ms and then runs the macro. Presenter moved from 9 to 8; 9 toggles the crown shortcuts.
- **Call Toggles is built from smali** (`hotspot-bridge/app/build.sh`), because the 1.7 on the phone was newer than the Java here. `Fast.java` is compiled in; change the other classes in both places.
- **[dial-gate](phone-fixes/dial-gate/) is active** since the reboot of 27 Dec: a shortcut code never becomes a call ("Shortcut without a call" under the log tag `CmfDial`). Call Toggles keeps its own list of such codes and only the Bluetooth app may ask it. A code that is not on the list yet goes out as a real call once, about 2 s, which the user heard as a music stutter. So `Floater.writeMeta` runs `Root codes` after every changed code. When writing `.meta` files by hand over adb, run it too.

## Numbers dialled on the watch: check each one without a call (user's rules, 31 Dec 2026)

He dialled 663 while it was only announced, and it rang as a real call.

- **Before telling him about a code, check it without calling:** the code must be in `files/macros` on the phone, `Root codes` must have run, and the check below must say `taken=true`. A code that is only planned must be called planned, with "do not dial it yet".
- **On this phone a number under 10 digits is never a real call, except emergency numbers.** Since Call Toggles 3.1 an unknown short number from the watch shows "is not a code" and calls nobody (`Fast.unknown`; it reads the list of codes anew first, and also ends the call if the answer came too late). Emergency numbers and India's help lines (`EMERGENCY`, `HELP`) always go through. The phone's own dialler is not touched.
- **The check:** `bash hotspot-bridge/check/check.sh 663 664 100 9876543210` asks Call Toggles what it would do, as the Bluetooth app's uid, and never dials or runs anything. `taken=true` means no call. The provider answers nobody else; never loosen that. Never test by dialling.
- Checked on 31 Dec with 29 numbers, 70 to 240 ms each (the Bluetooth app waits 900).
- Check at least: every new code true; an unused short number true; 100, 101, 102, 108, 112 false; a 10-digit number false; 1, 8 and 35 false (they need their call).

## From reCMF to Miles (started 1 Jan 2027, not finished)

The user moves the watch from the patched reCMF to their own app Miles (`ai.meta.miles`, private repo `miles`: `docs/miles-watch-switch.md`, `docs/miles-api.md` "Watch"). **Only one of them may hold the watch.** Where this file says reCMF, WatchLink or `am attach-agent`, Miles does it once the switch is done.
- **Backup:** `/data/recmf-backup-20270101` on the phone, root only (APKs, all data, `SUMMARY.txt`, checksums). It holds the watch's key and health data: never in git. Kept until the user says to delete it.
- **State:** since 1 Jan 2027 reCMF is off (`pm disable-user`) and Miles holds the watch. Replies, settings and sports are put back, and the three apps below are installed. Tap Macros and Call Toggles are both allowed in Miles.
- **Test list (passed):** reconnect after a Miles update (the user saw it); keypad face shown and put back, photo face replaced three times (log). **Open:** notification, reply, `00`, saved phrase, music, volume, call, dialling, `11`, `661`, `663`, crown, letter dial, adding a face in Miles, weather, alarm, find, out of range, restart, sync and Health, the night, battery use. Miles is not in the battery exceptions (reCMF was): ask the user.
- **Apps for Miles:** Tap Macros 8.5 or later, Call Toggles 3.3, Muse Watch 2.1. The versions before (8.4, 3.2, 2.0) only work with reCMF, so install both sides together.
- **How:** `MilesApi.watch` for faces and replies, `watchKeys` in `WatchKeys`, `watchDial` in `Dial` (the gliding that was in `WatchLink`). Tap Macros asks for access under Keys > Connect Miles; Call Toggles has no screen: `am start -n dev.local.hotspot/.Allow` as root.
- `WatchLink`, `LinkClient`, `native/` and `recmf-patch/` are no longer built and go when reCMF is removed, which needs the user's yes.
- **Back:** `miles watch off`, `pm enable dev.recmf.debug`, the three old APKs from the backup (`pm install -r -d`), notification access for reCMF.
- Faces before the switch: 274, 418 (keypad), 408, 419 (on screen), 396, 416 (photo). The photo face gets a new id with every photo.

## Ask before the speaker (Tap Macros 8.7, 2 Jan 2027)

Asked for: "whenever I play music in Spotify without headphone or a bluetooth headset, give me a confirmation". `MusicBridge` pauses Spotify when it starts on the phone speaker; `SpeakerAsk` shows a card (notification with "Play" when locked or dark; local only, so not on the watch). Rule in `SpeakerCheck` (`tests/SpeakerTest`): headphones or a Bluetooth speaker never ask; a pause up to 2 minutes does not ask again. No question during a call (so not for 661/dial 1), at volume 0, for Spotify Connect elsewhere, or when it was playing already as the service started. Switch: Keys tab, "Ask before the speaker". Installed 2 Jan 08:05; **not yet tried with real playback**.

## Water reminders: 664 (Tap Macros 8.8, 2 Jan 2027)

Asked for by the user: at 8, 10, 12, 14, 16, 18, 20 and 22 h a message on the watch on which the crown sets the glasses, and a long press saves them in Miles ("so we can be accurate and I can answer from the watch"). Not like the plain reminders of Arcane or of the watch itself; the watch's own one (`drink`) is off and stays off.

- `WaterAlarm` sets one exact alarm at a time, and again after a restart (after the first unlock), an update or a changed clock. `Water` holds the times and the card's words, without Android (`tests/WaterTest`). `WaterMode` is the crown mode.
- It starts at 1 glass, 0 to 12. Hold = `health water +N` through the Miles API, once per reminder. Miles then checks the step of the linked daily task by itself (Miles 2127010108; Health > water row) and the card names it. 2 clicks leave without saving. Without an answer the card says to look first, so nothing is added twice.
- **The crown belongs to the reminder for 2 minutes, then 45 s after each key**, and then goes back to the watch without a word: the user does not want notifications while in the watch's menus. Too late: dial 664.
- **Nobody answers** (not saved, not left with 2 clicks; 2 Jan 2027, asked for by the user): the card comes again 5 minutes after the one before, up to 5 times (`Water.repeat`). Not when glasses were added in Miles or with 664 meanwhile. The count travels in the alarm's own extras.
- During a call, a macro, another mode, or with the watch away, it comes again after 10 minutes. It does not buzz the phone.
- **Checked on the phone (1 Jan, 23:05), keys by test hook:** start from the alarm's receiver, the card and both turns confirmed by the watch (`miles watch log`), hold saved the glasses and checked the step, `664` taken, next exact alarm 08:00. Not yet: a real reminder on time, and the crown in the user's hand.
- In 8.6 the card never showed the total or the checked step: the values of a Miles answer are in `Result.object()` (its `data`), not in `json()`.
- Switch: Keys tab, "Water reminders". Test hook (root): `-a water`, then `-a key --ei code 30` and `268435457` (hold). It writes real glasses: take them back with `miles health water -N`.

## Claude: 663 (Tap Macros 8.3, 31 Dec 2026)

`cursor=claude`; `Claude.java` tidies the app's pages for the crown, `ScreenCursor` does the steps, `ScrollMode` the cards. Asked for by the user: sessions first, then latest output, whether it runs, write and send, attach files.

- **Sessions:** from wherever the app was left, by its own Code tab and Go back. `https://claude.ai/code` opens "New session", so it is not used. A row's description holds the state ("Working, 2 minutes ago").
- **In a session:** Latest output, state, Write a message, Attach files. The app is Compose with no element ids, so everything goes by descriptions: `Add files and more`, `Stop responding` (only while it runs), `Go back`, `Search sessions`, `Send`. After an app update look at these first.
- **Latest output** is Claude's newest words without a break: up to the last thing it did or your last message, scrolling up as far as needed (`Claude.talk`, `join`, `latest`). While it works that is its latest remark, afterwards the answer. Floating pills come last in the tree and must be left out, or pages read upwards do not join (checked over 6 pages). Read three lines a card with `Pages`; hold or a double click goes back.
- **Attach** opens Android's picker at Recents. `1` or "Go to sdcard" goes to `/sdcard`, which the picker lists under the phone's name (Nothing); a real card wins if one is in (none is on 31 Dec). Press its rows with the accessibility click: a mouse click only marks them.
- **`1`:** sessions: search; session: message box; picker: sdcard.
- **Test (root):** `ScreenCursor claudetest "SESSION NAME"` goes through all of it, types one word and clears it, sends and attaches nothing, prints lengths only. `ScreenCursor tree 40` prints the page in front without touching it.
- **Not tried yet:** a file really chosen, a message really sent, the user on the watch.

## WhatsApp: 662, 6621 and 1 (Tap Macros 8.0, Call Toggles 3.0, 31 Dec 2026)

Asked for by the user, because the search and the message box can be many turns away.

- `662` starts 66 in WhatsApp's chats, `6621` in its search (`cursor=whatsapp|search` in the `.meta`, `ScrollMode.go`). Another 662 exits, another 6621 searches again.
- **Dialling `1`** (`ScreenCursor.one`): in the chats the search; in a chat the message box; right after a click on a message its long-press actions, Forward and Share first; 1 again there: write instead. In other apps the first text box. With a text box open 1 is still a full stop.
- **Actions** come from `action_mode_bar`. WhatsApp has no Share for plain text, so "Share to an app" presses its Copy and `TextShare` offers what was just copied (this replaces the clipboard); the crown starts on Claude. Messages from Meta AI have no Forward in that bar, his own and other people's do.
- **Forward:** a click on a name chooses it, and Send comes first in the list. The `send` button on the search page asks Meta AI: never list it.
- **Route of the 1:** `KeypadLink` writes state 3 while `WatchMode.one()` is true, and only then does `Fast.word` keep 1 from being Music.
- **Taps are `input mouse tap`:** a finger tap injected while the phone is covered (pocket, face down) brings up Samsung's accidental touch screen (`UnintentionalLcdOn`), which takes the focus and stays. Checked on the phone: finger yes, mouse no.
- **Back to the top:** the Chats tab pressed again. A fresh start of WhatsApp goes on loading for a moment and closes a search opened too early.
- Test (root): `app_process /system/bin dev.local.macros.ScreenCursor onetest "Meta AI"` with `CLASSPATH` set to the app. It takes the screen for 40 s, opens only that chat (no read receipts for people), chooses only himself or the AI in Forward, and never sends.
- **Checked with it on 31 Dec, WhatsApp 2.26.49:** search from far down, message box, actions, Forward up to Send, the share list with Claude; and 662, 1 and 662 through the real service and Call Toggles. **Not yet:** dialled on the watch by the user, a message really forwarded, or one shared into Claude.

## Dial keyboard (Tap Macros 8.1, Call Toggles 2.9, 31 Dec 2026, experimental, on by default)

The user finds letters by crown slow and asked to type with the watch's dial pad, "same design as mobile keypad: 2 a, 22 b, 222 c" (not one press per letter, tried in 7.8 and rejected). A word is dialled as a call: 0 space, * delete, # send, 1 symbols; the crown stays for moving around. **Typing from the watch reached a text box on 31 Dec (7.8). 7.9 is installed, its use on the watch is not confirmed yet.**

- `Keypad.read` turns a dial into texts, best first. A dial has no pauses, so 66666 is no or on: `Words.keypad` ranks the listed words with exactly those presses (the user's own, Gboard's, the list), a single letter's presses are always that letter, then come spellings by letter pairs. The last one is the number itself. Since 8.1 **only a 0 makes a space** (user's rule, 31 Dec); a second dial joins the first, so a word can be dialled in parts. Since 8.4 **`##` starts a number and does not send** (user's request: `##123` is 123); another `##` goes back to letters, a single `#` at the end sends (`Keypad.sends`: an odd number of them). **Boxes that take only numbers** (`ScreenCursor.numbers`: the box's input type, or the open keyboard's) and amounts in 11 take the digits as they are (`Keypad.number`, asked for by the user). **`100`, `101`, `102`, `108`, `112` alone still ring the emergency services there**, and 100 is a likely amount: an empty number box therefore says "For 100 dial ##100" (`Keypad.CARE`); keep that. A dial from the watch with `##` in it is never a call, at any length (`Fast.word`). A dial starting `01` (0100) is still a number first; other dials with 0 first are a space and words, with the number one turn back.
- `Speller` does both keyboards. With `Speller.keypad` set, `dial` adds text, `turn` only picks another word for 12 s after a dial, and `click` does nothing, because the user presses the crown to reach the dial pad.
- **The card shows only the text typed so far** (user's rule: no instructions there), with where it goes as title.
- **Keypad face** ([faces/keypad](faces/keypad/), 4.5 KB; user's rules: as small as possible, padding, no * 0 #, installed once and then only switched to): `KeypadFace` shows it while `WatchMode.writing()`, and the face from before comes back when the text is sent or the box closes, in about 1 s. A face chosen by hand meanwhile is left alone. It took the place of the 2nd face (the user's choice); a 7th was tried and refused with code 10. Its id is in the `keypadFace` preferences. After a watch restart it is gone, and the next typing adds it again if one of the 6 places is free.
- Test (root): `FaceAdd --es show on|off`. Put it on by hand: `FaceAdd --es file PATH --ei over ID --ez keypad true` (read the list first).
- **Route:** `KeypadLink` writes `files/keypad` (1 open or 2 closed, its process, when it closed). `Fast.word` reads it as root for every dial from the watch, about 0.1 s, and hands the word over with `WatchKeys -a dial --es digits`. For a minute after the box closed a late word is dropped with a card instead of being called: under 10 digits, or longer with keys pressed repeatedly (`pressed`). A dial of only `*` and `#` is never called. While a box is open, 66 and the other codes are letters.
- **Do not go through Call Toggles' provider:** it needs READ_PRIVILEGED_PHONE_STATE, which Tap Macros cannot have. Version 7.7 tried; the prompt showed, the link never connected and the user's first words went out as real calls. A test as root skips that permission, so test with the real app: `-a link` (root) acts as if a box had just closed. Text boxes get the crown's letters unless root and Call Toggles are there.
- **Without a call:** DialGate in the patched Bluetooth app let only 1 to 8 plain digits through, so `**` started as a call for about a second. The pattern is now `[0-9*#]{1,40}`. **Installed on 31 Dec, but it loads only when the Bluetooth app starts anew: the user restarts by himself, do not do it for him.** Check: `CmfDial` logs "Shortcut without a call" for a dial with `*`. Until then `Fast.handle` still ends such a call at once. The old files are in `/data/adb/backup-20261231` on the phone.
- **Replacing `cmf-presenter.sh`:** its running copy keeps the deleted file open, and `/vendor/odm` then cannot go back to read-only ("busy"). `stop cmf-presenter`, unmount the old APK in zygote64's mount namespace, remount read-only, `start cmf-presenter`. The running Bluetooth is not touched.
- **Emergency numbers are never taken**, on purpose (`Fast.EMERGENCY`; until Call Toggles 3.1 an open text box did take 100, 101, 102 and 108). 100, 101, 102, 108, 112 dialled as text would be real calls, so numbers are typed with 0 in front (0100), and amounts in 11 stay with the crown. The phone itself knows only 112 and 911 as such; no 2-9 word is one.
- Switch: Keys tab, **Type by dialling** (`typing` preferences, `keypad`).

## Photo on the watch: dial 77 (Tap Macros 7.2, 27 Dec 2026)

The user's codes: `77` or `771` the newest gallery picture, `772` to `779` the ones before it, one more digit zooms in at that place of the dial pad (`2 4 5 6 8`: `7715` is the middle of the newest), `770` removes it. Wanted: at most 10 seconds, always the same (6th) place, other faces untouched, no crash. Defined once in `KeyPanel.dialCodes()`.

- **How:** `PhotoFace` finds the picture, cuts it from the full-size original, `PhotoBin` builds a face of one full-screen picture and its preview, `WatchLink.quickly` uploads it. About 17 KB, 6 to 9 seconds. The same picture and part again only switches to the face.
- **No JPEG.** The watch has JPEG faces, but restarted within about 20 s of showing ours, twice (once replaced, once only added). Cause unknown. The same photo as RGB565 in LZ4 has been stable. `PhotoPack` makes that small: every second line repeats, near enough pixels are copied from close by, the corners outside the round screen cost nothing.
- **Sorting:** `QUERY_ARG_SORT_DIRECTION` turns only the last of several columns around, which gave the *oldest* picture. The order is now written out.
- **Speed:** 3 to 4 KB a second. The link starts slow, so it is set to high priority during the upload. No music stutter in the log.
- **Deleting** (message 0x9075, `[1][id][0][0]`) is only taken right after the message that starts a transfer (0x8052, `[a5]`); alone it answers 10. It runs the same routine as deleting on the watch.
- **The watch keeps its face list only in RAM.** After a watch restart the old list is back: ours are gone, and built-in 274 returned. Always read the list first. New ids are the highest + 1, so after a restart a face the user installs himself can get the id stored for the photo, and 77 or 770 would then hit it. Not solved.
- **Checked:** 77, 772, the middle zoom of the two newest and 770 on the watch, started from the phone. **Open:** dialling them on the watch itself, the other zoom places.

## Watch as speaker and microphone in 66 (Tap Macros 7.5, Muse Watch 2.0, 27 Dec 2026)

**User's rule: earbuds > watch > phone, for sound and microphone.** With earbuds nothing is asked and Assistant is not needed. Without them sound and recordings in 66 and 661 go to the watch, never out loud from the phone. The microphone is only used when something records.

- **Earbuds:** `Speaker.needMic` opens their microphone with `setCommunicationDevice` in about 0.5 s (checked, music goes on by itself after `micDone`). If the watch was the active headset, `Root headset` makes the earbuds it again; this also runs when a mode ends, so calls ring there. Put in while the watch link is open, they take over.

- **One press of Assistant is needed; without it the watch refuses.** 12 of 13 tries from the phone closed after about 0.55 s, by the watch (`HCI_ERR_PEER_USER`). One stayed open for 3 s until the test closed it; why is unknown, don't build on it. In the firmware the phone's `+BVRA: 1` sets the assistant state but not the permission for sound (`0x1015df88`); only the watch's own request does (`0x1015dfa2`). Without permission it asks for the call list and hangs up. Android's virtual call (number 10000000) is rejected as VoIP. Order, call mode, waiting and a lit screen made no difference. **Dead end, don't retry from the phone side.** Untested idea: another number for the virtual call in the patched Bluetooth app; needs a restart, and the watch would show a call.
- **How it works:** `Speaker` sets `watch_mic_mode` to 1 while a mode (66, 661) runs, so the press opens the link in Muse Watch. When something needs it, `need()` posts "Press Assistant" and then **no card at all, and the crown is ignored, until the link is open** (user's rule: notifications threw him out of the watch's menus). Then "Watch sound ON". After a minute without a press it gives up.
- `MusicGuard` (66): what starts to play is paused at once and later goes on from where it began (`MusicBridge.hold`; players without a media session through audio focus). Not pressed: it stays paused. Another app's recording is paused the same way, if it has a pause button.
  - **7.5.1 (28 Dec):** 66 asked for the Assistant button while scrolling WhatsApp with no sound. WhatsApp starts a `MediaPlayer` that never gets a format or a device, and it counted as playing. A player now counts only when `isMusicActive()` is true. Installed; the user has not confirmed it.
- After the mode the link stays only while music plays or something records (6 s grace, `needed()`). When it closes with music playing and no earbuds, the music is paused, so the phone never plays out loud.
- **Incoming calls:** the firmware keeps a call back while its assistant is on ("hfp incoming break siri") and shows it when that ends (`0x1015d400`, `0x1015d488`). The Bluetooth app ends voice recognition when the call state changes, and Muse Watch closes the link as soon as the phone rings. Players pause for the call; afterwards `quietPhone()` stops them from going on out loud. 66 ends when it rings, and a voice message being recorded is thrown away. 661 stays on but leaves the crown alone. **Read from code, not tried with a real call.**
- **The press works, and Spotify played while the watch link was open** (user's test, 27 Dec, 23:23, no earbuds, 661): once for 20 s. He has not said yet how it sounded.
- **A crown click closes the link:** twice it ended within half a second of a click, which seems to leave the watch's assistant page. Turning did not end it. One other time it ended after about 9 s with no key at all, cause unknown.
- **To do next:** (1) pause in 661 needs something else than a click when the watch is the speaker; (2) while a mode waits for Assistant, holding the crown should still end it. He tried that at 23:24 and it was ignored, so 661 stayed on until it was turned off over adb.
- `keepMode()` plays silence as call audio, because Android takes the call mode away after 6 s without any, and media would leave the watch. "Hey Google" listening (source 1999) does not count as a recording.
- **Not tried by the user yet.**

## Spotify mode: dial 661 (Tap Macros 7.5, 27 Dec 2026)

Turn picks a playlist, click plays it on the earbuds, or on the watch without them; then turn = volume, click = pause, 2 clicks = back to the lists, hold exits and the music stays. The phone's screen is not needed.

- **The list:** Spotify refuses its media browser to us. Its file `files/datastore/list-last-visited-store.pb` holds the links of the playlists opened last (27 at the time) with a time each (`Playlists.order`). Names come from the public `open.spotify.com/oembed` and stay in the app's `playlists` preferences, as do lists that leave the file. Private lists have no public name: six were filled in by hand from the user's own Spotify on 27 Dec, a new private one will be missing until then.
- **Starting a list:** Spotify silently ignores `playFromUri`, `playFromMediaId` and `playFromSearch` from us; plain play and pause work, also in call mode. Pretending to be an app it trusts was blocked by auto mode on 27 Dec: don't. `PlaylistOpener` opens the list's own link and taps its big button (`Play playlist`, `Shuffle play playlist` with shuffle on), about 5 s, then the app you were in comes back. With the screen off `Screen` does it in black, which needs the lock widget on OFF.
- **Checked with earbuds:** list, start, pause, going on, leaving. **Open:** screen off, volume by crown, and all of it on the watch's speaker.

## Miles mode: dial 11 (Tap Macros 7.6, 29 Dec 2026)

The user asked for routine, projects, goals and finance on the watch, with tasks worked like Miles' floating button. **Installed on 29 Dec and connected in Miles** (read and write). Calls before connecting fail with `no access`; after it none was logged as failed. **The user has not said how it works in use.** Code 11 was registered by writing `Watch_Miles_Mode.meta` as root and running `Root codes`, without opening the app.

- `MilesMenu` holds every screen and no Android, so `tests/MilesMenuTest` runs all of it against a made-up Miles. `MilesMode` shows the cards and runs the commands one after another. `Amount` types money: dialled as plain digits since 8.4 (`250`, `12#50` is 12.50, `*` deletes, `#` goes on to the category), with the crown only when the dial keyboard is off. Neither the phone's screen nor touch is used.
- **API:** `miles-api/MilesApi.java` is copied unchanged from the Miles repo (`api/client/`), where `cli/lib/src/commands/` gives the exact answers. Access is `read` and `write`, asked by **Connect Miles** under Keys, and belongs to our signing key.
- **Tasks:** no pause, as in the floating button. A click checks the step that is shown, by its id. The first open step, deepest first, counts as current; the API does not tell a task's depth limit, so with one set the watch can show a deeper step than the floating button. "Add next step" is `steps next`, which also checks the current one.
- **Clicks** in lists wait about 0.4 s for a double click, so going back never starts or logs anything. While Miles writes, the crown is ignored. If no answer comes to a change, the card says to look first, so an expense is not logged twice.
- **Undo** is the last row (one turn back from the first) after any change made in this session of 11.
- **To check with the user:** how long the first answer takes, use with the screen off, and the look of the cards. The cards are silent notifications, so balances show in the phone's shade; hiding them there was offered, not decided.

## Assistant button: only from the watch (since Muse Watch 1.7, 27 Dec 2026)

User's rule: earbuds must **never** start Miles or anything else, the watch must keep working. Both send the same `VOICE_COMMAND`; the Bluetooth app adds the headset as `BluetoothDevice.EXTRA_DEVICE`, and `Trigger.fromWatch()` drops everything that is not the CMF watch. No device means adb, as Tap Macros does it.

With earbuds connected Android first switches to the pressed headset, and the watch's route comes about 0.5 s later. `Click` waits up to 2.5 s for it (`ROUTE_WAIT`); before 1.7 it gave up at once.

The old signing key was only on the user's PC, so 1.6 was a reinstall with a new key (kept on the phone in `/data/local/tmp/musewatch-key/`; the old app and its settings in `/data/local/tmp/musewatch/`). After an uninstall these have to be put back: `BLUETOOTH_CONNECT`, the accessibility service (set it a few seconds later, Android clears it once more), `shared_prefs/watch.xml`, and being the default for `VOICE_COMMAND`.

## Letter dial: no code now (27 Dec 2026)

The first stage of a bigger plan of the user's. A ring of letters turns with the crown; a click keeps the letter at the top, up to 6; a quick double click takes one back; hold exits. The user asked for: small files, 3 updates per letter, smooth, no big complexity, letters at the edge.

- **Face:** [faces/dial](faces/dial/), 42 KB, 139 elements, added as id 411 in place 6. Every letter is stored once (52 ring tiles, 28 word tiles) and shared: slot k uses the run of 26 pictures starting at letter k. 3 sets of 26 slots, one per step, shown by conditions. 51 elements under the background keep the tiles loaded. What each weather field means is listed at the top of `make_assets.py`; `WatchLink.fill` writes it. Values start at 52 or 54 so real weather shows the resting dial.
- **Phone:** `LetterMode` keeps the word, `LinkClient` talks to `WatchLink`, which runs **inside reCMF**: `native/agent.c` is loaded with `am attach-agent` (reCMF is a debug build and its signing key is not in every checkout) and starts the class from our APK. Nothing of reCMF changes on disk; after it restarts, the next use loads it again. Bump `WatchLink.VERSION` with every change.
- `WatchLink` glides with a critically damped spring, sends every 60 ms and only when the picture changes, over its own GATT client without answers, so reCMF's own writes never fail. At the end the dial goes back to A and the real weather is sent.
- **Checked:** the firmware's code shows all 78 positions and 300 random words correctly (`runface.py`); live turns, clicks and a spin with the watch still answering. Its code 77 went to the photo, and the face is gone from the watch since it restarted. Start it with the test hook above. Parked idea of the user: words streamed onto the face one after another, about 9 letters at once.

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
