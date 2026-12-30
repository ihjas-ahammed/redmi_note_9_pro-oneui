#!/bin/bash
# [TRY=time|freeze|core|off|keep] [NOIMG=1] test-vm.sh BUILD [seconds]: starts recovery.img's kernel and ramdisk in QEMU with a made-up phone disk, then checks that the
# disk did not change by one byte outside data.img. A Cortex-A76 like the phone's: with
# QEMU's newest CPU, its own bug crashed the kernel at times. It also checks one way back to One UI: hold Volume Up to stay, then
# hold Power (no TRY); the time limit (time); the watchdog, with guard killed (freeze); a CPU core that stops (core);
# powering off when something hangs (off); that changes are still there in the second start (keep). NOIMG: without data.img.
# All in BUILD/vm/. The real screen, touch, Wi-Fi and dtbo need the phone.
set -e
B=$(cd "$1" && pwd); T=${2:-150}; V=$B/vm/${TRY:-power}$NOIMG; P=$B/linux/arch/arm64/boot
rm -rf "$V"; mkdir -p "$V/files/cheip" "$V/files/media"
cp "$B/root.sqfs" "$B/root.sha256" "$B/more.sqfs" "$B/more.sha256" "$V/files/cheip/"; echo "do not touch" > "$V/files/media/photo"
mkdir "$V/files/cheip/wifi"; printf '[connection]\nid=Made up\ntype=wifi\n\n[wifi]\nmode=infrastructure\nssid=Made up\n\n[wifi-security]\nkey-mgmt=wpa-psk\npsk=not-a-real-one\n' > "$V/files/cheip/wifi/1.nmconnection"
# the file system starts smaller than its file, as after grow-img.sh
[ -n "$NOIMG" ] || { truncate -s 300M "$V/ext4"; mkfs.ext4 -q "$V/ext4" 200M; cp --sparse=never "$V/ext4" "$V/files/cheip/data.img"; rm "$V/ext4"; }
ssh-keygen -q -t ed25519 -N "" -f "$V/key"; mkdir "$V/files/cheip/remote"; cp "$V/key.pub" "$V/files/cheip/remote/authorized_keys"; echo "{}" > "$V/files/cheip/remote/tailscaled.state"
[ -z "$DAMAGE" ] || printf x | dd of="$V/files/cheip/root.sqfs" bs=1 seek=5000000 conv=notrunc 2>/dev/null

truncate -s 0 "$V/data.img" "$V/disk.img"; truncate -s 3G "$V/data.img"; truncate -s 3200M "$V/disk.img"
mkfs.f2fs -q -O encrypt,extra_attr,project_quota,quota,verity,casefold -C utf8 "$V/data.img" >/dev/null
sload.f2fs -f "$V/files" "$V/data.img" >/dev/null
sgdisk -n 1:2048:+1M -c 1:misc -n 2:0:+2M -c 2:modemst1 -n 3:0:+3G -c 3:userdata "$V/disk.img" >/dev/null
off=$(sgdisk -i 3 "$V/disk.img" | sed -n 's/^First sector: \([0-9]*\).*/\1/p')
dd if="$V/data.img" of="$V/disk.img" bs=1M seek=$((off * 512)) oflag=seek_bytes conv=notrunc,sparse status=none; rm "$V/data.img"
unpack_bootimg --boot_img "$B/recovery.img" --out "$V/boot" >/dev/null # what the phone would really load
# the phone's bootloader puts every kernel 0x80000 into its memory; QEMU does it only if the header asks for it
gunzip < "$V/boot/kernel" > "$V/boot/Image"; printf '\0\0\10\0\0\0\0\0' | dd of="$V/boot/Image" bs=1 seek=8 conv=notrunc status=none
# only in the VM: put Cheip's own log and the running programs in the log
rm -rf "$V/x"; mkdir -p "$V/x/extra/etc/local.d"
# no GPU here: Mesa's simplest software one draws, the faster one needs minutes to start in QEMU
mkdir -p "$V/x/extra/var/lib/cheip"; (cat "$(dirname "$0")/files/extra/var/lib/cheip/shell.env"; echo "export GALLIUM_DRIVER=softpipe") > "$V/x/extra/var/lib/cheip/shell.env"
cat > "$V/x/extra/etc/local.d/vm.start" <<'X'
#!/bin/sh
[ "@TRY@" != core ] || ( sleep 5; echo "<2>core 2 blocked" > /dev/kmsg; taskset 4 chrt -f 50 sh -c "while :; do :; done" ) &
[ "@TRY@" != freeze ] || ( sleep 5; echo "guard killed at $(cut -d. -f1 /proc/uptime) s" > /dev/ttyAMA0; killall -9 guard ) &
[ "@TRY@" != off ] || ( printf '#!/bin/sh\nsleep 200\n' > /etc/local.d/zz-hang.stop; chmod 755 /etc/local.d/zz-hang.stop; sleep 60; echo "power off at $(cut -d. -f1 /proc/uptime) s" > /dev/ttyAMA0; poweroff ) &
[ "@TRY@" != keep ] || { [ -e /etc/kept ] && echo "=== KEPT: $(cat /etc/kept)" > /dev/ttyAMA0 || { echo "a change" > /etc/kept; sync; }; }
( sleep 25; echo "=== storage"; mount | grep -E " / |dm-"; ls -la /var/log/starts; head -c 300 /var/log/starts/1; ps | grep -E "dropbear|tailscale|call-sound"; tail -n 5 /var/log/tailscaled.log; rc-status -a | grep -vE "stopped"; echo "=== shell log"; tail -n 60 /var/log/cheip-shell.log; echo "=== programs"; ps -o pid,user,rss,args | grep -v '\[' | cut -c1-120
  echo "=== guard"; dmesg | grep guard:; echo "=== memory"; free -m; echo "=== disks"; for d in /dev/vd*; do echo "$d ro=$(blockdev --getro $d)"; done; dmesg | tail -n 15; sleep 45; echo "=== chips"; dmesg | grep "chips[:|]"; echo "=== calls $(dmesg | grep -c "calling .*init")"; sysctl kernel.panic; echo "=== end" ) > /dev/ttyAMA0 2>&1 &
