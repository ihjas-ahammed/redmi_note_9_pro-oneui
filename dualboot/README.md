# Cheip OS beside One UI

A second system on the Redmi Note 9 Pro Max. One UI stays as it is.

- `recovery` holds Cheip's kernel and startup program (15 MB). `boot`, `dtbo`, `super` and `userdata` are not touched.
- `/data/cheip/root.sqfs` (328 MB) and `root.sha256` hold the system. It is copied to RAM at start, so changes are lost on restart.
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

**Now testing** (eight real starts on 2026-12-30. The last ran 339 s until holding Power: every chip started, the GPU draws, a USB mouse works)
- The early freezes most likely came from the touch driver: after each failed try it freed memory the wrong way. None since that was fixed.
- Touch: with the vendor's start-up steps (read from OrangeFox's kernel) its loader now starts every time. The upload was then refused over a
  checksum: the driver compared 32752 bytes, but the chip's answer fits the first 32766, the size the vendor uses. `files/touch-fixes.patch` now does
  the same, tries again after 0.3 s, and loads the firmware again whenever the screen restarts (one chip). Not seen working on the phone yet.
- `init` loads touch about 3 s after the start and shows a green or red bar: TOUCH WORKS or NO TOUCH.
- Wi-Fi: its chip starts, not seen connected yet. `wifi-copy.sh` runs on the phone and copies One UI's saved networks to `/data/cheip/wifi` (not
  encrypted, only root reads it); `init` gives them to NetworkManager. Run it again after adding a network in One UI.
- Flashing during animations: fixed. With the CPU drawing, Cheip drew straight into the picture on screen. `SLINT_DRM_FLIP=1` in `shell.env` makes
  it draw on a hidden picture and swap.
- Too bright: the panel driver left out the vendor's setup and used the outdoor level. `files/panel-setup.patch` and the dts set both like One UI.
- The GPU is on (up to 750 MHz). After two crashes in a row Cheip draws with the CPU by itself; the file `/var/lib/cheip/gpu-ui-off`
  (in `files/extra`) forces that. `files/screen-without-gpu.patch` keeps the screen if the GPU does not start.
  Only a crash switches to the CPU, not a hang. `test-vm.sh` has no such GPU: it shows that the switch works, not that the GPU does.
- The camera buses are off in the dts: they only timed out, ten times a second.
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
3. `CHEIP_PASSWORD=... setup-root.sh img`, copy in the kernel modules, then `pack.sh BUILD`.
4. `test-vm.sh BUILD` starts it in QEMU and checks that the made-up phone disk did not change by one byte, and that it comes back by
   itself: holding Power, `TRY=time` and `TRY=freeze`.

The bootloader sends the phone to fastboot when it can't apply the overlay in the recovery image. It refuses `target-path` and empty overlays, so
`pack.sh` targets `&soc` by label.

Left out for size: Android apps, browser, Telegram calls, video downloader. Taken out because they could harm this phone: Cheip's partition resizing,
its boot file repair, and the developer's SSH key. Calls and mobile data are off for now.
