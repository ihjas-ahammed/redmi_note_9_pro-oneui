#!/sbin/sh
# Run IN ORANGEFOX RECOVERY (adb shell). Creates the logical partitions in super (needs ~20 MB free)
# and formats them. Fill them afterwards (see README), labels: see scripts/fill-partitions.sh.
set -e
for p in odmfix:8388608 imsapp:8388608 sxperm:4194304; do
  n=${p%%:*}; s=${p##*:}
  [ -e /dev/block/mapper/$n ] || lptools create $n $s
  lptools map $n >/dev/null 2>&1 || true
  mke2fs -t ext4 -b 4096 -L $n /dev/block/mapper/$n
done
# camera: cust (sda7, unused 1 GB ext4 on this ROM) gets a copy of /vendor/lib64/camera + the blobs
echo "partitions ready"
