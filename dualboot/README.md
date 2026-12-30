# Cheip OS beside One UI

A second system on the Redmi Note 9 Pro Max. One UI stays as it is.

- `recovery` holds Cheip's kernel and startup program (15 MB). `boot`, `dtbo`, `super` and `userdata` are not touched.
- `/data/cheip/root.sqfs` (328 MB) and `root.sha256` hold the system. It is copied to RAM at start, so changes are lost on restart,
  installed apps too.
- `/data/cheip/more.sqfs` and `more.sha256` (18 MB, made by `more.sh`): programs on top of it: the camera library, the 4G calls helper, Console. To keep an
  app, name its package there. Without the file, or if it is damaged, the system starts without them.
- Internal storage is locked read-only before anything else, and `userdata` is only mounted `ro,norecovery`. **There is no backup: never make this
  writable without the user's explicit OK.**

**Start:** power off, then Volume Up + Power. Don't use `reboot recovery`: it leaves a request behind that starts Cheip again. A normal restart opens One UI.

**Ways back to One UI** (`files/guard.c`, started before anything else)
- Hold Power 5 seconds. If the software is dead, keep holding: after about 7 seconds the power chip restarts the phone by itself (seen working in
  fastboot, not yet with our kernel running).
- Do nothing: it restarts after 10 minutes. **Hold Volume Up 3 seconds to stay.**
- A frozen kernel, or one that stops during start-up, is restarted by the watchdog after 30 to 90 seconds (tested in QEMU only).

**If it fails:** it says why on screen and goes back after 5 minutes. A USB cable gives a serial console. The kernel log is then in One UI, until its next
restart: `/sys/fs/pstore/dmesg-ramoops-0` after a crash or restart (everything), `pmsg-ramoops-0` always (warnings).

**Now testing** (ten real starts on 2026-12-30. Wi-Fi, mobile data, the loudspeaker and the GPU work. Touch does not yet)
- The early freezes most likely came from the touch driver: after each failed try it freed memory the wrong way. None since that was fixed.
- Touch, all in `files/touch-fixes.patch`: the firmware is uploaded once and runs, and the chip sends an interrupt for each finger. But the 71-byte
  read of the fingers got only `03 03 03...`, which seems to mean "not ready"; short reads work. Compared with OrangeFox's driver, the same: interrupt on the
  falling edge, 62 bytes from register 1, checksum, layout (One UI's `fts_touch_point` shows it). Different: One UI's bus runs at 10 MHz, ours at 8. And the chip's
  very first answer began at byte 4, not 7, with a right checksum, which both drivers throw away. So the driver now looks for the answer everywhere and
  tries eight ways (`ft8756_ways`: without DMA, slower, 10 MHz, a pause after the command...), at the start and with the first fingers, logs all answers and
  uses the first with a right checksum.
- `init` loads touch about 3 s after the start and shows a green or red bar: TOUCH WORKS (a read had a right checksum) or NO TOUCH.
- Wi-Fi: `wifi-copy.sh` runs on the phone and copies One UI's saved networks to `/data/cheip/wifi` (not encrypted, only root reads it); `init` gives
  them to NetworkManager. Run it again after adding a network in One UI.
- Sound: Cheip has no sound server, so nothing switched the loudspeaker on. `miatoll-sound` does (it ends with a short tone), and
  `50-miatoll.conf` mixes all programs and adds the volume control the keys look for. 10 dB under the maximum: One UI's speaker protection is
  not there. Works. Headphones and microphones are not set up.
- Mobile network: `miatoll-sim` opens the SIM like Android's radio program does, then starts ModemManager. `mobile.nmconnection` has Airtel's
  access point. `rmtfs -r` and the storage lock keep the modem's own partitions unwritten. Mobile data works.
- Calls need VoLTE. `81voltd` (from Alpine) gives the modem the data link it signs in to the 4G calls service with; the log says `volte:` and the state.
  Sound in calls needs postmarketOS's q6voice kernel driver and `q6voiced`, not here yet. Not tried on the phone.
- Power off hung: the modem had stopped and the Wi-Fi driver waited for it forever, which also blocked `guard`'s restart. `wifi-first.stop` now takes
  Wi-Fi down first, and `guard` restarts the phone if a shutdown takes over 20 s, with a 4 s watchdog behind it.
- Flashing during animations: fixed. With the CPU drawing, Cheip drew straight into the picture on screen. `SLINT_DRM_FLIP=1` in `shell.env` makes
  it draw on a hidden picture and swap.
- Too bright: the panel driver left out the vendor's setup and used the outdoor level. `files/panel-setup.patch` and the dts set both like One UI.
- The GPU is on (up to 750 MHz). After two crashes in a row Cheip draws with the CPU by itself; the file `/var/lib/cheip/gpu-ui-off`
  (in `files/extra`) forces that. `files/screen-without-gpu.patch` keeps the screen if the GPU does not start.
  Only a crash switches to the CPU, not a hang. `test-vm.sh` has no such GPU: it shows that the switch works, not that the GPU does.
- Cameras: front (OV32A1Q), wide (GC8034) and macro (S5K5E9) are in the dts, wired like in One UI. `files/camera/miatoll_camera.c` drives the first two
  with the phone's own settings, which `camera-tables.py` takes from `/vendor/lib64/camera` (Xiaomi's, so not in git). Colours are not tuned. Not seen working yet.
  The main camera (S5KGW1) sends C-PHY, which this kernel's camera driver can't receive.
