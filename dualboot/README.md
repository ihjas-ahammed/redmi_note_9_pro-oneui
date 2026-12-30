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

**Now testing** (six real starts on 2026-12-30. The last one reached Cheip's welcome screen; holding Power for 5 s restarts the phone)
- Before that, about 10-12 s after the start a CPU core died without a word, then others followed, even when only the ramdisk runs. Not the cause: deep sleep,
  the modem, sound, camera and other modules, or chips dropping their power (`deferred_probe_timeout=-1`, `hold_sync_state` stay for now).
- Main suspect: the touch driver. Its first two tries to load the firmware always failed, and each freeze came when the third one started.
  Now a module, with fixes in `files/touch-fixes.patch` (it freed memory the wrong way), loaded by `chips.start`.
- Also held back until the interface has run for 30 s: CPU speed changes and storage power saving. CPU sleep is off (`cpuidle.off=1`).
- `files/cores.c` finds the core that stops and crashes the kernel at once, so the log has the last things each core did.
- plymouthd turns the kernel log off, so silence in an older log means nothing. `guard` turns it on again.
- "userdata did not mount": One UI had been cut off while starting, so its last files were only in f2fs's journal, and the kernel crashed on
  `norecovery` then. Fixed by `files/read-after-hard-restart.patch`; `test-vm.sh` now starts from such a disk every time.
- `files/extra/` is copied over the root at start, so small changes need only a new `recovery`, not a new `root.sqfs`.
- Flashing during animations: with the CPU drawing, Cheip draws straight into the picture on screen, and on this phone every half-drawn frame shows.
  `SLINT_DRM_FLIP=1` in `shell.env` makes it draw on a hidden picture and swap (not seen on the phone yet; screenshots can't show it).
- Too bright: the panel driver left out the vendor's setup and used the outdoor level. `files/panel-setup.patch` and the dts set both like One UI.
- The GPU is off (`&gpu` in the dts, `gpu-ui-off`): the CPU draws the interface.
- `chips.conf` keeps the modem, sound, camera, video, Bluetooth and Wi-Fi drivers back. `chips.start` loads them one by one after 30 seconds and
  writes each name to the log first; touch, CPU speed and storage power saving come first in that list, then the USB link.
- Touch: `ft8756-spi` found the chip but could not start its firmware ("Chip ID mismatch"). A fix is in the patch above, not tried on the phone yet.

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
