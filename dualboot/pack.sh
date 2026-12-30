#!/bin/bash
# pack.sh BUILD [recovery]: "recovery" leaves root.sqfs as it is. BUILD has linux/ (compiled), img/ (after setup-root.sh) and bb/busybox.static. Makes recovery.img and root.sqfs.
set -e
B=$(cd "$1" && pwd); F=$(cd "$(dirname "$0")" && pwd)/files; A=$B/linux/arch/arm64/boot; W=$B/pack
FW=$B/img/usr/lib/firmware
rm -rf "$W"; mkdir -p "$W/rd/bin" "$W/rd/usr/lib/firmware"

cp "$B/bb/busybox.static" "$W/rd/bin/busybox"; ln -s busybox "$W/rd/bin/sh"
make -s -C "$B/linux" ARCH=arm64 LLVM=1 headers
for p in guard cores blocks; do clang --target=aarch64-linux-gnu -Os -Wall -Wno-unused-result -static -nostdlib -fuse-ld=lld -isystem "$B/linux/usr/include" -include "$B/linux/tools/include/nolibc/nolibc.h" -o "$W/rd/bin/$p" "$F/$p.c"; done
install -m755 "$F/init" "$W/rd/init"; ln -s usr/lib "$W/rd/lib"; cp -r "$F/extra" "$W/rd/extra"; install -Dm644 "$B/linux/drivers/input/touchscreen/ft8756.ko" "$W/rd/extra/usr/lib/cheip/ft8756.ko"; llvm-strip -g "$W/rd/extra/usr/lib/cheip/ft8756.ko"
rm -rf "$W/cam"; cp -r "$F/camera" "$W/cam"; make -s -C "$B/linux" ARCH=arm64 LLVM=1 M="$W/cam" modules; install -m644 "$W/cam/miatoll_camera.ko" "$W/rd/extra/usr/lib/cheip/"; llvm-strip -g "$W/rd/extra/usr/lib/cheip/miatoll_camera.ko"
rm -rf "$W/voice"; cp -r "$F/voice" "$W/voice"; make -s -C "$B/linux" ARCH=arm64 LLVM=1 M="$W/voice" modules; install -m644 "$W/voice/q6call.ko" "$W/rd/extra/usr/lib/cheip/"; llvm-strip -g "$W/rd/extra/usr/lib/cheip/q6call.ko"
rm -rf "$W/bat"; cp -r "$F/battery" "$W/bat"; make -s -C "$B/linux" ARCH=arm64 LLVM=1 M="$W/bat" modules; llvm-strip -g "$W/bat/qcom_qg.ko"; Q=lib/modules/6.14.7-sm7125+/kernel/drivers/power/supply; mkdir -p "$W/rd/extra/usr/$Q"; zstd -qf "$W/bat/qcom_qg.ko" -o "$W/rd/extra/usr/$Q/qcom_qg.ko.zst"
C=lib/modules/6.14.7-sm7125+/kernel/drivers/media/platform/qcom/camss/qcom-camss.ko; mkdir -p "$W/rd/extra/usr/${C%/*}" # newer than root.sqfs: camera-cphy.patch
cp "$B/linux/${C#*kernel/}" "$W/camss.ko"; llvm-strip -g "$W/camss.ko"; zstd -qf "$W/camss.ko" -o "$W/rd/extra/usr/$C.zst"
mkdir -p "$W/rd/extra/usr/lib/firmware"; cp "$B"/camera/cam-*.bin "$W/rd/extra/usr/lib/firmware/" # made by camera-tables.py from the phone's own files
mkdir -p "$W/e2"; tar xzf "$B"/apkcache/e2fsprogs-extra-*.apk -C "$W/e2" usr/sbin/resize2fs 2>/dev/null; install -Dm755 "$W/e2/usr/sbin/resize2fs" "$W/rd/extra/usr/lib/cheip/resize2fs" # setup-root.sh made the image's own a dummy
# Refresh older root images whose OpenRC script locks cheip-data after mount.
install -Dm755 "$F/lock-storage.initd" "$W/rd/extra/etc/init.d/lock-storage"
chmod 755 "$W/rd/extra/etc/local.d/"* "$W/rd/extra/etc/init.d/"*
mkdir -p "$W"/rd/{proc,sys,dev}; mknod "$W/rd/dev/console" c 5 1; mknod "$W/rd/dev/null" c 1 3
cp "$FW"/focaltech_ts_fw_huaxing.bin* "$W/rd/usr/lib/firmware/" # the touch driver asks for it at once
(cd "$W/rd" && find . | cpio -o -H newc -R 0:0 --quiet | gzip -9) > "$W/ramdisk.gz"

# The bootloader must find an overlay for this board in the recovery image, or it takes One UI's. This one changes nothing.
cat > "$W/overlay.dts" <<'X'
/dts-v1/;
/plugin/;
/ {
	qcom,msm-id = <443 0>;
	qcom,board-id = <0x40022 1>;
	fragment@0 { target = <&soc>; __overlay__ { second-system = "1"; }; }; // by label: this bootloader refuses target-path
};
X
dtc -q -@ -I dts -O dtb -o "$W/overlay.dtbo" "$W/overlay.dts"
python3 - "$W/overlay.dtbo" "$W/dtbo.img" <<'P'
import struct, sys
d = open(sys.argv[1], 'rb').read()
head = struct.pack('>8I', 0xd7b7ab1e, 64 + len(d), 32, 32, 1, 32, 4096, 0)
open(sys.argv[2], 'wb').write(head + struct.pack('>8I', len(d), 64, 0, 0, 0, 0, 0, 0) + d)
P
cp "$A/dts/qcom/sm7125-xiaomi-excalibur-huaxing.dtb" "$W/board.dtb"
fdtoverlay -i "$W/board.dtb" -o "$W/merged.dtb" "$W/overlay.dtbo"

mkdir -p "$W/py/gki"; echo "def generate_gki_certificate(*a, **k): raise NotImplementedError" > "$W/py/gki/generate_gki_certificate.py" # Ubuntu's package forgot it
PYTHONPATH=$W/py mkbootimg --header_version 2 --pagesize 4096 --base 0 --kernel_offset 0x8000 --ramdisk_offset 0x1000000 --tags_offset 0x100 --dtb_offset 0x1f00000 \
  --os_version 99.87.36 --os_patch_level 2099-12 \
  --kernel "$A/Image.gz" --ramdisk "$W/ramdisk.gz" --dtb "$W/board.dtb" --recovery_dtbo "$W/dtbo.img" \
  --cmdline "console=tty0 loglevel=5 panic=15 watchdog.open_timeout=60 deferred_probe_timeout=-1 hold_sync_state cpuidle.off=1 cpufreq.default_governor=userspace ftrace_dump_on_oops trace_buf_size=8k log_buf_len=1M printk.devkmsg=on pstore.compress=none pstore.kmsg_bytes=1500000 consoleblank=0 clk_ignore_unused pd_ignore_unused" -o "$B/recovery.img"
[ "$(stat -c %s "$B/recovery.img")" -le 134217728 ] || { echo "recovery.img is over 128 MB"; exit 1; }

[ "$2" = recovery ] && exit 0

rm -f "$B/root.sqfs"
mksquashfs "$B/img" "$B/root.sqfs" -comp zstd -Xcompression-level 15 -b 256K -noappend -quiet -no-progress -e dev/* proc/* sys/* var/cache/apk/*
(cd "$B" && sha256sum root.sqfs > root.sha256)
ls -l "$B/recovery.img" "$B/root.sqfs"
