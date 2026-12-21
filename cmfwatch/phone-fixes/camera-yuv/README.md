# Gemini Live preview stalls on curtana

On 2026-12-21 Gemini Live opened the camera via the Google app with two
1920×1440 outputs, a preview surface and a YUV_420_888 reader. Qualcomm CHI
selected ZSLPreviewRaw and ZSLSnapshotYUVHAL. After three or four frames
logcat reported `FeatureZSL: wait rdi and meta timeout` followed by repeated
Camera2 frame timeouts. This was independent of the [WhatsApp encoder
crash](../stagefright-fread/). ChatGPT's single 800×600 preview kept moving.

## Compatibility change

On S911USQU8GZIF, `chi-live.sh` patches a copy of
`/vendor/lib64/hw/com.qti.chi.override.so` in /dev. Both the input and output
must match their exact SHA-256 digests. The stock vendor image stays intact.

`choose.s` replaces 28 bytes at 0x10791c in IsPreviewZSLStreamConfig.
Two branches reach that block after matching a preview and a YUV output,
in either order. For a 1920-wide reader the new code continues through the
existing non-match checks at 0x1077c0. Other widths return true through
0x10790c. JPEG matching uses a different path. The rule applies to other
apps with this stream combination too, so their still capture timing may
change. Leave camxoverridesettings.txt unchanged. Clearing the ZSL feature
bit alone caused a black preview with zero buffers.

The live trace switched to PreviewVideo on both camera IDs. The rear
camera produced over 280 frames on each output and continued working
after switching to the front camera and back. The user confirmed both.

## Installation and rollback

Back up odmfix first. On the tested phone, install `chi-live.sh` as
`/vendor/odm/etc/chi-live.sh` (0755) and `chi-live.rc` in its `init/`
subdirectory (0644). Restore the partition and block device to read-only.
The post-fs rule runs before the camera provider starts. To undo this fix
independently, disable that init rule by renaming it to `chi-live.rc.off`
and reboot. Run `bash phone-fixes/check-video.sh` to check the installed
fixes without opening the camera.
