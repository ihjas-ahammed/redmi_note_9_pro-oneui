#!/bin/bash
# test-vm.sh BUILD [seconds]: starts recovery.img's kernel and ramdisk in QEMU with a made-up phone disk, then checks that the
# disk did not change by one byte. Screenshot in BUILD/vm.png, log in BUILD/vm.log. The real screen, touch, Wi-Fi and dtbo need the phone.
set -e
B=$(cd "$1" && pwd); T=${2:-150}; V=$B/vm; P=$B/linux/arch/arm64/boot
mkdir -p "$V"; rm -rf "$V/files"; mkdir -p "$V/files/cheip" "$V/files/media"
cp "$B/root.sqfs" "$B/root.sha256" "$V/files/cheip/"; echo "do not touch" > "$V/files/media/photo"
[ -z "$DAMAGE" ] || printf x | dd of="$V/files/cheip/root.sqfs" bs=1 seek=5000000 conv=notrunc 2>/dev/null

truncate -s 0 "$V/data.img" "$V/disk.img"; truncate -s 3G "$V/data.img"; truncate -s 3200M "$V/disk.img"
mkfs.f2fs -q -O encrypt,extra_attr,project_quota,quota,verity,casefold -C utf8 "$V/data.img" >/dev/null
sload.f2fs -f "$V/files" "$V/data.img" >/dev/null
sgdisk -n 1:2048:+1M -c 1:misc -n 2:0:+2M -c 2:modemst1 -n 3:0:+3G -c 3:userdata "$V/disk.img" >/dev/null
off=$(sgdisk -i 3 "$V/disk.img" | sed -n 's/^First sector: \([0-9]*\).*/\1/p')
dd if="$V/data.img" of="$V/disk.img" bs=1M seek=$((off * 512)) oflag=seek_bytes conv=notrunc,sparse status=none; rm "$V/data.img"
before=$(sha256sum < "$V/disk.img")

unpack_bootimg --boot_img "$B/recovery.img" --out "$V/boot" >/dev/null # what the phone would really load
rm -f "$V/mon"
timeout $((T + 30)) qemu-system-aarch64 -M virt,gic-version=3 -cpu max,pauth-impdef=on -smp 4 -m 4G -display none -serial "file:$B/vm.log" \
  -kernel "$V/boot/kernel" -initrd "$V/boot/ramdisk" -append "console=tty0 console=ttyAMA0 panic=15 loglevel=6" \
  -drive "file=$V/disk.img,format=raw,if=none,id=d" -device virtio-blk-pci,drive=d \
  -device virtio-gpu-pci,xres=1080,yres=2400 -device virtio-tablet-pci -monitor "unix:$V/mon,server,nowait" -no-reboot &
sleep "$T"
printf 'screendump %s -f png\nquit\n' "$B/vm.png" | timeout 10 python3 -c '
import socket, sys, time
s = socket.socket(socket.AF_UNIX); s.connect(sys.argv[1])
for l in sys.stdin: s.send(l.encode()); time.sleep(3)' "$V/mon" || true
wait || true
[ "$before" = "$(sha256sum < "$V/disk.img")" ] && echo "disk: unchanged" || { echo "disk: CHANGED"; exit 1; }
