# Cheip OS beside One UI

A second system on the Redmi Note 9 Pro Max. One UI stays as it is.

- `recovery` holds Cheip's kernel and startup program (15 MB). `boot`, `dtbo` and `super` are not touched.
- `/data/cheip/root.sqfs` (312 MiB) is the system and `more.sqfs` (95 MiB on this build, made by `more.sh`) the programs on top: the camera library, the 4G calls helper,
  Console, Tailscale. Both are only read.
- `/data/cheip/data.img` (initially 10 GiB, ext4) keeps everything that changes: settings, files, installed apps. Made once by `make-img.sh` in One UI.
  After `grow-img.sh` extends the pinned image, Cheip checks and grows ext4 **before mounting it**. The original filesystem cannot
  grow online. On the 32 GiB image, `init` enables a 5 GiB swap file at priority 1, behind zRAM at priority 100.
  Without the data image, or with Volume Down held at the start, Cheip runs with changes in RAM only and says NOT SAVING CHANGES.
- **There is no backup of `userdata`. The user allowed exactly this one img to be written (30 Dec 2026), nothing else.** So `init` mounts `userdata`
  `ro,norecovery`, notes which blocks our three files have (`files/blocks.c`), closes it, and makes a block device of just these blocks (dm-linear).
  All physical partitions stay locked read-only. Recovery supplies the OpenRC storage lock so older root images leave only the mapped Cheip data device writable.
- One UI must not write to `data.img` after Cheip used it, only read: `mount -o ro,noload,loop`. The file is pinned, so f2fs does not move it, and the map is
  made fresh at each start. Never run `mke2fs` or `fallocate` on it: that moves its blocks.

**Start:** power off, then Volume Up + Power. Don't use `reboot recovery`: it leaves a request behind that starts Cheip again. A normal restart opens One UI.

**Ways back to One UI** (`files/guard.c`, started before anything else)
- Hold Power 5 seconds. If the software is dead, keep holding: after about 7 seconds the power chip restarts the phone by itself (seen working in
  fastboot, not yet with our kernel running).
- If Cheip does not come up: it restarts after 10 minutes. After the same shell process runs for a minute and the FT8756 input device is present, it stays on. Volume Up for 3 seconds also cancels the timer.
- A frozen kernel, or one that stops during start-up, is restarted by the watchdog after 30 to 90 seconds (tested in QEMU only).

**If it fails:** it says why on screen and goes back after 5 minutes. A USB cable gives a serial console. The kernel log is then in One UI, until its next
restart: `/sys/fs/pstore/dmesg-ramoops-0` after a crash or restart (everything), `pmsg-ramoops-0` always (warnings).

**Logs:** the whole kernel log of the last 9 starts is in `/var/log/starts` in `data.img` (1 is the newest, at most 3 s are lost).

**Remote help:** `remote.start` joins the owner's Tailscale as `cheip`, and dropbear answers `ssh root@cheip` with a key only, from there only. The login and
the public key are in `/data/cheip/remote`, the private key on the phone in `/data/local/tmp/cheip-ssh-key`. None of it belongs in git.

**Device checks, 30 Dec 2026.** Recovery `b0bc7c2a` reused the kernel from `0948655e`. The phone grew ext4 to 8,388,608 blocks
of 4096 bytes. A test file and both swap devices survived a second start. The earlier image locked the mapped data device once OpenRC started.
On this board the FT8756 interrupt is named `spi11.0`, so the startup check now reads the input device name.
If eudev exits during coldplug, OpenRC can retry after 10 seconds instead of waiting 120. Call sound still needs testing.

**Cheip Bridge.** The updated shell, helper and `more-libc.so` from the device kit are installed in the persistent overlay.
They survive a restart. For a fresh installation, use `shell.sh` then `more.sh` to include them in `more.sqfs`.
The helper fetches and verifies the pinned microG packages. The microG settings APK opened on the device. Open an APK in Files and choose Install. The first launch
can take longer while Android Runtime compiles the app. Use arm64-v8a or Java-only APKs. Translation support varies by app.

**Front camera.** The OV32A1Q has a two-byte chip ID and one-byte register values. Use the widths from the write table in
`camera-tables.py`. A two-byte write to 0x0100 sent zero to the stream-enable register, leaving the preview frozen.
The corrected table delivered 20 consecutive 1280×960 frames at 30 fps. Select the camera by sensor path because enumeration
order changes between probes. The installed override is `/usr/lib/firmware/updates/cam-ov32a1q.bin`; regenerate it too if
the table changes. Reboot after changing it. Live reloading CAMSS failed to reacquire the CSIPHY interrupt.

KVM: not possible, the log says that the CPUs start at EL1; Qualcomm's own hypervisor keeps EL2.

