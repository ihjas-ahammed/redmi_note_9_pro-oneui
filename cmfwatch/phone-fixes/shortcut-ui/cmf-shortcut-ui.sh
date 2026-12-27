#!/system/bin/sh
# For the tested curtana build only. No package installs or process restarts.
set -eu
umask 077
dir=/data/adb/cmf-ui
apk=$dir/preview.apk
ui=com.samsung.android.incallui
stock=19b1c9aca978d6346ef014b6e99c49afe88ee4f8e0d56491d25f419a6aa32f5e
filtered=ad02f477c0d091ab883593de222c68a4525016b2f08e8988bd10ceeb18a9226d
note() { log -t CMFShortcutUI "$*"; }
skip() { note "Skipped: $*"; exit 0; }
matches() {
    [ -f "$1" ] && [ ! -L "$1" ] && [ "$(sha256sum "$1" | cut -d' ' -f1)" = "$2" ]
}
[ "$(id -u)" = 0 ] || exit 1
[ "$(getprop ro.product.device)" = curtana ] &&
    [ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ] &&
    [ "$(getprop sys.boot_completed)" = 1 ] || skip "build or boot state"
[ ! -e "$dir/disabled" ] || skip disabled
[ "$(stat -c %u:%g:%a "$dir")" = 0:0:700 ] &&
    [ "$(stat -c %u:%g:%a "$apk")" = 0:0:444 ] || skip "file permissions"

if [ "$#" = 0 ]; then
    [ "$(cmd telecom get-default-dialer)" = com.samsung.android.dialer ] &&
        [ "$(cmd role get-role-holders --user 0 android.app.role.CALL_REDIRECTION)" = dev.local.hotspot ] ||
        skip "phone roles changed"
    target=$(cmd package path "$ui") || skip "no call UI"
    target=${target#package:}
    case "$target" in
        /data/app/~~*/"$ui"-*/base.apk) ;;
        *) skip "unexpected package path" ;;
    esac
    # 1.2 (3) and later answer the filter. Without an answer the filter shows Samsung's screen.
    v=$(dumpsys package dev.local.hotspot | sed -n 's/^ *versionCode=\([0-9]*\).*/\1/p' | head -n 1)
    [ "${v:-0}" -ge 3 ] || skip "no Call Toggles"
    z=$(pidof zygote64) || skip "no 64-bit app launcher"
    exec nsenter -t "$z" -m -- /system/bin/sh "$0" "$z" "$target"
fi

# Only app children inherit this mount. Keep it out of init and system_server.
z=$1
target=$2
ns=$(readlink /proc/self/ns/mnt)
[ "$z" = "$(pidof zygote64)" ] && [ "$ns" = "$(readlink "/proc/$z/ns/mnt")" ] &&
    [ "$ns" != "$(readlink /proc/1/ns/mnt)" ] &&
    [ "$ns" != "$(readlink /proc/$(pidof system_server)/ns/mnt)" ] ||
    skip "unexpected mount namespace"
awk '$5=="/data" { if ($0 !~ / shared:/) ok=1 } END {exit !ok}' /proc/self/mountinfo ||
    skip "shared data mount"
[ "$(realpath "$target")" = "$target" ] || skip "invalid path"
matches "$apk" "$filtered" || skip "filter changed"
matches "$target" "$stock" || skip "Samsung UI changed or already mounted"

# Detach only our own file, even if an update occurs during this boot.
same_file() { [ "$(stat -c %d:%i "$target")" = "$(stat -c %d:%i "$apk")" ]; }
detach() {
    if same_file; then
        umount -l "$target" && note "Restored Samsung UI for future launches"
    fi
}
since=$(date '+%m-%d %H:%M:%S.%3N')
trap detach EXIT
mount -o bind,ro,nosuid,nodev "$apk" "$target"
same_file || exit 1
note "Filter ready for the next Samsung InCallUI launch"
# No call content or crash reports are saved. A crash or ANR disables future boots.
if logcat -b events -b crash -T "$since" -m 1 \
    -e '(^Process: com\.samsung\.android\.incallui[, ]|,com\.samsung\.android\.incallui,)' \
    -s AndroidRuntime:E am_crash:I am_anr:I >/dev/null; then
    touch "$dir/disabled"
    note "InCallUI crash or ANR reported, disabled future activation"
else
    note "Monitor stopped"
fi
