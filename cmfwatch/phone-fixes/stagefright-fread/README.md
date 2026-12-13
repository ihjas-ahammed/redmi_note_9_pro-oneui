# WhatsApp (and any app) aborts when it sets up a video encoder

**Symptom.** WhatsApp voice/video recording lags, the mic button sticks, and WhatsApp restarts about
once a minute. Logcat: `F libc: FORTIFY: fread: prevented 512-byte write into 255-byte buffer`,
`Fatal signal 6 (SIGABRT) in tid .. (CodecLooper)`.

**Cause.** Samsung's `ACodec::reconfigEncoder4OtherApps` (libstagefright) builds `/proc/<pid>/cmdline`
in a 255-byte stack buffer and then calls `fread(buf, 1, 512, fp)`. Bionic FORTIFY aborts the app.
On a real Samsung phone that code never runs (Codec2 encoders); on this Xiaomi hardware the encoder is
the OMX component `qcom.encoder.avc`, which goes through ACodec.

**Fix.** One instruction in `/system/lib64/libstagefright.so` at file offset `0xf2344`:
`mov w2,#0x200` -> `mov w2,#0xfe` (bytes `02408052` -> `c21f8052`).
Original sha256 `b87b3a4f...bde567`, patched `d104300e...b0c968`.

**Persistence.** `sf-fix.rc` + `sf-fix.sh` live on the `odmfix` partition (`/vendor/odm/etc`). On
`post-fs` (curtana, build S911USQU8GZIF) the script verifies the original checksum, builds the patched
copy in `/dev/libsf64p.so` and bind-mounts it over the system library before zygote starts (the zygote
preloads the library, so a mount after zygote has no effect). Log tag: `sf-fix`.
Only the 64-bit library is patched.

**Install** (partition is read-only):
`blockdev --setrw /dev/block/dm-4; mount -o remount,rw /vendor/odm`, copy `sf-fix.sh` to
`/vendor/odm/etc/` (chmod 755) and `sf-fix.rc` to `/vendor/odm/etc/init/`, then
`mount -o remount,ro /vendor/odm; blockdev --setro /dev/block/dm-4`. Back up `dm-4` first
(`dd`, 8 MiB). **Undo:** rename `sf-fix.rc` the same way and reboot.
