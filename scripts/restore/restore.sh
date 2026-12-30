#!/system/bin/sh
# Unzip the restore zip, then as root in that folder: sh restore.sh <step>. See RESTORE.md.
set -e
cd "$(dirname "$0")"
case "$1" in
check) sha256sum -c SHA256SUMS | grep -v ': OK$' || echo "all files good" ;;
own) # our apps, data and keys. Booted phone.
  cp -a own/tmp/. /data/local/tmp/
  mkdir -p /data/adb; cp -a own/adb/. /data/adb/
  for a in own/apk/*.apk; do
    p=$(basename $a .apk); pm install -r "$a"
    u=$(stat -c %u /data/data/$p)
    cp -a own/data/$p/. /data/data/$p/; chown -R $u:$u /data/data/$p; restorecon -R /data/data/$p
  done ;;
settings) # the ROM tweaks, and the apps that were off or removed. Booted phone.
  rm -rf repo; mkdir repo; tar -xzf repo.tar.gz -C repo
  sh repo/scripts/phone-settings.sh || echo "some settings failed, read above"
  while read p; do pm disable-user --user 0 $p || true; done < apps/disabled.txt
  while read p; do pm uninstall -k --user 0 $p || true; done < apps/removed.txt ;;
accounts) # Google logins back, on the booted phone, soon after a fresh flash. Restarts the phone.
  stop
  gms=$(stat -c %u /data/data/com.google.android.gms); gsf=$(stat -c %u /data/data/com.google.android.gsf)
  tar -xzf own/accounts.tar.gz -C /data
  chown -R $gms:$gms /data/data/com.google.android.gms /data/user_de/0/com.google.android.gms
  chown -R $gsf:$gsf /data/data/com.google.android.gsf /data/user_de/0/com.google.android.gsf
  chown -R keystore:keystore /data/misc/keystore
  chown system:system /data/system_ce/0/accounts_ce.db* /data/system_de/0/accounts_de.db* /data/system/sync/accounts.xml /data/system/users/0/settings_ssaid.xml
  restorecon -R /data/system_ce/0 /data/system_de/0 /data/system /data/misc/keystore /data/data/com.google.android.gms /data/data/com.google.android.gsf /data/user_de/0
  sync; reboot ;;
flash) # boot or recovery, one at a time, from the booted phone or a recovery
  case "$2" in boot|recovery|dtbo|vbmeta|vbmeta_system) ;; *) echo "flash boot|recovery|dtbo|vbmeta|vbmeta_system"; exit 1 ;; esac
  dd if=partitions/$2.img of=/dev/block/by-name/$2 bs=1048576; sync; echo "$2 written" ;;
extras) # camera, VoLTE and tweak partitions. ONLY in recovery (OrangeFox).
  if grep -qE ' (/vendor/odm|/vendor/lib64/camera) ' /proc/mounts; then echo "Boot OrangeFox first: these are in use"; exit 1; fi
  rm -rf repo; mkdir repo; tar -xzf repo.tar.gz -C repo
  sh repo/scripts/make-partitions.sh
  for p in odmfix imsapp sxperm; do dd if=partitions/$p.img of=/dev/block/mapper/$p bs=1048576; done
  dd if=partitions/cust.img of=/dev/block/by-name/cust bs=1048576; sync; echo "extras written" ;;
*) echo "steps: check, accounts, own, settings, flash <name>, extras" ;;
esac
