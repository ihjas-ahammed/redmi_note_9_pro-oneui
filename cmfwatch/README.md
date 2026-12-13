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
| `faces/` | Face sources: `dotgrid` (installed), `azure`, `stack4` (Pastel Stack). Generated `png/` dirs are ignored; rebuild with each `make_assets.py` / `build.sh`. |
| `fonts/` | Google Sans Flex (OFL), used by the face generators. |
| `hotspot-bridge/` | **Call Toggles** app (`dev.local.hotspot`): dial codes from the watch toggle phone settings. |
| `muse-bridge/` | **Muse Watch** app (`dev.local.musebridge`): routes the watch mic/call audio; `audio/` has the boot overlay and checks. |
| `watch-autopair/` | Root helper + boot service that pairs the watch with no confirmation dialog (see below). |
| `tap-macros/` | **Tap Macros** app: record raw touchscreen events as root and replay them (future watch remote). |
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
| `00` + keypad digits | Same, and the typed word becomes the first reply of that set. Keypad: 1=abcd 2=efg 3=hij 4=klm 5=nop 6=qrs 7=tuv 8=wxy 9=z; press a key n times for its nth letter, `0` ends a letter, `00` is a space. `00324404455` = "hello" |
| `000` + code | A saved phrase (Tap Macros -> Saved phrases) becomes the first reply of the next set |
| `00` | Next set of the watch's quick replies (10 sets of 10; wraps round). Reserved, cannot be a macro code |
| any other 1-8 digits | A Tap Macros macro whose **dial code** (macro Settings) matches; the call is held until it finishes, then ended |

Privileged toggles run as root through the phone's own adbd (loopback `127.0.0.1:5555`, `app_process`), because
`TetheringManager` rejects non-privileged apps (error 14). Build: `bash build.sh`, install `Hotspot123.apk`.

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

**Muse Watch** (`muse-bridge`): accessibility-service bridge that opens the watch as the communication device,
and with `watch_mic_mode` only opens the mic route (no call, no recording by us). The generic Bluetooth SCO
route is missing from the ROM's audio policy, so `audio/muse-audio.rc` bind-mounts a patched policy on boot.
See `muse-bridge/README.md`.

## Phone: boot overlay (`odmfix` partition)

The ROM's `/vendor/odm` is a tiny (8 MiB, ~2.4 MiB free) ext4 logical partition (`/dev/block/dm-4`, read-only).
Init reads `*.rc` from `/vendor/odm/etc/init`. We use it for two boot-time bind mounts, both guarded to this
device and build (`ro.product.device=curtana`, `ro.build.version.incremental=S911USQU8GZIF`):

* `muse-audio.rc` - patched `audio_policy_configuration_sec.xml` (watch SCO route).
* `sf-fix.rc` / `sf-fix.sh` - patched `libstagefright.so` (see below).

Write procedure: `blockdev --setrw /dev/block/dm-4; mount -o remount,rw /vendor/odm`, copy, then
`mount -o remount,ro /vendor/odm; blockdev --setro /dev/block/dm-4`. Always `dd` the partition first.

## Phone: watch auto-pair (`watch-autopair/`)

Samsung wipes Bluetooth bonds on reboot, and the in-app pairing needs a tap. `AutoPair.java` runs under
`app_process` as root, drops to uid 1000, calls `createBond()` and confirms the pending request with
`setPairingConfirmation(true)` (Samsung's own dialog is bypassed). `autopair.rc` starts `autopair.sh` once
`sys.boot_completed=1`; it waits 20 s and retries for ~15 min. The watch MAC is stored on the phone only, in
`/vendor/odm/etc/autopair.mac`. Install: `bash build.sh && ./install.sh <MAC>` (backs up `odmfix` first).
Verified: pair as root, then a cold reboot re-paired by itself. Undo: rename `autopair.rc` on `odmfix`.

## Phone: Tap Macros (`tap-macros/`)

Java, no Gradle (`bash build.sh`, install with `adb install -r TapMacros.apk`). Version 3.1 opens on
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
then runs `Root run <name> 0 defer` (open app, play, optionally wait and close) and only then calls `cancelCall()`, so the call stays
pending for the whole macro. Macros leave the shared Telecom timeout unchanged. See the Spotify section above.
Not yet verified with a real watch call.

Gotchas found while testing: the helper must be started with `setsid ... & sleep 1` (the legacy adb `shell:` service
has a tty; its hangup kills a helper that has not detached yet); the macros dir must be owned by the app uid;
`getevent`-level events omit unchanged ABS values (a replay of a recording has fewer events than the source).
Macros live in `/data/data/dev.local.macros/files/macros/`. Coordinates are raw portrait pixels, so a macro only
replays correctly in the same orientation and starting screen. Verified on the phone: record via the pill, save,
list, play from the app, stop file. Not verified: Volume Down stop, a real-finger recording.

## Phone: watch notifications (reCMF)

reCMF (`dev.recmf.debug`) relays phone notifications through `NotificationRelay`. **It only forwards while the phone's
screen is off** (verified 2026-12-13 with a real app notification: nothing with the screen on, delivered with it off).
Not a bug. Test hook: `adb shell am broadcast -n dev.local.macros/.Notify --es text hi` posts a real notification from
Tap Macros (shell's own `cmd notification post` is silently dropped on this ROM, so it is useless as a test).

## Phone: fixes

* **WhatsApp voice/video crash** (`phone-fixes/stagefright-fread`). Samsung's `ACodec::reconfigEncoder4OtherApps`
  reads 512 bytes into a 255-byte buffer; FORTIFY aborts the app. One-instruction patch, applied at boot before
  zygote. **Confirmed working** and verified across a cold reboot.
* **SSRM popup** (`phone-fixes/ssrm-warning`). Root cause found (S23 thermal policy lacks `<levels>` on this SoC); no safe
  switch exists. Cosmetic, once per boot.
* **Debloat** (`debloat/`). 30 Samsung packages disabled earlier plus 20 more (Knox x13, Samsung Pay framework and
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
* Memory pressure (PSI) sits near 100% even when idle; changing `watermark_scale_factor` / `extra_free_kbytes` did not change it.
  `lmkd` is not killing apps. Swap is flat.
* `dumpstate` stays stuck in `mutex_lock` from `/proc/vmallocinfo` `s_start` (`vmap_purge_lock`) for 15+ minutes while no thread
  shows a vmalloc/purge stack and the CPU is idle - a held or leaked lock is the best lead. `/proc/kcore` is absent, so the owner
  cannot be read.

The stalled dumpstate and high PSI remain separate leads. If another restart occurs, compare
the new watchdog stack and renderer service name with the Chrome failure above before pursuing kernel changes.

## Undo cheat sheet

| Change | Undo |
|---|---|
| Chrome renderer | Remove only `--javaless-renderers=disable` from `/data/local/chrome-command-line` (delete the file if otherwise unchanged), then restart Chrome. This can bring back the watchdog failure. |
| Patched `boot` | Reflash the saved original `boot` image from OrangeFox (`dd` to `/dev/block/by-name/boot`). |
| `sf-fix` | Rename `sf-fix.rc` on `odmfix`, reboot. |
| `muse-audio` | Rename `muse-audio.rc` on `odmfix`, reboot. |
| Disabled packages | `debloat/revert.sh`, `debloat/revert2.sh`. |
