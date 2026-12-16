# Stereo Bluetooth audio on curtana

This fix applies to the Redmi running S911USQU8GZIF with the existing
[watch SCO policy](../../muse-bridge/audio/) and [bond storage fix](../bt-bonds/).
It was applied live on 16 Dec 2026 and installed for the next boot.

## Diagnosis

The phone recorded seven native Bluetooth crashes between 08:41 and 08:43
on Dec 16, plus one on Dec 14. All eight stopped at the same assertion in
`btif_a2dp_audio_interface.cc` line 303, `btAudio != nullptr`. Starting a
stereo session requested Samsung's ISehBluetoothAudioOffload service, which
this vendor image lacks. Restarting Bluetooth and reconnecting the stereo
device could repeat the crash. The CMF uses the separate Calls and BLE links.

The active Samsung audio policy also lacked A2DP outputs. The Redmi provides
the Android Bluetooth audio 2.0 HIDL service and software audio module.
The developer offload setting alone left the native offload flag set on
this build. Redirecting the service names alone produced a Parcel size
mismatch (24 bytes received, 28 expected) and no software audio client.

## Changes

* `policy.py` adds a bluetooth module with the three vendor stereo output
  routes to the existing watch policy. The original SCO ports stay intact.
* `build.py` targets only the exact library produced by bt-bonds. It selects
  software encoding at BtifAvSource initialization, maps four HIDL strings
  to Android 2.0 and adjusts the wire size and stride for PCM capabilities.
  The internal Samsung objects remain 28 bytes. The reader rejects
  non-PCM entries. This may cost additional CPU during music playback.
* `bt-software-audio.rc` runs after bt-bonds.rc in the same init directory.
  `bt-audio.sh` verifies hashes and builds a second temporary copy in /dev.
  It mounts the policy and library for this boot. A failed preflight leaves
  the previous fixes in place. No signed APEX, pairing key or vendor image
  is rewritten.

## Installation and checks

Install after booting with bt-bonds and muse-audio active. From the repo
root run `bash phone-fixes/bt-audio/install.sh` with root ADB connected.
The installer verifies the existing scripts, backs up odmfix in the sibling
backups directory and writes the init rule last. It refuses to replace an
existing installation. A live trial can supply the exact pre-audio
bt-bonds output as the optional input path. On the tested phone
`persist.bluetooth.a2dp_offload.disabled` was also set to true.

Host checks require Python Unicorn and the local bt-bonds build output.

```sh
python3 phone-fixes/bt-audio/build.py out/bt/patched.so out/bt
python3 phone-fixes/bt-audio/check.py out/bt/bt-audio.so
python3 phone-fixes/bt-bonds/check.py out/bt/bt-audio.so
```

After boot, run these checks before and after playing audio on the earbuds
with the CMF connected. Keep personal logs private.

```sh
adb shell 'logcat -d -s bt-bonds bt-audio | tail -10'
adb shell 'grep /bt-audio.so /proc/$(pidof com.android.bluetooth)/mountinfo'
adb shell 'dumpsys media.audio_policy | grep -E "Bt Sco Generic|BT A2DP"'
adb shell 'dumpsys bluetooth_manager | grep -aE "Bluetooth crashed|Bonded devices:|ConnectionState: STATE_"'
```

Live checks found the software client initialized, the native offload flag
cleared, all three output routes present, and the watch connected over both
classic Bluetooth and BLE. Samsung's Java dump still reports
`A2dpOffloadEnabled: true`. The ARM64 tests cover the actual native branch,
PCM reads and bond storage. At 19:29 the earbuds connected
while the watch remained connected on both links. The user confirmed music
playback. The phone reported 44.1 kHz stereo, an increasing frame count, no
underflows and zero Bluetooth crashes.

Run `bash phone-fixes/bt-audio/check-startup.sh` with the tested live overlays
active to rehearse startup. It checks the installed init files, removes
overlays only in an isolated mount namespace, uses synthetic storage metadata
and a private tmpfs, then runs both installed scripts against the stock
library and the watch policy. On Dec 16 this reproduced the live library
and policy hashes without restarting audio or Bluetooth. A separate read
of the read-only odmfix image confirmed all nine startup files on disk.
An actual reboot, init execution order and retention of both device pairings
across that reboot remain to be confirmed.

## Rollback

With a verified odmfix backup, use the same read-write and read-only
procedure as [bt-bonds](../bt-bonds/README.md#rollback) to move only
`/vendor/odm/etc/init/bt-software-audio.rc` outside the init directory.
On this phone the previous value of `persist.bluetooth.a2dp_offload.disabled`
was false. Restore it and reboot. Keep the bt-bonds files and storage intact.
