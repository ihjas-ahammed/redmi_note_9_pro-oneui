# Redmi Note 9 Pro / Pro Max (miatoll) — One UI 9 port fixes

Fixes and tooling for running the **One UI 9 (S23-based) port** on the Redmi Note 9 Pro Max
(`excalibur`, `miatoll` family, curtana vendor). Everything is done **without Magisk** and
**without modifying the ROM's system/vendor images**. Extra files are mounted at first stage
from small partitions, through `fstab` entries added to the boot ramdisk.

> Tested on one device (excalibur, Airtel India). Back up `boot`, `recovery` and `cust` before trying any of this.

## What works after these fixes

| Area | Status | How |
|---|---|---|
| Camera (all 4 sensors) | ✅ | Missing sensor/tuning blobs added from LineageOS, mounted over `/vendor/lib64/camera` |
| VoLTE (HD voice) | ✅ | Qualcomm IMS (`org.codeaurora.ims`) installed and bound instead of Samsung IMS |
| adb over Wi-Fi / localhost, survives reboot | ✅ | `persist.adb.tcp.port`, adb settings |
| Bixby, Galaxy Store | ✅ | odm `build.prop` reports SM-S911U / samsung, plus India CSC |
| Mic lag / TTS broken | ✅ | Disabled the Hi Bixby wake-up model, which crashed the audio HAL in a loop |
| Volume per app, beside the stock volume panel | ✅ | Own small app, see `app-volume/` |
| "Internal problem" dialog | ✅ hidden | `hide_error_dialogs` |
| AOD | ❌ off | Doesn't work well with this vendor |
| DeX | ❌ | Not possible on this hardware |
| Recovery with Wi-Fi + adb (no ROM needed) | ✅ | OrangeFox R12 + wifiadb package (see `recovery/`) |

## Layout

```
boot/         fstab.default (patched) and the original, for comparison
odm/etc/      contents added to the "odmfix" partition (mounted at /vendor/odm, so it is /odm)
  build.prop.overrides        model/brand/CSC spoof (odm props win: property_source_order=odm,...)
  permissions/                shared-library XMLs for the Qualcomm IMS framework jars (/odm/framework)
  sysconfig/allowed-preload-ims.xml   Samsung PackageManager allowlist (otherwise the app is skipped)
  init/imsqc.rc + imsqc.sh    binds Qualcomm IMS on every boot (disable: setprop persist.imsqc.off 1)
system_ext/   privapp-permissions for org.codeaurora.ims (goes in the "sxperm" copy of system_ext/etc/permissions)
recovery/     OrangeFox wifiadb scripts (Wi-Fi + adb in recovery, passwords read from the phone at runtime)
scripts/      fetch-blobs, build-ims-apk, make-partitions, fill-partitions, patch-boot, phone-settings
docs/         technical notes (VoLTE investigation)
app-volume/   App Volume: one slider per app beside the volume panel (see its README)
```

## Partitions used

| Name | Where | Size | Mounted at | Contents |
|---|---|---|---|---|
| `cust` | sda7 (unused by this ROM) | 1 GB | `/vendor/lib64/camera` | ROM camera libs + 8 sensor/tuning blobs |
| `odmfix` | logical, in super | 8 MB | `/vendor/odm` (= `/odm`) | ROM's odm/etc + overrides, IMS jars, sysconfig, init |
| `imsapp` | logical, in super | 8 MB | `/system_ext/priv-app/screenunderstanding` | Qualcomm `ims.apk` (+ JNI libs) |
| `sxperm` | logical, in super | 4 MB | `/system_ext/etc/permissions` | ROM's permissions + IMS privapp XML |

Every mount uses `nofail`, so if a partition is missing the phone still boots stock.

Why system_ext and not odm for the app: Android only grants framework privileged permissions
(MODIFY_PHONE_STATE, ...) to priv-apps on system / system_ext / product, not vendor or odm.

## Steps

1. `scripts/fetch-blobs.sh blobs`, then get the 3 framework jars from a LineageOS 22.2 miatoll zip (the script explains how).
2. `scripts/build-ims-apk.sh` to produce `out/imsapp/` (ims.apk with its JNI libs inside, re-signed).
3. In OrangeFox: `scripts/make-partitions.sh`, then `scripts/fill-partitions.sh`.
4. On the phone (root adb, booted): `scripts/patch-boot.sh` with the ROM's `boot.img`, then flash `boot-patched.img`.
5. Reboot, then run `scripts/phone-settings.sh`.

Check: `cmd phone ims get-ims-service -s 0 -c` should print `org.codeaurora.ims`, and a call should show
`ImsPhoneConnection ... callRadioTech: 14` in logcat.

## Rollback

