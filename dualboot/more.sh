#!/bin/bash
# more.sh BUILD [package...]: makes more.sqfs, the programs on top of root.sqfs: Camera's library, the 4G calls helper, Console, Tailscale, the browser's
# engine, an X server for older Linux programs, Cheip Bridge's engine (Android apps), and our own cheip-shell (shell.sh) when BUILD/shell has it.
# BUILD has img/ (the content of root.sqfs) and apk/sbin/apk.static. Both files go to /data/cheip/.
set -e
B=$(cd "$1" && pwd); shift; O=$B/ov; mkdir -p "$O"/{up,wk,m}
mountpoint -q "$O/m" || mount -t overlay overlay -o "lowerdir=$B/img,upperdir=$O/up,workdir=$O/wk" "$O/m"
"$B/apk/sbin/apk.static" --root "$O/m" --arch aarch64 --cache-dir "$B/apkcache" --no-interactive --repositories-file "$O/m/etc/apk/repositories" \
  add webkit2gtk-6.0 py3-gobject3 gtk4.0 adwaita-icon-theme xwayland xwayland-satellite android-translation-layer \
  libcamera libcamera-ipa libcamera-gstreamer libcamera-tools v4l-utils 81voltd gnome-console tailscale "$@" | tail -n 1
if [ -s "$B/shell/cheip-shell" ]; then
  install -Dm755 "$B/shell/cheip-shell" "$O/m/usr/bin/cheip-shell"; install -Dm755 "$B/shell/cheip-helper" "$O/m/usr/libexec/cheip/cheip-helper"
  install -Dm755 "$B/shell/more-libc.so" "$O/m/usr/lib/cheip/more-libc.so"
fi
umount "$O/m"; rm -f "$B/more.sqfs"
mksquashfs "$O/up" "$B/more.sqfs" -comp zstd -Xcompression-level 15 -b 256K -noappend -quiet -no-progress -e tmp dev proc sys run var/cache
(cd "$B" && sha256sum more.sqfs > more.sha256); ls -l "$B/more.sqfs"
