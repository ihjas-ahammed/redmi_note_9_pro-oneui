# cmfwatch — CMF Watch Pro 2 faces + Redmi Note 9S (curtana) OneUI-port tooling

Two related projects live here:

1. **Custom watchfaces** for the CMF Watch Pro 2 without the Nothing X app (builder, renderer, faces).
2. **Phone-side work** on a Redmi Note 9S (curtana / miatoll, Snapdragon 720G) running a Samsung
   OneUI (Galaxy S23 `dm1q`) port on Android 17, kernel `4.14.357-SuperPotato+2`: call-toggle app,
   watch-microphone bridge, debloat lists, a WhatsApp crash fix, and a kernel / soft-reboot investigation.

`CLAUDE.md` holds the working rules and the watchface format notes. This file is the map and the status.

> **Private data.** Nothing in this repo may contain account details, PINs or Wi-Fi passwords. Signing keys
> (`key.p12`, `key.pass`), built APKs, boot/partition images, firmware and the personal reference photo are
> git-ignored on purpose.

## Layout

| Path | What |
|---|---|
| `tools/` | Watchface builder (`cmfface.py`), renderer/validator (`render.py`), adb UI helper, bin inspectors. |
| `faces/` | Face sources: `dotgrid` (installed), `azure`, `stack4` (Pastel Stack), `dial` (letter dial, installed). Generated `png/` dirs are ignored; rebuild with each `make_assets.py` / `build.sh`. |
| `fonts/` | Google Sans Flex (OFL), used by the face generators. |
| `hotspot-bridge/` | **Call Toggles** app (`dev.local.hotspot`): dial codes from the watch toggle phone settings. |
| `muse-bridge/` | **Muse Watch** app (`dev.local.musebridge`): routes the watch mic/call audio; `audio/` has the boot overlay and checks. |
| `watch-autopair/` | Root helper + boot service that pairs the watch with no confirmation dialog (see below). |
| `tap-macros/` | **Tap Macros** app: record raw touchscreen events as root and replay them from the phone or watch. |
| `watch-recorder/` | **Watch Recorder** records and plays voice clips over the CMF Calls profile. |
| `debloat/` | Lists of Samsung packages disabled on the phone, with undo scripts. |
| `kernel/` | Kernel investigation: running config, tooling (`repack_boot.py`, build scripts), patches, binary-patch helpers. |
| `phone-fixes/` | Individual fixes with cause, fix and undo: `stagefright-fread/` (WhatsApp crash), `ssrm-warning/` (boot popup). |

Not in the repo (large or third-party): `firmware/`, `samples/`, `community/`, `apk/`, `venv/`, `out/`, `renders/`.

## Watchfaces

See `CLAUDE.md` for the `.bin` format, element kinds and sources. Workflow: preview first, get the user's OK,
then build and push. Install with the reCMF app. `faces/dotgrid` is installed; `faces/stack4` (Pastel Stack)
was pushed and is awaiting a result.

## Phone: apps

**Call Toggles** (`hotspot-bridge`, label "Call Toggles"). A `CallRedirectionService`; dialling from the watch:

| Dial | Action |
|---|---|
| `1` | Play Spotify on the CMF watch. Keep the dial screen open. Pause Spotify or end the watch link to stop. See limits below. |
| `3` | Hotspot toggle; the call is held until the toggle completes |
| `4` | Mobile data toggle |
| `5` | Wi-Fi toggle |
| `6` | Watch-mic mode on/off (the setting `watch_mic_mode`, read by Muse Watch) |
| `8` | Presenter: the crown changes slides |
| `9` | Crown shortcuts on/off (Tap Macros) |
| `66` | Crown mode: move through the phone's screen and press things, type, record |
| `33` | Crown mode: answer notifications, also with the phone locked |
| `44` | Crown mode: read a book from Play Books on the watch |
| `662` | WhatsApp with the crown. `6621` starts in its search. There `1` is search, the message box, or what can be done with the message you clicked |
| `663` | Your Claude sessions: read the latest output, see if one is running, write, attach files. `1` is the message box, and `/sdcard` in the file picker |
| `661` | Spotify: pick a playlist with the crown, then volume and pause |
| `11` | Miles: running task, routine, projects, goals and money with the crown |
| `77`, `771` to `779` | The newest gallery picture as watchface, or the 1st to 9th newest |
| `77N` + `2`, `4`, `5`, `6` or `8` | The same picture zoomed in at the top, left, middle, right or bottom (`7715`: middle of the newest) |
| `770` | Take the picture off the watch |
| `00` + keypad digits | Same, and the typed word becomes the first reply of that set. Keypad: 1=abcd 2=efg 3=hij 4=klm 5=nop 6=qrs 7=tuv 8=wxy 9=z; press a key n times for its nth letter, `0` ends a letter, `00` is a space. `00324404455` = "hello" |
| `000` + code | A saved phrase (Tap Macros -> Saved phrases) becomes the first reply of the next set |
| `00` | Next set of the watch's quick replies (10 sets of 10; wraps round). Reserved, cannot be a macro code |
| `35` | Miles voice note when configured. Wait for Recording, speak, then hang up to send the audio clip to Miles on WhatsApp. |
| `45` | Watch Recorder when configured. Mute pauses, unmute resumes and hang-up saves. |
| `450`–`459` | Play the newest through tenth newest Watch Recorder clip when playback codes are enabled. |
| any other 1-8 digits | A Tap Macros macro whose **dial code** (macro Settings) matches; the call is held until it finishes, then ended |