- `chips.conf` keeps the modem, sound, camera, video, Bluetooth and Wi-Fi drivers back. `chips.start` loads them one by one once the interface runs,
  Wi-Fi first, and writes each name to the log before. CPU sleep is off (`cpuidle.off=1`).
- `files/cores.c` finds a CPU core that stops and crashes the kernel at once, so the log has the last things each core did.
- plymouthd turns the kernel log off, so silence in an older log means nothing. `guard` turns it on again.
- "userdata did not mount": One UI had been cut off while starting, so its last files were only in f2fs's journal, and the kernel crashed on
  `norecovery` then. Fixed by `files/read-after-hard-restart.patch`; `test-vm.sh` now starts from such a disk every time.
- `files/extra/` is copied over the root at start, so small changes need only a new `recovery`, not a new `root.sqfs`.

**Back to OrangeFox:** write its saved image to `/dev/block/by-name/recovery` from One UI as root.

**Login:** `ssh cheip@172.16.42.1` over USB, with the password given to `setup-root.sh`. It is only in the image, not here.

## Build

1. Kernel: `sm7125-mainline/linux` tag `sm7125-6.14.7-r2`, postmarketOS's config plus `kernel.config`, `files/*.dts` in `arch/arm64/boot/dts/qcom/`
   (add its dtb to the Makefile), `DTC_FLAGS=-@`, and the patches in `files/`.
2. Packages: an arm64 root made with `apk.static` from postmarketOS, Alpine edge and Cheip's `ota/test` repositories, with `/dev` and `/proc` mounted.
3. `CHEIP_PASSWORD=... setup-root.sh img`, copy in the kernel modules, `camera-tables.py BLOBS BUILD/camera`, then `pack.sh BUILD` and `more.sh BUILD`.
   The password, the full kernel settings and the camera files are in the Drive folder that `../CLAUDE.md` names.
4. `test-vm.sh BUILD` starts it in QEMU and checks that the made-up phone disk did not change by one byte, and that it comes back by
   itself: holding Power, `TRY=time` and `TRY=freeze`. `TRY=off` powers off while something hangs.

The bootloader sends the phone to fastboot when it can't apply the overlay in the recovery image. It refuses `target-path` and empty overlays, so
`pack.sh` targets `&soc` by label.

Left out for size: Android apps, browser, Telegram calls, video downloader. Taken out because they could harm this phone: Cheip's partition resizing,
its boot file repair, and the developer's SSH key.
