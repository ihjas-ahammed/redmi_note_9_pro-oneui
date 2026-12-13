#!/bin/bash
set -eu
cd "$(dirname "$0")"
adb shell 'test "$(getprop sys.boot_completed)" = 1 &&
grep -q " /vendor/odm ext4 ro," /proc/mounts &&
grep -q " /vendor/lib64/camera " /proc/mounts &&
grep " /etc/muse-audio.xml /vendor/etc/audio_policy_configuration_sec.xml " /proc/1/mountinfo &&
dumpsys media.audio_policy |grep "Bt Sco Generic"'
cmp test.xml <(adb exec-out cat /vendor/etc/audio_policy_configuration_sec.xml)
cmp muse-audio.rc <(adb exec-out cat /vendor/odm/etc/init/muse-audio.rc)
echo "Startup mount and active audio policy verified"