Privileged toggles run as root through the phone's own adbd (loopback `127.0.0.1:5555`, `app_process`), because
`TetheringManager` rejects non-privileged apps (error 14). Build 2.x from smali with
`hotspot-bridge/app/build.sh`; `hotspot-bridge/build.sh` still builds the older Java version.

**Spotify on the watch.** Dial `1` from the watch with a track loaded in Spotify. Android holds
the redirection request while the watch's hands-free audio link is open. Canceling the request
closes that link. The watch rejected phone-initiated links after about half a second in tests.
The watch uses mono call audio and the dial screen stays occupied during playback.
The helper pauses Spotify and cancels the request when the CMF route disappears, Spotify
stops, or 30 seconds remain on Telecom's timer. It sends a heartbeat over loopback ADB
every 5 seconds. Call Toggles cancels the request after 20 seconds without a response.

This phone's user-defined call redirection timeout is now 24 hours (86,400,000 ms).
Telecom starts the timer before handing the number to Call Toggles. It applies to the
whole redirection service. Ordinary calls still pass through as before, but if the
service itself hangs, Telecom can wait much longer. The heartbeat covers only the music
helper. To restore the previous two-minute setting, run
`adb shell settings put secure telecom.user_defined_call_redirection_timeout 120000`
with no request pending. To reapply the longer setting, use `86400000` instead.

`hotspot-bridge/Music.java` drops to the system UID, controls Spotify's local media session,
and checks that the CMF headset is the sole media route. One UI can mute a player during
dialing even when Spotify reports PLAYING. The helper restores gain only on Spotify's
started media players muted by client volume, using this ROM's hidden player API.
It leaves stream volumes alone. If the route disappears or a SIM call starts, the helper
requests a pause. Near the predicted end of a song it can resume the next track if Spotify
stalls at the beginning. A mid-song pause ends the session.

Verified on 2026-12-13 over 202 seconds of watch playback. Spotify resumed the second song
at 164 seconds, and pausing it released the watch link. The full 24-hour timer is untested.

**Shortcut call UI** ([build and checks](phone-fixes/shortcut-ui/)). Call Toggles 1.3
publishes a short-lived acknowledgement for a recognized shortcut. The phone UI
filter uses it to decide whether to show a connecting call. The redirection app
alone cannot prevent Samsung from presenting a call first. Samsung Phone remains
the default dialer. Watch controls and recording notifications are independent.

**Screen-off dials** (`hotspot-bridge/Dark.java`). Samsung's stock call UI can wake the phone on a
watch dial. If the screen was off, Redirect starts a root helper without changing the
brightness level or automatic brightness mode. After an app wake the helper powers only the
panel off (`SurfaceControl.setDisplayPowerMode` via `DisplayControl`, the scrcpy method) while
Android stays awake, so taps, accessibility and WhatsApp still work with nothing lit.

* Codes that need no UI (`1`, `00`, `000…`, toggles): panel off, then straight back to sleep.
  A re-wake within 2.5 s of its own sleep keeps it awake with the panel off instead (no fight).
* Watch Recorder sends a background signal after dial 45 connects. The daemon
  waits out the 2.5 s call cancellation period and lets the display sleep.
* Other Tap Macros codes stay awake with the panel off until the code is released and no watch session
  (`macro-*` flags, Watch Recorder sessions, `dev.local.macros.Root` helpers) is left, then the phone sleeps.
