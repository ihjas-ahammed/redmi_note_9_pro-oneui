#!/sbin/sh
# Run IN ORANGEFOX after make-partitions.sh, with this repo's files pushed to /tmp/repo,
# blobs (fetch-blobs.sh + build-ims-apk.sh output) in /tmp/repo/blobs and /tmp/repo/out,
# and a copy of the ROM's /vendor/odm/etc and /system_ext/etc/permissions in /tmp/rom.
set -e
R=/tmp/repo; M=/tmp/m; mkdir -p $M
lab() { chcon -R "u:object_r:$1:s0" "$2"; }

mount /dev/block/mapper/odmfix $M
mkdir -p $M/etc $M/framework
cp -a /tmp/rom/odm_etc/. $M/etc/                      # ROM's original odm/etc (build.prop etc.)
cat $R/odm/etc/build.prop.overrides | while IFS== read k v; do
  sed -i "/^$k=/d" $M/etc/build.prop; echo "$k=$v" >> $M/etc/build.prop; done
cp -r $R/odm/etc/permissions $R/odm/etc/sysconfig $R/odm/etc/init $M/etc/
cp $R/odm/etc/imsqc.sh $M/etc/
cp $R/blobs/framework/*.jar $M/framework/
chmod -R u=rwX,go=rX $M; chmod 600 $M/etc/build.prop
lab vendor_file $M; lab vendor_configs_file $M/etc; lab vendor_framework_file $M/framework
umount $M

mount /dev/block/mapper/imsapp $M
cp -r $R/out/imsapp/. $M/; chmod -R u=rwX,go=rX $M; lab system_file $M; umount $M

mount /dev/block/mapper/sxperm $M
cp -a /tmp/rom/sx_permissions/. $M/
cp $R/system_ext/etc/permissions/*.xml $M/
chmod -R u=rwX,go=rX $M; lab system_file $M; umount $M

mount /dev/block/by-name/cust $M
rm -rf $M/*; cp -a /tmp/rom/vendor_camera/. $M/; cp $R/blobs/camera/*.bin $M/
chmod -R u=rwX,go=rX $M; lab vendor_file $M; umount $M
echo done
