#!/bin/bash
# setup-root.sh ROOT: turns the installed packages into our image. ROOT holds the apk packages and the kernel modules.
set -e
R=$1; F=$(cd "$(dirname "$0")" && pwd)/files
in_root() { chroot "$R" /usr/bin/env PATH=/usr/bin:/usr/sbin:/bin:/sbin "$@"; }

# not wanted: resizing the disk, the developer's login key, Lumia helpers, Telegram calls and the video downloader
rm -f "$R"/usr/bin/{growpart,resize2fs,deno,node} "$R"/usr/sbin/{growpart,resize2fs} "$R"/usr/share/cheip/claude-dev.pub
rm -rf "$R"/usr/libexec/cheip-calls* "$R"/usr/lib/python3*/site-packages/yt_dlp* "$R"/usr/bin/yt-dlp
for f in growpart resize2fs; do printf '#!/bin/sh\nexit 1\n' > "$R/usr/bin/$f"; chmod 755 "$R/usr/bin/$f"; done
mkdir -p "$R/var/lib/cheip"; touch "$R/var/lib/cheip/grown"
printf '#!/bin/sh\nexit 0\n' > "$R/usr/libexec/cheip/cheip-bootfix"

# the root is in RAM: nothing to check or remount
: > "$R/etc/fstab"
for s in fsck root; do printf '#!/sbin/openrc-run\nstart() { return 0; }\n' > "$R/etc/init.d/$s"; done

in_root id cheip >/dev/null 2>&1 || in_root adduser -D -u 10000 -s /bin/sh cheip
in_root addgroup cheip wheel
echo "cheip:${CHEIP_PASSWORD:?}" | in_root chpasswd
echo "permit persist :wheel" > "$R/etc/doas.d/wheel.conf"; chmod 600 "$R/etc/doas.d/wheel.conf"
echo miatoll > "$R/etc/hostname"
sed -i 's/^tty\([0-9]\)::/#tty\1::/; s/^ttyS0::/#&/' "$R/etc/inittab"

# modem: Wi-Fi needs it running. -r keeps its calibration partitions unwritten, and they are locked too
echo 'rmtfs_avoid_writing="true"' > "$R/etc/conf.d/rmtfs"

install -m755 "$F/lock-storage.initd" "$R/etc/init.d/lock-storage"
cat > "$R/etc/local.d/ssh.start" <<'X'
#!/bin/sh
# login over the USB cable only: ssh cheip@172.16.42.1
( for i in $(seq 60); do ip -4 addr | grep -q 172.16.42.1/ && break; sleep 2; done
  exec dropbear -R -w -p 172.16.42.1:22 ) &
X
chmod 755 "$R/etc/local.d/ssh.start"; mkdir -p "$R/etc/dropbear"

find "$R/etc/runlevels" -type l -delete
add() { l=$1; shift; mkdir -p "$R/etc/runlevels/$l"; for s; do [ -e "$R/etc/init.d/$s" ] || { echo "no service $s"; exit 1; }; ln -s /etc/init.d/$s "$R/etc/runlevels/$l/$s"; done; }
add sysinit devfs dmesg udev udev-trigger udev-settle lock-storage
add boot modules sysctl hostname bootmisc
add default udev-postmount dbus rmtfs tqftpserv networkmanager bluetooth bluealsa cheip-usb cheip-shell cheip-bootcheck local
add shutdown killprocs mount-ro