* A real call aborts dark mode. A user wake returns control of the display.
* A user power press (sleep) or a user wake (reason other than application 2, wake key 6,
  doze_stopped 19) ends it at once; pressing power once or twice always gives the screen back.
  Hard limit 2 h. Log: `/data/local/tmp/dark.log`. Test without the watch:
  `CLASSPATH=$(pm path dev.local.hotspot | cut -d: -f2) app_process /system/bin dev.local.hotspot.Dark probe`.

Measured 13 Dec 2026: about 474 mA with the panel on vs 215–243 mA awake with the panel off.
On Dec 16 both release and background handoff tests kept the display asleep and brightness unchanged.

**Muse Watch** (`muse-bridge`): accessibility-service bridge that opens the watch as the communication device,
and with `watch_mic_mode` only opens the mic route (no call, no recording by us). The generic Bluetooth SCO
route is missing from the ROM's audio policy, so `audio/muse-audio.rc` bind-mounts a patched policy on boot.
See `muse-bridge/README.md`.

## Phone: boot overlay (`odmfix` partition)

The ROM's `/vendor/odm` is a tiny (8 MiB, ~2.4 MiB free) ext4 logical partition (`/dev/block/dm-4`, read-only).
Init reads `*.rc` from `/vendor/odm/etc/init`. These startup changes are limited to this
device and build (`ro.product.device=curtana`, `ro.build.version.incremental=S911USQU8GZIF`):

* [Shortcut filter](phone-fixes/shortcut-ui/) for Samsung InCallUI after boot completion.
* [Bluetooth stereo audio](phone-fixes/bt-audio/) uses the Redmi software audio provider for earbuds.
* [Bluetooth bond storage](phone-fixes/bt-bonds/) before the Bluetooth process starts.
* `muse-audio.rc` - patched `audio_policy_configuration_sec.xml` (watch SCO route).
* `sf-fix.rc` / `sf-fix.sh` - patched `libstagefright.so` (see below).

Write procedure: `blockdev --setrw /dev/block/dm-4; mount -o remount,rw /vendor/odm`, copy, then
`mount -o remount,ro /vendor/odm; blockdev --setro /dev/block/dm-4`. Always `dd` the partition first.

## Phone: watch auto-pair (`watch-autopair/`)

The One UI port lost saved Bluetooth bonds at startup when Samsung's VaultKeeper read failed.
The [Bluetooth storage fix](phone-fixes/bt-bonds/) was mounted on Dec 16. AutoPair remains the fallback.
The [stereo audio fix](phone-fixes/bt-audio/) was verified with music playing on earbuds and both watch links connected on Dec 16. Boot scripts reproduced the working files in isolation. A full reboot still needs verification.

