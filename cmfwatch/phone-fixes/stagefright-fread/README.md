# WhatsApp recording and the Samsung AVC encoder

On curtana build S911USQU8GZIF, configuring the Qualcomm OMX H.264 encoder can
abort the process in Samsung's `ACodec::reconfigEncoder4OtherApps`. Look for
`FORTIFY: fread: prevented 512-byte write into 255-byte buffer` on CodecLooper.

A 64-bit app can hit this directly. WhatsApp's in-app video recorder can also
reach the same code through the **32-bit** `/system/bin/mediaserver32`. In that
case WhatsApp reports “Can't capture video” and the media service restarts.
Confirm the process and library with `adb logcat -b crash -d`.

The function reuses a 255-byte path buffer to read `/proc/<pid>/cmdline`
and writes a terminator at the returned length. Limit the read to 254 bytes.

| Library under /system | File offset | Instruction | Original bytes | New bytes |
|---|---|---|---|---|
| lib64/libstagefright.so | 0xf2344 | mov w2, #254 | 02408052 | c21f8052 |
| lib/libstagefright.so | 0xa5590 | mov.w r2, #254 | 4ff40072 | 4ff0fe02 |

The Thumb-2 instruction at virtual address 0xa6590 belongs to a segment
whose file offset is 0x1000 below its virtual address.

## Installation and checks

`sf-fix.rc` runs `sf-fix.sh` at post-fs before zygote. Each library has
independent original and patched SHA-256 checks. The script bind-mounts
a verified copy from /dev and leaves the original system image intact.
A repeated invocation skips already patched libraries.

Back up the verified 8 MiB odmfix partition before editing. On this build it
is /dev/block/dm-4 mounted read-only at /vendor/odm. Install the script as
`etc/sf-fix.sh` (0755) and the init rule as `etc/init/sf-fix.rc` (0644).
Restore the mount and block device to read-only. To undo only the 32-bit
addition, restore the prior script from backup and reboot.

For a live upgrade from the 64-bit fix, run the installed script as root
in init's mount namespace, verify both digests, and restart only the idle
media service with `setprop ctl.restart media`. Check that the inode from
`stat -c %i /dev/libsf32p.so` matches the mapping for libstagefright.so in
`/proc/$(pidof mediaserver32)/maps`. Already running apps and the 32-bit
zygote can retain their original mapping until reboot.

On 2026-12-21 the patched service encoded 45 synthetic 1280×720 H.264 frames
through MediaRecorder. WhatsApp recorded and played back a clip. Both
libraries were rebuilt from stock and checked twice in a private mount
namespace. Only the earlier 64-bit fix has been through a confirmed cold boot.
