#!/system/bin/sh
# Mount the tested relay only for new app processes after system_server has
# its own mount namespace. Leave package scanning and the APEX untouched.
# The copy adds the presenter crown relay and DialGate (phone-fixes/dial-gate).
set -eu
umask 077
dir=/data/adb/cmf-presenter
copy=$dir/presenter.apk
target=/apex/com.android.bt/app/Bluetooth@CP2A.260605.016/Bluetooth.apk
stock=a1afc3f90a77739563e6326715a3d3f719bd0812b7d8346af64ee54b2c60c5f5
tested=7c44f6b51d9c80fbcc01d9331afcd61eab245c5ea2523deb397b2298bdcfdbe1
note() { log -t CMFPresenterBoot -p w "$*"; }
skip() { note "Skipped: $*"; exit 0; }
matches() {
    [ -f "$1" ] && [ ! -L "$1" ] && [ "$(sha256sum "$1" | cut -d' ' -f1)" = "$2" ]
}
ns() { readlink "/proc/$1/ns/mnt"; }
[ "$(id -u)" = 0 ] || exit 1
[ "$(getprop ro.product.device)" = curtana ] &&
    [ "$(getprop ro.build.version.incremental)" = S911USQU8GZIF ] || skip "different build"
[ ! -e "$dir/disabled" ] || skip disabled
[ ! -L "$dir" ] && [ "$(stat -c %u:%g:%a "$dir")" = 0:0:700 ] &&
    [ "$(stat -c %u:%g:%a "$copy")" = 0:0:444 ] || skip "file permissions"

if [ "$#" = 0 ]; then
    # Android keeps any other signer from replacing Call Toggles, so its updates are fine here.
    set -- /data/app/~~*/dev.local.hotspot-*/base.apk
    [ "$#" = 1 ] && [ -f "$1" ] || skip "no Call Toggles"
    matches "$copy" "$tested" || skip "relay changed"
    i=0
    while [ "$i" -lt 300 ]; do
        if z=$(pidof zygote64) && s=$(pidof system_server) &&
            zn=$(ns "$z") && sn=$(ns "$s") && [ "$zn" != "$sn" ] &&
            [ "$zn" != "$(ns 1)" ]; then
            exec nsenter -t "$z" -m -- /system/bin/sh "$0" "$z" "$s"
        fi
        i=$((i+1))
        sleep 0.1
    done
    skip "launcher not ready"
fi

[ "$#" = 2 ] && [ "$1" = "$(pidof zygote64)" ] && [ "$2" = "$(pidof system_server)" ] &&
    here=$(ns self) && [ "$here" = "$(ns "$1")" ] && [ "$here" != "$(ns 1)" ] &&
    [ "$here" != "$(ns "$2")" ] || skip "launcher changed"
awk '$5=="/apex/com.android.bt" && !/ shared:/ {ok=1} END {exit !ok}' /proc/self/mountinfo ||
    skip "unexpected APEX mount"
[ "$(realpath "$target")" = "$target" ] && matches "$target" "$stock" ||
    skip "Bluetooth update or existing mount"
matches "$copy" "$tested" || skip "relay changed"
[ ! -e "$dir/disabled" ] || skip disabled
same() { [ "$(stat -c %d:%i "$target")" = "$(stat -c %d:%i "$copy")" ]; }
detach() {
    if same; then
        umount -l "$target" && note "Stock Bluetooth restored for future launches"
    fi
}
since=$(date '+%m-%d %H:%M:%S.%3N')
trap detach EXIT
mount -o bind,ro,nosuid,nodev "$copy" "$target"
same || exit 1
note "Presenter relay ready for Bluetooth startup"
# On a Bluetooth crash or ANR stop using the relay now and on future boots.
if logcat -b events -b crash -T "$since" -m 1 \
    -e '(^Process: com\.android\.bluetooth[, ]|,com\.android\.bluetooth,)' \
    -s AndroidRuntime:E am_crash:I am_anr:I >/dev/null; then
    touch "$dir/disabled"
    note "Bluetooth crash or ANR, disabled presenter startup"
else
    note "Bluetooth monitor exited"
fi