The in-app pairing needs a tap. `AutoPair.java` runs under
`app_process` as root, drops to uid 1000, calls `createBond()` and confirms the pending request with
`setPairingConfirmation(true)` (Samsung's own dialog is bypassed). `autopair.rc` starts `autopair.sh` once
`sys.boot_completed=1`; it waits 20 s and retries with increasing delays capped at 10 min. The watch MAC is stored on the phone only, in
`/vendor/odm/etc/autopair.mac`. Install: `bash build.sh && ./install.sh <MAC>` (backs up `odmfix` first).
Verified: pair as root, then a cold reboot re-paired by itself. Undo: rename `autopair.rc` on `odmfix`.

## Phone: Tap Macros (`tap-macros/`)

Java, no Gradle (`bash build.sh`, install with `adb install -r TapMacros.apk`). Version 7.5 opens on
**Macros**. Tap **+ New** to choose a starting app and record. Use **Stop & save** on the floating
control to finish. The recorder drops the last contact so the Stop tap is excluded. Each card
has playback and audio controls. Edit the dial code or delete a recording in **Settings**.
Quick replies and saved phrases are under **Watch replies**.

**Switch to watch audio** is off by default. Assign a dial code and turn on the switch to
use the CMF hands-free link when you dial that macro from the watch. Keep the dial screen
open. **Play on phone** still starts locally. During local playback of a macro with a dial
code, tap **Switch to watch audio** on the floating control and dial the displayed code.
The replay waits up to 45 seconds between gestures. `Handoff.java` lets the watch request
join the existing replay over a local socket so the taps run only once.

`WatchAudio.java` checks for the CMF media route and an idle cellular radio. It watches
active media, game or voice playback in the selected app. A macro starting from Home follows
players from foreground apps. The helper can restore a player's client gain after One UI mutes
it at dial time. It never presses Play itself. After the last tap it allows up to 7 seconds
for the first sound, or waits for 2.5 continuous seconds of inactivity after detecting audio.
Only then do auto-close, call cancellation and deferred screen-off run. Continuous playback
can hold the link until paused or until the Telecom deadline approaches.

### Crown modes

Dial `66`, `33` or `44` on the watch, then use the crown: turn to move, click to open, hold to go back or exit, and
hold again within 5 seconds to turn it back on. The **Codes** tab in the app lists every code and move. While a mode
is on, touch and auto-rotate are off and a screen that was off stays black. **The phone's power button ends it at once.**

* `66` reads the screen with a root helper. With no app open it lists your apps, most used first. In WhatsApp it lists
  only search, chats, messages and the message box. In a text box the crown types.
* `33` lists notifications that can be answered and writes the reply. It needs no internet and works while locked.
* `44` lists your latest Play Books titles, then shows the page three lines at a time and turns the real page along.
* `11` shows Miles through its API (`miles-api/MilesApi.java`): start a task, check it step by step, add the next step,
  finish, stop, check goals, see the balance and limits, log an expense or income, and undo. Connect it once with
  **Keys → Connect Miles**.
* `661` lists the Spotify playlists you opened last. Click plays one, then turning is the volume and a click pauses.
* Sound and microphone in `66` and `661` go to your earbuds. Without them the watch is speaker and microphone: when something
  wants to play or record, it waits until you press Assistant on the watch. In a voice message, click mutes and hold sends.
* **Dial keyboard** (7.9, experimental, on): with a text box open, dial the word on the watch as on an old phone (`2` a, `22` b, `222` c) and press call. A keypad
  watchface shows the letters until the text is sent. `4433555555666` is "hello", `0` a space (nothing else adds one),
  `1` a full stop, `*` deletes, `#` sends. Turn the crown right after a word for another one with the same presses. Nothing is called, except
  emergency numbers: put `##` before a number (`##100` types 100, `##100#` also sends it). Boxes for numbers only, and amounts in `11`, take digits as they are: `250`, `12#50` for 12.50. **Keys → Type by dialling** switches it off, which brings the crown's letters back.
* Letters come likeliest first, from a [word list](tap-macros/README.words.md), the words Gboard has learned and the
  replies you send. These stay in the app's private storage.

### Photos on the watch (7.2)

`77` puts the newest gallery picture on the watch as a watchface in 6 to 9 seconds. `PhotoFace` cuts and packs it on the phone
to about 17 KB and patched reCMF uploads it. It always uses the same place, so your other faces stay. The watch forgets it when
it restarts: dial `77` again.

Technical notes and the watch's limits are in `CLAUDE.md`.

### Miles voice clip (4.10, default)

Dial **35** from the CMF. The phone can stay asleep while recording. Wait for
**Miles · Recording** in the silent notification, speak, then hang up to send one
clip. Tap **Discard** before hang-up to cancel. Allow microphone and notification
access for Tap Macros. The phone must be unlocked for WhatsApp sharing.
The private `MilesAudio` foreground service records the CMF mic during a local call
and encodes Opus in Ogg with `MilesClip.java` (AAC/M4A fallback). After hang-up
the helper (`Miles.run`) waits for `files/miles/<token>.ogg`, starts the
non-exported `MilesShare` activity, which shares the clip to WhatsApp's
`ExternalShareAlias` with the `jid` extra and a read grant from the non-exported
`AudioShare` provider. The helper presses OK only on WhatsApp's exact
**Share with Miles?** dialog, waits for the Miles chat, then returns Home. Miles
replies to the audio. Clips stay in Tap Macros' private storage for a day.
`milestext=1` in the macro meta restores the typed dictation below.

Why not WhatsApp's own recorder: WhatsApp 2.26.48.78 shows "Can't record voice
messages during a phone call." during the dial-35 session (the original dial is
still pending in Telecom; `isInManagedCall` stayed true for 8 s+), and also during
Muse Watch's voice-button mic route (no call at all). A root shell cannot grant
WhatsApp read access to a MediaStore item, so the share must come from the app
that owns the file.

Verified 13 Dec 2026: two live calls at 20:54 and 20:55 logged `Voice clip`,
`Confirmed share with Miles`, `Voice note sent, returned Home`.

