#!/system/bin/sh
# Run ON THE PHONE as root, in a dir with magiskboot and the stock One UI port boot.img.
# Adds first-stage mounts for: camera blobs (cust), odm overlay (odmfix), Qualcomm IMS app (imsapp),
# system_ext permissions copy (sxperm). All use nofail, so a missing partition never blocks boot.
set -e
./magiskboot unpack boot.img
L1="/dev/block/by-name/cust                                 /vendor/lib64/camera     ext4    ro,nosuid,nodev,noatime                                    wait,first_stage_mount,nofail"
L2="odmfix                                                  /vendor/odm              ext4    ro,nosuid,nodev,noatime                                    wait,logical,first_stage_mount,nofail"
L3="imsapp                                                  /system_ext/priv-app/screenunderstanding ext4 ro,nosuid,nodev,noatime                       wait,logical,first_stage_mount,nofail"
L4="sxperm                                                  /system_ext/etc/permissions ext4 ro,nosuid,nodev,noatime                                    wait,logical,first_stage_mount,nofail"
for f in fstab.default fstab.emmc; do
  ./magiskboot cpio ramdisk.cpio "extract $f $f"
  awk -v a="$L2" -v b="$L3" -v c="$L4" '{print} /^vendor[[:space:]].*ext4/{print a; print b; print c}' $f \
    | awk -v l="$L1" '{print} /[[:space:]]\/metadata[[:space:]]/{print l}' > $f.new && mv $f.new $f
  ./magiskboot cpio ramdisk.cpio "add 0640 $f $f"
done
./magiskboot repack boot.img boot-patched.img
echo "flash with: dd if=boot-patched.img of=/dev/block/by-name/boot bs=4M"
