#!/bin/bash
# Which numbers dialled on the watch would become a call? Asks only, never dials.   check.sh 663 662 9876543210
# ADB=... for the adb command, by default the phone over the session's link.
set -e
here=$(cd "$(dirname "$0")" && pwd); T=$(realpath "$here/../../../sdk/android-16"); A=${ADB:-adb -s 127.0.0.1:15555}
w=$(mktemp -d); trap 'rm -rf "$w"' EXIT
javac --release 11 -cp "$here/../android.jar" -d "$w" "$here/DialCheck.java"
"$T/d8" --min-api 34 --lib "$here/../android.jar" --output "$w/c.zip" "$w"/*.class
$A push "$w/c.zip" /data/local/tmp/dialcheck.zip >/dev/null
for n; do [[ $n =~ ^[0-9*#]{1,40}$ ]] || { echo "not a number: $n"; exit 1; }; q="$q '$n'"; done
$A shell "CLASSPATH=/data/local/tmp/dialcheck.zip app_process /system/bin DialCheck $q; rm /data/local/tmp/dialcheck.zip"