4.9 tried mute-to-send (250 ms of digital zeros ends a clip, recording in a
foreground service). Pauses in speech also produced zeros, so one session sent
clips 1 to 4 within 11 s. 4.8.1 restores one clip per call, sent on hang-up.

### Miles Dictation (4.7, `milestext=1`)

Check the **Miles Dictation** card and the Call Toggles redirection role before
dialling **35** from the CMF. Unassigned numbers can place real calls.
Leave the phone unlocked with no draft in Miles. Wait for **Miles · Listening**
on the phone, speak in English, and hang up to **send the text automatically**.
The screen shows a live preview while listening. Recognition errors can change
what gets sent. The macro returns Home to let WhatsApp notify you of replies.
It leaves WhatsApp running in the background.

WhatsApp 2.26.48.78 refuses native voice recording during a call. Instead
`LinkStart` and `Dictation.java` capture the CMF input during a self-managed
call named Miles. The phone transcribes locally with the English Zipformer model.
When the phone is online at startup, `GoogleSpeech.java` streams watch audio to
the Google app as you speak. Google can process it online even if you later
cancel. On hang-up the macro waits up to three seconds for the final Google
transcript, then uses the local result if needed. Tap Macros keeps audio in
memory. The session-specific transcript in private storage is deleted on
handoff. Local timeouts and route loss do not trigger Send.

`Miles.java` opens a single bot chat using the private `milesjid` value in
`Miles_Dictation.meta` on the phone. Keep that file out of git. It checks the
Miles header and empty English composer, inserts the text, verifies the draft
and presses Send once. UI changes may stop the macro. See
`/data/local/tmp/tm-linked.log` for the typing, Send and Home events.

The first build downloads checksum-pinned Arm64 speech dependencies and a model
into the ignored `build/speech` directory. The phone's Google app needed
`pm enable --user 0 com.google.android.googlequicksearchbox/com.google.android.voicesearch.serviceapi.GoogleRecognitionService`.
To restore its original state, replace `enable` with `default-state`.
The default recognizer and assistant remain unchanged.

On 13 Dec 2026, two live 4.5 calls reached Send, cleared the composer and
returned Home. On 4.6 the user confirmed the Miles watch label and reply
notification. Google rejected a long batch of audio and local dictation
completed the send. Version 4.7 streams audio in real time to avoid that overflow.
The helper log identifies the selected provider without logging the message.

**4.7 checkpoint, 13 Dec 2026.** Installed and verified the signed APK in place.
The host tests passed. A 30-second sample streamed to Google finalized 249 ms
after input ended. The live 20:18 watch call selected Google and typed the
transcript. About 1.6 seconds after mic stop the helper reported
`Send unavailable or draft changed`. It did not press Send. The CMF Calls
profile reconnected. Leave any existing draft alone. Next, distinguish a
transient composer update from a changed draft or missing Send control with
a preview-only test. Keep the recipient and exact-text checks. Log only
state and lengths, never message contents.

### Watch scripts and group recording (4.3)

1. Select **Macros → + Watch script**, enter a name and assign an unused dial code.
   You can leave the code blank while preparing the script. Use only a code shown
   on the saved card. Unmatched numbers can go through as actual phone calls.
2. Assign existing recordings or choose **Save & record group**. Pick the app you
   want to open for Start call. The floating panel opens over it once.
3. Choose **Start call**, wait for the red dot and action name, then perform the
   taps in the app. Press **Stop & save**. Select the next action on the same panel.
   Move or collapse the panel while arranging the screen between recordings.
   A check mark means the action is linked. Record it again to replace the link.
   Previous takes stay in the library. Choose **Done** to dismiss the panel.
4. Dial the saved code from the CMF watch. Leave the watch dial screen open and
   keep the target app visible and unlocked. Start call runs once. Volume up, Volume
   down, Mute and Unmute each have their own recording. Use the same recording for
   both mute actions if the app has a toggle. Ending the CMF audio link runs End call
   once after startup, provided the app still has focus and cellular service is idle.

Only Start call launches an app. Other actions use their recorded taps and speed
on the current screen. Child dial codes and finish settings do not run inside the
script. A script waits through silence until the CMF link drops, a failure occurs
or the Telecom deadline approaches. Losing the Bluetooth route can look like a
hang-up. Verify that the target app actually ended its call.

**Use watch microphone** requests the CMF communication route for the target app.
For scripts and mic-enabled macros, Tap Macros starts its own local VoIP session
while the watch is still dialing, then releases the original pending redirection.
The active session enables watch controls. This leaves the assistant unchanged.
A regular macro with the mic enabled waits for the target app's active recording
and playback. The target app needs mic access and must support this mode.

