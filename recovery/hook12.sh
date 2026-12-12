#!/system/bin/sh
# OrangeFox hook: Wi-Fi + adb over Wi-Fi from the package in this recovery image.
# Disable with: touch /cache/wifiadb/disabled
for i in $(seq 1 20); do grep -q " /cache " /proc/mounts && break; sleep 1; done
[ -f /cache/wifiadb/disabled ] && exit 0
[ -f /system/etc/wifiadb.tgz ] || exit 0
rm -rf /wifiadb; mkdir -p /wifiadb
/sbin/busybox tar -xzf /system/etc/wifiadb.tgz -C / || exit 1
exec /system/bin/sh /wifiadb/run.sh
