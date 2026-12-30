#!/bin/bash
# test-vm.sh BUILD [seconds]: starts recovery.img's kernel and ramdisk in QEMU with a made-up phone disk, then checks that the
# disk did not change by one byte. Screenshots in BUILD/shots, log in BUILD/vm.log. The real screen, touch, Wi-Fi and dtbo need the phone.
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
# only in the VM: put Cheip's own log and the running programs in vm.log
rm -rf "$V/x"; mkdir -p "$V/x/extra/etc/local.d"
cat > "$V/x/extra/etc/local.d/vm.start" <<'X'
#!/bin/sh
( sleep 45; echo "=== shell log"; tail -n 60 /var/log/cheip-shell.log; echo "=== programs"; ps -o pid,user,rss,args | grep -v '\[' | cut -c1-120
  echo "=== memory"; free -m; echo "=== disks"; for d in /dev/vd*; do echo "$d ro=$(blockdev --getro $d)"; done; dmesg | tail -n 15; echo "=== end" ) > /dev/ttyAMA0 2>&1 &
X
chmod 755 "$V/x/extra/etc/local.d/vm.start"
(cd "$V/x" && find . -mindepth 1 | cpio -o -H newc -R 0:0 --quiet | gzip) >> "$V/boot/ramdisk"
rm -f "$V/mon"
timeout $((T + 30)) qemu-system-aarch64 -M virt,gic-version=3 -cpu max,pauth-impdef=on -smp 4 -m 4G -display none -serial "file:$B/vm.log" \
  -kernel "$V/boot/kernel" -initrd "$V/boot/ramdisk" -append "console=tty0 console=ttyAMA0 panic=15 loglevel=6" \
  -drive "file=$V/disk.img,format=raw,if=none,id=d" -device virtio-blk-pci,drive=d \
  -device virtio-gpu-pci,xres=1080,yres=2400 -device virtio-tablet-pci -qmp "unix:$V/mon,server,nowait" -no-reboot &
rm -rf "$B/shots"; mkdir "$B/shots"
sleep 3; python3 - "$V/mon" "$B/shots" "$T" <<'P' || true
import json, socket, sys, time
s = socket.socket(socket.AF_UNIX); s.connect(sys.argv[1]); f = s.makefile('r'); f.readline(); t0 = time.time()
def q(cmd, **a):
    s.send(json.dumps({'execute': cmd, 'arguments': a}).encode())
    while 'event' in (r := json.loads(f.readline())): pass
    if 'error' in r: print(cmd, r['error'])
def at(x, y): q('input-send-event', events=[{'type': 'abs', 'data': {'axis': a, 'value': int(v * 32767)}} for a, v in (('x', x), ('y', y))])
def press(d): q('input-send-event', events=[{'type': 'btn', 'data': {'down': d, 'button': 'left'}}])
def swipe():
    at(.5, .9); press(True)
    for i in range(12): at(.5, .9 - i * .06); time.sleep(.05)
    press(False)
q('qmp_capabilities'); end = int(sys.argv[3]); swipes = [end - 60, end - 30]
while (now := time.time() - t0) < end:
    q('screendump', filename=f'{sys.argv[2]}/{int(now):03}.png', format='png')
    if swipes and now > swipes[0]: swipes.pop(0); swipe()
    time.sleep(8)
q('quit')
P
wait || true
[ "$before" = "$(sha256sum < "$V/disk.img")" ] && echo "disk: unchanged" || { echo "disk: CHANGED"; exit 1; }