**Mute and Unmute** use an opt-in microphone check. Enable the watch mic and
assign one or both actions. Allow microphone access to Tap Macros. A foreground
service checks for 250 ms of all-zero CMF audio and discards the samples. Some
apps take exclusive mic access, which can interrupt this check. The CMF muted
its own uplink without changing Android's mute state in the live recorder test.

**Link media volume** optionally moves the phone media slider one step on a detected
call volume change. It leaves muted media alone. Changes persist after hang-up.
Phone volume changes can trigger the same actions. No change is detected at the
upper or lower limit. A slider jump generates one action.

**Block user taps · Experimental** is off by default. It grabs the physical
touchscreen while replay uses Android input events. It supports single-finger
macros. Press Volume Down or Power on the phone to abort. The floating Stop and
handoff buttons are blocked too. Recording always needs live touch input.
Replay keeps the screen awake, including gaps between actions. Existing
screen-off preferences apply after playback ends.

### Watch Recorder

Dial **45** on the CMF after confirming the Watch Recorder card in Tap Macros.
Mute to pause, unmute to resume, hang up to save. Watch Recorder 1.4 uses
a private microphone foreground service. Its silent notification shows elapsed
recording time and offers Pause, Resume and Stop & save. Tap the notification
to open the library. Switching apps, locking the phone or closing the library
does not request a stop. A notification confirms the save or reports an error.
Files appear under **Recordings / Voice Recorder** as mono 16 kHz AAC in M4A.
Tap a recording to play it. Open **⋮** beside the clip to **Share** it with
an app you choose or **Delete** it permanently after confirming the filename.
The library refreshes the watch playback codes after deletion.

The app requires microphone and notification permissions and has no network permission. It shares the
source files `LocalLink.java` and `Mute.java` with Tap Macros. Each APK includes
its own copy. Other scripts work without the recorder APK installed.

For a fresh setup, save a watch script with **Use Watch Recorder** and dial
code **45**, then tap **Enable playback 450–459** on the card. This creates ten
independent dial codes. The button checks for existing assignments first.
Confirm the playback range in Tap Macros and the Call Toggles role before
dialing. Unassigned numbers can reach your carrier.

Dial **450** for the latest saved clip, **451** for the previous one, through
**459** for the tenth newest. The library and player sort this app's published,
untrashed clips by date added and then media ID, newest first. Saving a clip
shifts the other codes. Older clips remain in the phone library. An assigned
empty slot ends immediately. Watch playback checks the CMF output before
unmuting. Use call volume on the watch or Pause and Resume on the phone.
Hang up to stop early. Playback also ends when the clip finishes, the watch
disconnects or you leave the playback screen.

Build from the repository root with `bash watch-recorder/build.sh` and
`bash tap-macros/build.sh`. Install each signed APK with `adb install -r`.
Use Tap Macros 4.10 and Call Toggles 1.3 with Watch Recorder 1.4. The root
helper starts the microphone service from the watch dial and holds only a CPU
wake lock for that handoff. Watch Recorder holds its own CPU lock until it
finishes saving. The CMF communication route is required throughout capture.
The apps use the existing Call Toggles role and root ADB setup on this phone.
After a local session, the helper waits for the phone to become idle, then
reconnects only the CMF Calls profile to clear a stuck call screen. See the
[handoff trace](docs/watch-recorder-handoff.md) for observations and recovery.
Run `bash tap-macros/tests/run.sh` for synthetic host tests.

**3.1 replay fixes.** The root helper reads the redirection timeout with the phone's
`settings` command. A direct Settings provider read from its synthetic ActivityThread
failed before replay began. On phone runs, `PlaybackPosition.java` scans the recorded
touch-down coordinates and positions the floating controls in a clear horizontal band
when one is available. This also works for recordings made before the update.

`Root.java` does the work as root under `app_process`, started through the phone's own adbd (like Call Toggles):
* `record <file>`: reads the touchscreen (`/dev/input/eventN` with `ABS_MT_POSITION_X`, found in
  `/proc/bus/input/devices`) with microsecond timing. Stops on the stop file, or on Volume Down (any device with
  `KEY_VOLUMEDOWN`; **untested**).
