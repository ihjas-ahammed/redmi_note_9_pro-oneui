#!/system/bin/sh
# Run as root on the phone: gathers what rebuilds it into $1 (default /data/local/tmp/restore-stage).
# Then packs it into $2 with Termux's zip (in Termux: pkg install zip unzip). Holds account names, signing keys and IMEI data: keep it private.
set -e
umask 077
S=${1:-/data/local/tmp/restore-stage}; H=$(dirname "$0"); Z=${2:-/sdcard/miatoll-restore.zip}
T=/data/data/com.termux/files/usr; ZIP=${ZIP:-$T/bin/zip}
[ -x $ZIP ] || { echo "No zip: in Termux run pkg install zip unzip"; exit 1; }
rm -rf $S; mkdir -p $S/partitions $S/apps $S/own/apk $S/own/data $S/own/tmp $S/own/adb
cp $H/restore.sh $H/RESTORE.md $S/
[ -f $H/repo.tar.gz ] && cp $H/repo.tar.gz $S/

# app list, with a page of store links to tap through
pm list packages -3 | sed 's/^package://' | sort > $S/apps/apps.txt
pm list packages -d | sed 's/^package://' | sort > $S/apps/disabled.txt
pm list packages -u | sed 's/^package://' | sort > $S/apps/all
pm list packages | sed 's/^package://' | sort > $S/apps/here
grep -vxF -f $S/apps/here $S/apps/all > $S/apps/removed.txt || true
rm $S/apps/all $S/apps/here
{ echo '<meta name=viewport content="width=device-width"><body style="font:18px sans-serif;line-height:2.2">'
  grep -v '^dev\.local\.' $S/apps/apps.txt | while read p; do echo "<a href=\"https://play.google.com/store/apps/details?id=$p\">$p</a><br>"; done; } > $S/apps/apps.html
dumpsys account | grep -o 'name=[^,]*, type=com.google}' | sed 's/^name=//; s/, type=.*//' | sort -u > $S/apps/google-accounts.txt
for n in system secure global; do settings list $n > $S/apps/settings-$n.txt; done
getprop | grep '\[persist\.' > $S/apps/persist-props.txt

# our apps, their data and keys, and the helpers under /data/adb
for p in $(grep '^dev\.local\.' $S/apps/apps.txt); do
  cp "$(pm path $p | head -1 | sed 's/^package://')" $S/own/apk/$p.apk
  mkdir -p $S/own/data/$p
  for d in files shared_prefs databases; do [ -d /data/data/$p/$d ] && cp -a /data/data/$p/$d $S/own/data/$p/; done
done
cp -a /data/local/tmp/*-key* $S/own/tmp/
cp -a /data/adb/cmf-* /data/adb/backup-* $S/own/adb/ 2>/dev/null || true

# the Google logins: account databases, Play services, the keys they use and this phone's per-app IDs.
# Only good on this phone; whoever holds these files may be able to use the accounts.
cd /data
tar -czf $S/own/accounts.tar.gz $(ls -d system_ce/0/accounts_ce.db* system_de/0/accounts_de.db* system/sync/accounts.xml \
  system/users/0/settings_ssaid.xml misc/keystore data/com.google.android.gms data/com.google.android.gsf \
  user_de/0/com.google.android.gms user_de/0/com.google.android.gsf 2>/dev/null) --exclude='*/cache' --exclude='*/code_cache'
cd /

# partitions, as they are now
for p in boot recovery dtbo vbmeta vbmeta_system cust misc persist modemst1 modemst2 fsg; do
  dd if=/dev/block/by-name/$p of=$S/partitions/$p.img bs=1048576 2>/dev/null
done
for p in odmfix imsapp sxperm; do dd if=/dev/block/mapper/$p of=$S/partitions/$p.img bs=1048576 2>/dev/null; done

cd $S; find . -type f ! -name SHA256SUMS -exec sha256sum {} + > SHA256SUMS
echo "staged: $(du -sh . | cut -f1)"

rm -f $Z
LD_LIBRARY_PATH=$T/lib $ZIP -qr $Z .
LD_LIBRARY_PATH=$T/lib PATH=$T/bin:$PATH $ZIP -T $Z # reads every file back
cd /; rm -rf $S
ls -l $Z