X
sed -i "s/@TRY@/$TRY/" "$V/x/extra/etc/local.d/vm.start"; chmod 755 "$V/x/extra/etc/local.d/vm.start"
sed 's/sleep 20/sleep 4/' "$(dirname "$0")/files/extra/etc/local.d/chips.start" > "$V/x/extra/etc/local.d/chips.start"; chmod 755 "$V/x/extra/etc/local.d/chips.start"
(cd "$V/x" && find . -mindepth 1 | cpio -o -H newc -R 0:0 --quiet | gzip) >> "$V/boot/ramdisk"

# One UI cut off by a hard restart: its last saved files are only in f2fs's journal. Cheip must still start, without touching them.
mkdir -p "$V/cut/bin"; cp "$B/bb/busybox.static" "$V/cut/bin/busybox"; mkdir "$V/cut/dev"; cp "$B/pack/rd/bin/blocks" "$V/cut/bin/"; mknod "$V/cut/dev/console" c 5 1
cat > "$V/cut/init" <<'X'
#!/bin/busybox sh
b=/bin/busybox; $b mkdir /d /proc; $b mount -t devtmpfs none /dev; $b mount -t proc none /proc
$b mount -t f2fs /dev/vda3 /d && $b sync && $b dd if=/dev/urandom of=/d/media/photo bs=4k count=8 conv=fsync,notrunc && { [ ! -e /d/cheip/data.img ] || /bin/blocks map /d/cheip/data.img | $b sed "s/^/MAP /"; echo "CUT OFF"; }
echo b > /proc/sysrq-trigger
X
chmod 755 "$V/cut/init"; (cd "$V/cut" && find . | cpio -o -H newc -R 0:0 --quiet | gzip) > "$V/cut.gz"
timeout 60 qemu-system-aarch64 -M virt,gic-version=3 -cpu cortex-a76 -smp 2 -m 2G -display none -serial "file:$V/cut.log" -kernel "$V/boot/Image" -initrd "$V/cut.gz" \
  -append "console=ttyAMA0 sysrq_always_enabled" -drive "file=$V/disk.img,format=raw,if=none,id=d" -device virtio-blk-pci,drive=d -no-reboot || true