* `play <name|file> [speed]`: writes the events back into the same device with the original timing.
* Stop/Halt: `touch /data/local/tmp/macro.stop` (SIGTERM kills `app_process` without running shutdown hooks).
* CLI for raw replay: `CLASSPATH=$(pm path dev.local.macros|cut -d: -f2) app_process /system/bin dev.local.macros.Root play NAME`.

**App launch step.** A macro can have an app (picked from the launcher apps) stored in `<name>.meta`. Record and Play both:
count 3-2-1, optionally `am force-stop` the app (fresh start, default on), `am start -n pkg/activity`, wait until it
has window focus, then wait 1.5 s more for it to finish drawing, and only then start recording / replaying. That
makes the timing identical on both sides. Playback also shows touch dots (`show_touches`, restored afterwards).

**Settings per macro** (card -> Settings): dial code, countdown, speed (0.5x-3x, experimental), "close the app and go
Home when done" and "turn the screen off when done" (`KEYCODE_SLEEP`; closing: Home key, then `am kill`; **not** `force-stop`, which leaves the app stopped and without push notifications until opened). Record has its own countdown stepper. All stored in `<name>.meta`.

**Watch trigger.** Call Toggles (`hotspot-bridge/Redirect.java`) looks up `number=<digits>` in the `.meta` files (as root),
then runs `Root run <name> 0 defer` and calls `cancelCall()` when the helper returns.
Ordinary replay holds the request through playback. Watch scripts, mic-enabled audio
and Watch Recorder release it once the local connection is ready. This enables the
watch controls. The shared Telecom timeout stays unchanged. The CMF tests covered
recording, playback, script buttons and hang-up.

Gotchas found while testing: the helper must be started with `setsid ... & sleep 1` (the legacy adb `shell:` service
has a tty; its hangup kills a helper that has not detached yet); the macros dir must be owned by the app uid;
`getevent`-level events omit unchanged ABS values (a replay of a recording has fewer events than the source).
Macros live in `/data/data/dev.local.macros/files/macros/`. Coordinates are raw portrait pixels, so a macro only
replays correctly in the same orientation and starting screen. Verified on the phone: record via the pill, save,
list, play from the app, stop file. Not verified: Volume Down stop, a real-finger recording.

## Phone: watch notifications (reCMF)

