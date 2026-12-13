#!/bin/bash
# usage: install.sh <MAC>   (needs adb connected; backs up the odmfix partition first)
set -eu
cd "$(dirname "$0")"; A="adb -s ${PHONE:-192.168.31.2:5555}"
$A push autopair.jar autopair.sh autopair.rc /data/local/tmp/ >/dev/null
$A shell "su 2>/dev/null; echo '$1' > /data/local/tmp/autopair.mac; dd if=/dev/block/dm-4 of=/data/local/tmp/odmfix-before-autopair.img bs=1M 2>&1 | tail -1
blockdev --setrw /dev/block/dm-4; mount -o remount,rw /vendor/odm
cd /data/local/tmp; cp autopair.jar autopair.sh autopair.mac /vendor/odm/etc/; cp autopair.rc /vendor/odm/etc/init/
chmod 644 /vendor/odm/etc/autopair.jar /vendor/odm/etc/autopair.mac /vendor/odm/etc/init/autopair.rc; chmod 755 /vendor/odm/etc/autopair.sh
sync; mount -o remount,ro /vendor/odm; blockdev --setro /dev/block/dm-4; ls -l /vendor/odm/etc/autopair* /vendor/odm/etc/init/autopair.rc"
