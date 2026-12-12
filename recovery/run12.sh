#!/system/bin/sh
# wifiadb v12 - self-contained in the recovery ramdisk (/wifiadb). Needs no ROM:
# uses only the firmware partitions (modem, dsp, persist) + files in this package.
# Daemons run in a private mount namespace with tmpfs over /data/vendor.
P=/wifiadb
L=/tmp/wifiadb
C=/cache/wifiadb            # optional: networks override, disabled flag, autoreboot (tests), log copy
BB=/sbin/busybox
mkdir -p $L
savelogs() { if grep -q " /cache " /proc/mounts; then mkdir -p $C && cp $L/* $C/ 2>/dev/null; sync; fi; }
fail() {
  set +x; echo "FAIL: $*"
  for p in wpa_supplicant cnss-daemon rmt_storage tftp_server pd-mapper qrtr-ns; do pkill -f "$P/bin/$p"; done
  dmesg > $L/dmesg.txt; logcat -d > $L/logcat.txt 2>&1; savelogs
  if [ -f $C/autoreboot ]; then rm -f $C/autoreboot; sync; sleep 2; reboot; fi
  exit 1
}
if [ "$1" != "inner" ]; then
  exec >$L/log.txt 2>&1
  echo "== start $(date)"; set -x
  setenforce 0
  mkdir -p /vendor/firmware_mnt /vendor/dsp /mnt/vendor/persist
  grep -q " /vendor/firmware_mnt " /proc/mounts || mount -t vfat -o ro,shortname=lower,uid=1000,gid=1000,dmask=227,fmask=337 /dev/block/bootdevice/by-name/modem /vendor/firmware_mnt || fail "mount modem"
  grep -q " /vendor/dsp " /proc/mounts || mount -t ext4 -o ro /dev/block/bootdevice/by-name/dsp /vendor/dsp
  grep -q " /mnt/vendor/persist " /proc/mounts || mount -t ext4 -o ro /dev/block/bootdevice/by-name/persist /mnt/vendor/persist
  ls /vendor/firmware_mnt/image/modem.mdt /vendor/firmware_mnt/image/*.jsn || fail "no modem firmware"
  # vendor files shipped in the package (copied from LineageOS vendor)
  mkdir -p /vendor/firmware/wlan/qca_cld /vendor/etc/wifi
  cp $P/vendor/etc_wifi/* /vendor/etc/wifi/
  cp $P/vendor/qca_cld/* /vendor/firmware/wlan/qca_cld/
  cp $P/vendor/ipa/ipa_fws.* /vendor/firmware/
  chmod 644 /vendor/etc/wifi/* /vendor/firmware/wlan/qca_cld/* /vendor/firmware/ipa_fws.*
  rm -rf /vendor/rfs; cp -a $P/vendor/rfs /vendor/rfs || fail "rfs"
  echo 1 > /dev/ipa
  for i in $(seq 1 15); do grep -q ONLINE /sys/bus/msm_subsys/devices/subsys3/state && break; sleep 1; done
  cat /sys/bus/msm_subsys/devices/subsys3/state
  set +x
  exec /system/bin/unshare -m /system/bin/sh $P/run.sh inner
fi

export LD_LIBRARY_PATH=$P/lib:/vendor/lib64:/system/lib64
set -x
$BB mount --make-rprivate / || fail "make-rprivate"
grep -E "^[0-9]+ [0-9]+ [^ ]+ / / " /proc/self/mountinfo | grep -q shared: && fail "namespace not private"
mkdir -p /data/vendor
mount -t tmpfs -o mode=0771 tmpfs /data/vendor || fail "tmpfs /data/vendor"
grep -q "tmpfs /data/vendor" /proc/self/mounts || fail "tmpfs not in place"
mkdir -p /data/vendor/wifi/sockets /data/vendor/wifi/wpa/sockets /data/vendor/rfs
for t in modem lpass cdsp slpi tn wpss; do mkdir -p /data/vendor/tombstones/rfs/$t; done
for d in rfs hlos_rfs; do
  if [ -d /mnt/vendor/persist/$d ]; then
    mkdir -p /tmp/prfs/$d; cp -a /mnt/vendor/persist/$d/. /tmp/prfs/$d/
    mount --bind /tmp/prfs/$d /mnt/vendor/persist/$d || fail "bind $d"
  fi
done

resetprop -n persist.vendor.pd_locater_debug true
$P/bin/qrtr-ns -f > /dev/null 2>&1 &
sleep 2
$P/bin/pd-mapper &
sleep 3
$P/bin/tftp_server &
$P/bin/rmt_storage &
sleep 2
grep -q ONLINE /sys/bus/msm_subsys/devices/subsys0/state || { sleep 2147483647 < /dev/subsys_modem & }
for i in $(seq 1 30); do grep -q ONLINE /sys/bus/msm_subsys/devices/subsys0/state && break; sleep 1; done
$P/bin/cnss-daemon -n -l &

set +x
for i in $(seq 1 45); do dmesg | grep -q "icnss: WLAN FW is ready" && break; sleep 1; done
dmesg | grep -iE "servloc|pd_locator|service-notifier|icnss: WLAN" | tail -6
dmesg | grep -q "icnss: WLAN FW is ready" || fail "WLAN FW never ready"
echo "STEP: firmware ready"; set -x

echo ON > /dev/wlan
set +x; for i in $(seq 1 30); do [ -d /sys/class/net/wlan0 ] && break; sleep 1; done; set -x
[ -d /sys/class/net/wlan0 ] || fail "no wlan0"
$BB ifconfig wlan0 up || fail "wlan0 up"
echo "STEP: wlan0 up"

CONF=$P/wpa_supplicant.conf; [ -s $C/wpa_supplicant.conf ] && CONF=$C/wpa_supplicant.conf
mkdir -p /tmp/wpa/ctrl; cp $CONF /tmp/wpa/wpa.conf
sed -i "s#^ctrl_interface=.*#ctrl_interface=/tmp/wpa/ctrl#" /tmp/wpa/wpa.conf
chown -R 1010:1010 /tmp/wpa; chmod 700 /tmp/wpa /tmp/wpa/ctrl; chmod 600 /tmp/wpa/wpa.conf
pidof servicemanager || start servicemanager
resetprop -n servicemanager.ready true
LD_LIBRARY_PATH=$P/wlib:$P/lib:/vendor/lib64:/system/lib64 $P/bin/wpa_supplicant -iwlan0 -Dnl80211 -c /tmp/wpa/wpa.conf -O/tmp/wpa/ctrl -t > $L/wpa.out 2>&1 &
sleep 3; pidof wpa_supplicant || { tail -30 $L/wpa.out; fail "wpa_supplicant"; }
W() { $P/bin/wpacmd /tmp/wpa/ctrl/wlan0 /tmp/wpa/cli "$1"; }
W PING; W "ENABLE_NETWORK all"; W SCAN; sleep 2; W RECONNECT
set +x; for i in $(seq 1 45); do W STATUS | grep -q "wpa_state=COMPLETED" && break; sleep 1; done; set -x
W STATUS | grep -E "^(ssid|wpa_state)="
W STATUS | grep -q "wpa_state=COMPLETED" || { W SCAN_RESULTS | head -15; fail "not associated"; }
echo "STEP: associated"

$BB udhcpc -i wlan0 -s $P/udhcpc.sh -t 10 -T 3 -n -q || fail "dhcp"
$BB ifconfig wlan0 | grep "inet addr"

setprop service.adb.tcp.port 5555
stop adbd; sleep 1; start adbd
sleep 2
set +x; echo "== OK $(date)"; rm -f $C/autoreboot 2>/dev/null; savelogs
while true; do sleep 3600; done
