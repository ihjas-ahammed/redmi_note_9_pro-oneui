#!/system/bin/sh
set -e
dev=$(readlink -f /dev/block/mapper/odmfix)
m=/vendor/odm
grep -q "^$dev $m ext4 ro," /proc/mounts
test "$(blockdev --getro "$dev")" = 1
test ! -e "$m/etc/muse-audio.xml"
test ! -e "$m/etc/init/muse-audio.rc"
cmp /data/local/tmp/muse-audio.xml /vendor/etc/audio_policy_configuration_sec.xml
restore(){
  sync
  if grep -q "^$dev $m ext4 rw," /proc/mounts; then
    mount -t ext4 -o remount,ro,nosuid,nodev,noatime "$dev" "$m" || mount -o remount,ro "$m"
  fi
  blockdev --setro "$dev"
}
trap restore EXIT
blockdev --setrw "$dev"
mount -t ext4 -o remount,rw,nosuid,nodev,noatime "$dev" "$m"
for name in muse-audio.xml init/muse-audio.rc; do
  dest=$m/etc/$name
  src=/data/local/tmp/${name##*/}
  cp "$src" "$dest.new"
  chmod 0644 "$dest.new"
  chown root:root "$dest.new"
  chcon u:object_r:vendor_configs_file:s0 "$dest.new"
  cmp "$src" "$dest.new"
  mv "$dest.new" "$dest"
done