Before that:
- The early freezes most likely came from the touch driver: after each failed try it freed memory the wrong way. None since that was fixed.
- Touch, all in `files/touch-fixes.patch`: the firmware is uploaded once and runs, and the chip sends an interrupt for each finger. The log of run 10
  showed that without a pause after the 4 command bytes it answers late, or with the answer to an earlier command. With 100 us the fingers are in the right
  place, but the checksum is mostly wrong, and the driver threw them away. Now it pauses, and also takes an answer that makes sense (finger count, places
  on the screen). It looks again 100 ms after the last message, so a finger can't get stuck. `/sys/module/ft8756/parameters` changes pause and speed live.
- `init` loads touch about 3 s after the start and shows a green or red bar: TOUCH WORKS (a read had a right checksum) or NO TOUCH.
- Wi-Fi: `wifi-copy.sh` runs on the phone and copies One UI's saved networks to `/data/cheip/wifi` (not encrypted, only root reads it); `init` gives
  them to NetworkManager. Run it again after adding a network in One UI.
- Sound: Cheip has no sound server, so nothing switched the loudspeaker on. `miatoll-sound` does (it ends with a short tone), and
  `50-miatoll.conf` mixes all programs and adds the volume control the keys look for. 10 dB under the maximum: One UI's speaker protection is
  not there. Works. Headphones and microphones are not set up.
- Mobile network: `early-chips` starts the modem and the sound chip during start-up (before, they came one after another from 21 s on, connected at 80 s).
  `miatoll-sim` opens the SIM like Android's radio program does, then starts ModemManager. `mobile.nmconnection` has Airtel's
  access point. `rmtfs -r` and the storage lock keep the modem's own partitions unwritten. Mobile data works.
- Calls go out over 4G: `81voltd` (from Alpine) gives the modem the data link it signs in to the calls service with. No sound yet. `files/voice/q6call.c`
  passes commands to the sound chip's call services, and `call-sound` sends those of One UI's kernel in its order when a call starts, for the loudspeaker
  and the lower microphone. `call-sound start` tries it by hand; topologies and the session name can be set in the environment.
- Power off hung: the modem had stopped and the Wi-Fi driver waited for it forever, which also blocked `guard`'s restart. `wifi-first.stop` now takes
  Wi-Fi down first, and `guard` restarts the phone if a shutdown takes over 20 s, with a 4 s watchdog behind it.
- Flashing during animations: fixed. With the CPU drawing, Cheip drew straight into the picture on screen. `SLINT_DRM_FLIP=1` in `shell.env` makes
  it draw on a hidden picture and swap.
- Too bright: the panel driver left out the vendor's setup and used the outdoor level. `files/panel-setup.patch` and the dts set both like One UI.
- The GPU is on (up to 750 MHz). After two crashes in a row Cheip draws with the CPU by itself; the file `/var/lib/cheip/gpu-ui-off`
  (in `files/extra`) forces that. `files/screen-without-gpu.patch` keeps the screen if the GPU does not start.
  Only a crash switches to the CPU, not a hang. `test-vm.sh` has no such GPU: it shows that the switch works, not that the GPU does.
- Cameras: front (OV32A1Q), wide (GC8034) and macro (S5K5E9) are in the dts, wired like in One UI. `files/camera/miatoll_camera.c` drives the first two
  with the phone's own settings, which `camera-tables.py` takes from `/vendor/lib64/camera` (Xiaomi's, so not in git). Colours are not tuned.
  The main camera (S5KGW1) sends C-PHY: `files/camera-cphy.patch` teaches that to the kernel's camera driver, with One UI's register values. Its lens
  motor is not driven. In run 10 the first three were found, then the camera bus timed out again and again (`cci ... master 0 queue 1 timeout`), cause unknown.
- `chips.conf` keeps the modem, sound, camera, video, Bluetooth and Wi-Fi drivers back. `chips.start` loads all but the modem one by one once the interface runs,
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
   The phone’s private development kit contains the password, full kernel settings and camera files. See `../CLAUDE.md`.
4. On the phone, compare recovery readback with the built image before starting Cheip. Check `df -h /`, `/proc/swaps`, and
   the read-only flags under `/sys/class/block`. Only `cheip-data` should be writable among the three mappings. Verify
   `/dev/usable` after the shell has run for a minute, then confirm a test file survives a second boot.

The bootloader sends the phone to fastboot when it can't apply the overlay in the recovery image. It refuses `target-path` and empty overlays, so
`pack.sh` targets `&soc` by label.

The browser engine and Android translation layer are installed by `more.sh`. Taken out because they could harm this phone: Cheip's partition resizing,
its boot file repair, and the developer's SSH key.