grep -q "CUT OFF" "$V/cut.log" || { echo "could not prepare the disk"; exit 1; }
fingerprint() { python3 - "$V/disk.img" "$V/cut.log" "$off" <<'P'
import hashlib, sys
skip = sorted((int(f) + int(sys.argv[3]), int(n)) for _, _, n, f in (l.split() for l in open(sys.argv[2], errors='replace') if l.startswith('MAP ')))
h = hashlib.sha256(); at = 0
with open(sys.argv[1], 'rb') as f:
    for start, n in skip + [(None, 0)]:
        f.seek(at * 512); left = (start - at) * 512 if start is not None else 1 << 60
        while left and (b := f.read(min(left, 1 << 20))): h.update(b); left -= len(b)
        if start is not None: at = start + n
print(h.hexdigest(), sum(n for _, n in skip) // 2048, 'MB left out')
P
}
before=$(fingerprint); echo "data.img: ${before#* }"
ok=0
for n in "" $([ "$TRY" != keep ] || echo 2); do
rm -f "$V/mon"
timeout $((T + 30)) qemu-system-aarch64 -M virt,gic-version=3 -cpu cortex-a76 -smp 4 -m 4G -display none -serial "file:$V/log$n" \
  -kernel "$V/boot/Image" -initrd "$V/boot/ramdisk" -append "console=tty0 console=ttyAMA0 panic=15 watchdog.open_timeout=60 deferred_probe_timeout=-1 hold_sync_state cpuidle.off=1 ftrace_dump_on_oops trace_buf_size=8k trace_event=sched:sched_switch,irq:irq_handler_entry,workqueue:workqueue_execute_start,power:cpu_frequency log_buf_len=1M printk.devkmsg=on loglevel=6 back=$(case ${TRY:-power} in time) echo 60 ;; keep) echo 115 ;; *) echo 600 ;; esac)" \
  -drive "file=$V/disk.img,format=raw,if=none,id=d" -device virtio-blk-pci,drive=d \
  -device virtio-gpu-pci,xres=360,yres=800 -device virtio-tablet-pci -device virtio-keyboard-pci -device i6300esb -action watchdog=reset -qmp "unix:$V/mon,server,nowait" -no-reboot &
mkdir -p "$V/shots"
sleep 3; python3 - "$V/mon" "$V/shots" "$T" "$TRY" <<'P' || ok=1
import json, socket, sys, time
s = socket.socket(socket.AF_UNIX); s.connect(sys.argv[1]); f = s.makefile('r'); f.readline(); t0 = time.time()
end = int(sys.argv[3]); why = []
def now(): return time.time() - t0
def q(cmd, **a):
    s.send(json.dumps({'execute': cmd, 'arguments': a}).encode())
    while 'event' in (r := json.loads(f.readline())): why.append(r)
    if 'error' in r: print(cmd, r['error'])
def at(x, y): q('input-send-event', events=[{'type': 'abs', 'data': {'axis': a, 'value': int(v * 32767)}} for a, v in (('x', x), ('y', y))])
def press(d): q('input-send-event', events=[{'type': 'btn', 'data': {'down': d, 'button': 'left'}}])
def key(k, d): q('input-send-event', events=[{'type': 'key', 'data': {'down': d, 'key': {'type': 'qcode', 'data': k}}}])
def swipe():
    at(.5, .9); press(True)
    for i in range(12): at(.5, .9 - i * .06); time.sleep(.05)
    press(False)
def shot(): q('screendump', filename=f'{sys.argv[2]}/{int(now()):03}.png', format='png')
def stay(): key('volumeup', True); time.sleep(4); key('volumeup', False)
todo = [] if sys.argv[4] else [(30, stay), (end - 60, swipe), (end - 30, swipe)]
held = 0
try:
    q('qmp_capabilities')
    while now() < end + 30:
        if todo and now() > todo[0][0]: todo.pop(0)[1]()
        if not sys.argv[4] and not held and now() > end: shot(); held = now(); key('power', True)
        if not held and int(now()) % 8 == 0: shot()
        q('query-status'); time.sleep(1 if not held else .2)
    print('did NOT restart by itself'); q('quit'); sys.exit(1)
except (BrokenPipeError, ConnectionResetError, json.JSONDecodeError):
    try: why += [json.loads(l) for l in f if l.strip()]
    except OSError: pass
    print(f'restarted by itself at {now():.0f} s' + (f', {now() - held:.1f} s after Power went down' if held else ''), [(e['event'], e.get('data')) for e in why if e.get('event') in ('WATCHDOG', 'SHUTDOWN')])
    if not sys.argv[4] and not held: print('CRASHED before Power was held'); sys.exit(1)
P
wait || true
done
[ "$TRY" != keep ] || grep "=== KEPT" "$V/log2" || { echo "changes were LOST"; ok=1; }
[ "$before" = "$(fingerprint)" ] && echo "disk: unchanged" || { echo "disk: CHANGED"; exit 1; }
exit $ok