- Flash the original `boot.img`: none of the extra partitions get mounted any more.
- VoLTE only: `setprop persist.imsqc.off 1` and reboot (Samsung IMS returns). Turn VoLTE off in settings, or calls will drop.
- Remove the logical partitions in OrangeFox: `lptools remove odmfix|imsapp|sxperm`.

## Not included

No proprietary binaries (camera blobs, ims.apk, Qualcomm jars/libs, Samsung or Xiaomi images) are stored here.
They are downloaded from their public LineageOS / TheMuppets sources by `scripts/fetch-blobs.sh`.

Credits: One UI port by @dizaxyz · LineageOS and TheMuppets for the miatoll blobs · OrangeFox Recovery.

## Performance

`odm/etc/perf.sh`, run at boot by `odm/etc/init/perf.rc` and applied twice because vendor scripts reset some values
(disable with `setprop persist.perf.off 1`):

- `db.log.slow_query_threshold=100000`: on this build, `-1` logs **every** SQLite query of every app (~800 lines/s).
- Verbose/debug log tags from the ROM's build.prop set to W; kernel printk errors only; global `persist.log.tag W`.
- `vm.watermark_scale_factor` 1 → 150: the ROM leaves a ~3 MB gap between the low and high watermarks, so kswapd
  spun at ~97% CPU and apps stalled in direct reclaim. With 150 it sits at 0%.
- `vm.swappiness` 160 → 100, `vfs_cache_pressure` 60, `bpf_jit_kallsyms` 0.
- System UI, Settings and the launcher compiled with `speed` (they ship as uncompiled `verify`).

Notes: PSI (`/proc/pressure/memory`) is not reliable on this 4.14 kernel: it reads ~95% even when idle.
The kernel has BPF JIT always on, and each app process start/exit JIT-allocates its seccomp filter. Heavy process
churn (the boot storm after a soft reboot, a full `bg-dexopt-job` while gaming) can stall process starts long enough
to trigger the system_server watchdog.

## Future plans

### Face unlock (not working yet)

The Face recognition page in Settings stays blank. What was tried and what was learned:

- **The front end is easy.** The Samsung face HAL `vendor.samsung.hardware.biometrics.face@3.0-service` (with its `face@2.0`/`face@3.0` libs, taken from a Galaxy A73 vendor) loads and registers on this phone when it is placed on `odmfix`:
  - binary in `/odm/bin/hw/` (label `hal_face_default_exec`)
  - libs in `/odm/lib` and `/odm/lib64`
  - init rc in `/odm/etc/init/`
  - VINTF fragment in `/odm/etc/vintf/manifest/`, which must list `@2.0` **and** `@3.0::ISehBiometricsFace/default` plus `android.hardware.biometrics.face@1.0::IBiometricsFace/default`
- **The engine is the blocker.** The HAL `dlopen`s `libFaceService.so`, which needs Samsung's matching engine and Samsung-signed trusted apps (TAs) in the secure world. Xiaomi's Qualcomm secure world will not load Samsung-signed TAs, so the stock engine cannot run here. Other ports that got face unlock working are Samsung-to-Samsung (for example, the A50 One UI 9 port), where the TAs already match.
- **Possible future route:** write a small replacement `libFaceService.so` (or a full face HAL) that matches faces on the normal CPU with an open model instead of in the TEE. It would work, but it would be weak security (photos could fool it) and would only count as a "convenience" biometric, so banking apps would not accept it.

### Touch lag when the phone is hot

This lag also happens on other ROMs, so it is not caused by One UI. The likely causes are thermal throttling of the CPU (which can be tuned, or helped with a touch boost) or the touch controller/panel behaving badly when hot (hardware). Next step: heat the phone under load while logging CPU frequency caps, thermal zones and raw `getevent` timing to tell the two apart.

Seen while it happened (1 Jan 2027, screen also showed a faint shadow of earlier pictures):
- The panel is `dsi_ft8756_huaxing_vid_display`, an LCD whose FocalTech FT8756 chip drives **both touch and display**, so one hot chip can cause both faults.
- CPU limits were not lowered (1.80 / 2.32 GHz, the maximum) and no cooling step was active on the CPU, so throttling did not cause it. Board sensors 42 to 43 °C, battery 39.7 °C.
- The touch chip raised interrupts without a touch in them (`fts_read_parse_touchdata:no touch point information`, 118 in 3.2 hours) and once sent abnormal data. Most came in groups while the battery was at 37 °C or more; but 34 more came half an hour later at 36 to 37 °C with the fault gone, so they are at most a weak sign of it.
- The kernel log had no display (DSI/SDE) error or underrun. Not done yet: a screenshot while the shadow shows. If the shadow is not in it, it is made by the panel.
- At the user's request, [cool mode](cmfwatch/phone-fixes/cool-mode/README.md) dims the screen to 10% and slows the CPU when many such fault taps come, until they stop.
