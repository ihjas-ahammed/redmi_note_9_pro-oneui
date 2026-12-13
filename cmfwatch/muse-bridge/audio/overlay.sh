#!/bin/bash
set -eu
cd "$(dirname "$0")"
dest=/vendor/etc/audio_policy_configuration_sec.xml
file=/data/local/tmp/muse-sco-test.xml
current=$(adb exec-out cat "$dest" | sha256sum)
case "${1:-}" in
 test)
   [ "$current" = "$(sha256sum <stock.xml)" ] || { echo "Unexpected current audio policy"; exit 1; }
   python3 patch.py
   adb push test.xml "$file"
   adb shell "chmod 644 $file && chcon u:object_r:vendor_configs_file:s0 $file && mount -o bind $file $dest && setprop ctl.restart audioserver"
   ;;
 undo)
   [ "$current" = "$(sha256sum <test.xml)" ] || { echo "Test policy is not active"; exit 1; }
   adb shell "umount $dest && setprop ctl.restart audioserver"
   ;;
 *) echo "Use test or undo"; exit 1;;
esac
