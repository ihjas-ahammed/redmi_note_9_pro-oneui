#!/system/bin/sh
# Samsung libstagefright ACodec::reconfigEncoder4OtherApps does fread(buf,1,512,fp) into a 255-byte
# buffer -> FORTIFY abort in every app that sets up an OMX AVC encoder (e.g. WhatsApp voice/video).
# Build a patched copy (mov w2,#0x200 -> mov w2,#0xfe at file offset 0xf2344) and bind it over the
# original, before zygote starts. Applies only to the exact original library; otherwise does nothing.
SRC=/system/lib64/libstagefright.so
OUT=/dev/libsf64p.so
ORIG=b87b3a4fe5b146b8eff036b60a303f78fe6c4b4e45904b84d48e173c28bde567
PATCHED=d104300e49e18599ff9c362f4b6f0e52423066e0768d1ad2aeb472c2f0b0c968
rm -f $OUT
GOT=$(sha256sum $SRC | cut -d' ' -f1)
if [ "$GOT" != "$ORIG" ]; then log -t sf-fix "skip: unexpected libstagefright $GOT"; exit 0; fi
cp $SRC $OUT || exit 0
printf '\302\037\200R' | dd of=$OUT bs=1 seek=992068 conv=notrunc 2>/dev/null
NEW=$(sha256sum $OUT | cut -d' ' -f1)
if [ "$NEW" != "$PATCHED" ]; then log -t sf-fix "skip: patched copy mismatch $NEW"; rm -f $OUT; exit 0; fi
chmod 644 $OUT
chcon u:object_r:system_lib_file:s0 $OUT
mount -o bind $OUT $SRC && log -t sf-fix "applied"
