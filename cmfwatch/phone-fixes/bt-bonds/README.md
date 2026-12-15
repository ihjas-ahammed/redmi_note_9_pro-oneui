# Bluetooth pairing storage on curtana

Installed on 2026-12-14 for the next normal boot. The running phone was left alone.
The first boot, a second boot with migrated pairings, and pairing a second accessory
are unverified. Leave AutoPair enabled as a fallback.

## Diagnosis

The Dec 13 and 14 boot logs show four failed slot reads, a zero-length key,
then `btif_in_fetch_bonded_devices` reporting an unavailable encryption key and
`bt_paired_device_deleted`. The Dec 14 log records `ISehVaultKeeper` lookup failures
in the Bluetooth process. This happened before AutoPair started. The retained
bond events don't show a second accessory pairing, so that symptom could have
a separate cause.

## Implementation

Only for curtana S911USQU8GZIF, Bluetooth APEX 370399999, 64-bit. The installer
backs up the private odmfix partition to the sibling backups directory, checks
the digest and writes the boot files with the init action last. Run
`bash phone-fixes/bt-bonds/install.sh` from the repo with root ADB connected and
AArch64 GNU binutils installed. It refuses to overwrite an active init action.

During post-fs-data, the script checks the original library hash, rebuilds
a copy in tmpfs, checks its hash and bind mounts it before zygote. The signed
APEX and system VaultKeeper library stay unchanged. The 96-byte change at
0x7ac344 replaces Bluetooth's storage read loop. A full read rejoins Samsung's
key and IV setup at 0x7ac4fc. Samsung's code handles 16-byte legacy link keys
and encrypted records. The shim never claims a failed read succeeded.

The first boot generates 32 random bytes on the phone under
`/data/misc/bt-bonds/storage`. Root owns the directory (0710) and file (0440),
with read access for the Bluetooth group. This is software storage. It has no
hardware protection and the phone reports unsupported data encryption. Keep
the file private and intact. Losing it may require pairing devices again.
An unexpected library, invalid storage metadata, or mount failure leaves the
stock Bluetooth implementation in use, which can delete pairings.

## Verification

The host check uses Python Unicorn with synthetic input and simulated libc
functions. Run `bash build.sh stock.so out`, then `python3 check.py out/patched.so`
from this directory. Success, missing file, short read, and allocation failure
passed. A separate local shell simulation verified the patched digest, reuse
across two simulated boots, and rejection of a truncated file. It did not
exercise Android init, SELinux, mounts or radio behavior.

After a normal boot, check for the mount in Bluetooth's own namespace and
inspect status without printing any secrets.

```sh
adb shell 'grep /bt-bonds.so /proc/$(pidof com.android.bluetooth)/mountinfo'
adb shell 'logcat -d -s bt-bonds autopair | tail -20'
adb shell 'dumpsys bluetooth_manager | grep -aE "Bonded devices:|bt_paired_device_deleted|btif_dm_create_bond|btif_storage.cc -- (Failed|try:)"'
```

A recovered connection alone is inconclusive. Look for a retained bond without
deletion or a new createBond. Check again after a subsequent boot to confirm
the migrated records load. If adding an accessory still drops the watch,
compare the bond events immediately before and after, including which device
initiated the change. Keep addresses and logs private.

## Rollback

Disable the init action and reboot when convenient. Keep the storage file.
The stock implementation may lose bonds again. Check that dm-4 still maps to
odmfix and back it up before writing, as in install.sh.

```sh
adb shell '
set -e
[ "$(cat /sys/block/dm-4/dm/name)" = odmfix ]
trap "sync; mount -o remount,ro /vendor/odm; blockdev --setro /dev/block/dm-4" EXIT
blockdev --setrw /dev/block/dm-4
mount -o remount,rw /vendor/odm
mv /vendor/odm/etc/init/bt-bonds.rc /vendor/odm/etc/bt-bonds.rc.disabled
'
```