reCMF (`dev.recmf.debug`) relays phone notifications through `NotificationRelay`. An earlier test
on 2026-12-13 delivered only with the screen off. During Miles setup the saved
`notify_only_when_screen_off` preference was false. Screen-on delivery needs a fresh test.
The test hook `adb shell am broadcast -n dev.local.macros/.Notify --es text hi` posts a real notification from
Tap Macros (shell's own `cmd notification post` is silently dropped on this ROM, so it is useless as a test).

## Phone: fixes

* **WhatsApp “Can't capture video”** ([stagefright-fread](phone-fixes/stagefright-fread/)). Bound the
  Samsung AVC encoder's read in both 64-bit apps and the 32-bit media service. Recording and playback
  worked on the live phone.
* **Gemini Live freezes** ([camera-yuv](phone-fixes/camera-yuv/)). Route a preview paired with a
  1920-wide YUV reader through the live video pipeline. Both cameras worked in Gemini. The Dec 21
  changes passed an isolated startup rehearsal. Run `bash phone-fixes/check-video.sh` after reboot.
* **SSRM popup** (`phone-fixes/ssrm-warning`). Root cause found (S23 thermal policy lacks `<levels>` on this SoC); no safe
  switch exists. Cosmetic, once per boot.
* **Debloat** (`debloat/`). Keep DressRoom (`com.samsung.android.app.dressroom`) enabled for Wallpaper and style in both Settings and One UI Home.
  The first disable list now has 29 entries plus 20 more in the second (Knox x13, Samsung Pay framework and
  cold wallet, Samsung Pass `authfw`, Secure Folder, Bixby on-device/Vision, analytics agent). Kept: Samsung Account
  and `mobileservice`. Animations were already 0.5x; Edge panel and AOD already off. Undo: `debloat/revert.sh`,
  `debloat/revert2.sh`. SDHMS cannot be disabled (package protection re-enables it).
  `zram` is 3 GB `lz4` and the governor is `schedutil`; both were left as they are.

## Phone: Chrome link soft reboots

On 2026-12-13 all 14 retained watchdog reports showed `waitForConnectionToNativeZygote`.
Logs for the 10:17 and 13:06 restarts identify Chrome's native-only renderer.
At 13:04:46 and again at 13:05:53, its `zygote_next` child failed to poll file descriptors
with `EBADF`. Android kept retrying the socket connection. At 13:06:35 the watchdog killed
`system_server`, reporting `ActivityManager:procStart` blocked for 73 seconds.
The kernel stayed up. The WebView zygote was idle in the 13:06 trace.

**Workaround applied on Chrome 158.0.8127.107.** The root-owned file
`/data/local/chrome-command-line` (0644, previously absent) contains one line,
`_ --javaless-renderers=disable`. Chrome reads it at startup and selects its standard
sandboxed renderer. Check `adb shell 'ps -A | grep com.android.chrome:sandboxed'`
after opening a page. Expect `SandboxedProcessService0` instead of
`NativeOnlySandboxedProcessService0`. Recheck after Chrome or ROM updates.
The underlying cause of the bad descriptor remains unknown.

**Verification on 2026-12-13.** Across three Chrome launches, including two with
a fresh Chrome app zygote, all ten local test pages ran JavaScript and called back
to the test server. Android kept the same `system_server` PID throughout.
The phone was dozing, so this tested renderer startup and execution. Visible
link-opening latency and persistence across a full device reboot remain untested.

## Phone: earlier kernel investigation

**What is established**
* Backups exist for `boot` and `recovery` (not in git); recovery is a Wi-Fi-adb OrangeFox. Only `boot` has ever been flashed.
* A from-scratch crDroid-16.0 kernel with debug options and the old device tree **vibrated and reset** at boot. Do not retry that base.
* The running kernel is built from `FoxMiko-Labs/kernel_xiaomi_sm6250` branch `lineage-24.0` @ `1f5cd68` (SuperPotato release
  `28102026-1f5cd68`), FoxeClang 18.1.8. `kernel/tooling/run_build_potato.sh` builds it with the project's own `buildci.sh`.
* Flashed on 2026-12-13: the **original kernel with a 12-byte binary patch** that removes `VM_FLUSH_RESET_PERMS` tagging in
  `bpf_int_jit_compile`, `bpf_prog_select_runtime` and `bpf_check` (three `orr x8,x8,#0x100` -> `nop`). See `kernel/binpatch/`
  (symbols from `kallsyms-finder`, capstone disassembly) and `kernel/tooling/repack_boot.py` (replaces only the kernel inside a
  v2 `boot.img`; self-test: repacking the same kernel is byte-identical).

**What is NOT established**
* The BPF theory (stuck `bpf_jit_free` workers on `vmap_purge_lock`) was **not confirmed**: after the patch, a framework restart
  still happened, and at that moment the kernel's "show blocked tasks" list was empty.

**Causes found on 24 Dec 2026** ([details, patches and check tool](phone-fixes/rom-check/))
* PSI near 100% is false. `PF_PERF_CRITICAL` shares a bit with `PF_MEMSTALL`, so 32 kernel threads always count as stalled.
* `dumpstate` hangs because `s_stop()` never releases `vmap_purge_lock`. Any full read of `/proc/vmallocinfo` leaks it until reboot.
* A patched boot image is flashed (24 Dec) and waits for its first boot. A link to the soft reboots is unproven.

If another restart occurs, compare the new watchdog stack and renderer service name with the Chrome failure above.

## Undo cheat sheet

| Change | Undo |
|---|---|
| Chrome renderer | Remove only `--javaless-renderers=disable` from `/data/local/chrome-command-line` (delete the file if otherwise unchanged), then restart Chrome. This can bring back the watchdog failure. |
| Patched `boot` | Reflash the saved original `boot` image from OrangeFox (`dd` to `/dev/block/by-name/boot`). |
| Kernel of 24 Dec | From OrangeFox, `dd` `boot-live-20261224-before-psi-vmap.img` to `/dev/block/by-name/boot`. |
| `thermal-bridge` | `setprop persist.thermalbridge.off 1`, reboot. |
| `freeze-recorder` | `setprop persist.freezerec.off 1`, reboot. |
| GPS assistance service, stopped `ss_conn_daemon2`, muted logs | Remove those lines from [`perf.sh`](phone-fixes/perf/perf.sh) on `odmfix`, reboot. |
| `sf-fix` | Rename `sf-fix.rc` on `odmfix`, reboot. |
| `bt-software-audio` | [Disable only the stereo overlay](phone-fixes/bt-audio/#rollback) and reboot. |
| `muse-audio` | Rename `muse-audio.rc` on `odmfix`, reboot. |
| Disabled packages | `debloat/revert.sh`, `debloat/revert2.sh`. |
