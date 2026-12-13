#!/usr/bin/env python3
"""Replace ONLY the kernel inside an Android boot.img (header v2). Everything else is kept byte-for-byte.
usage: repack_boot.py ORIGINAL_BOOT.img KERNEL(Image.gz) OUT.img"""
import struct, sys, hashlib
src, kfile, out = sys.argv[1:4]
d = open(src, 'rb').read()
assert d[:8] == b'ANDROID!', 'not an android boot image'
ks, ka, rs, ra, ss, sa, ta, ps, hv, osv = struct.unpack('<IIIIIIIIII', d[8:48])
assert hv == 2, 'header version %d unsupported' % hv
rdsz, rdoff, hsz = struct.unpack('<IQI', d[1632:1648])
dsz, daddr = struct.unpack('<IQ', d[1648:1660])
al = lambda n: (n + ps - 1) // ps * ps
k0 = ps; r0 = k0 + al(ks); s0 = r0 + al(rs); o0 = s0 + al(ss); d0 = o0 + al(rdsz); end = d0 + al(dsz)
newk = open(kfile, 'rb').read()
ramdisk = d[r0:r0 + rs]; second = d[s0:s0 + ss]; dtbo = d[o0:o0 + rdsz]; dtb = d[d0:d0 + dsz]
pad = lambda b: b + b'\0' * (al(len(b)) - len(b))
body = pad(newk) + pad(ramdisk) + (pad(second) if ss else b'') + (pad(dtbo) if rdsz else b'') + pad(dtb)
tail = d[end:]                       # anything after the used area (padding / footer) is preserved
hdr = bytearray(d[:ps])
struct.pack_into('<I', hdr, 8, len(newk))
# image id = sha1 over each blob + its little-endian size (AOSP mkbootimg)
h = hashlib.sha1()
for blob in (newk, ramdisk, second, dtbo, dtb):
    h.update(blob); h.update(struct.pack('<I', len(blob)))
hdr[576:608] = h.digest().ljust(32, b'\0')
img = bytes(hdr) + body
if len(img) + len(tail) > len(d):      # kernel grew: consume zero padding that followed the old end
    extra = len(img) + len(tail) - len(d)
    assert set(tail[:extra]) <= {0}, 'cannot grow: following data is not padding'
    tail = tail[extra:]
elif len(img) + len(tail) < len(d):    # kernel shrank: zero-pad so the tail stays at the very end
    img += b'\0' * (len(d) - len(img) - len(tail))
img += tail
assert len(img) == len(d), (len(img), len(d))
open(out, 'wb').write(img)
print('kernel %d -> %d bytes; ramdisk %d, dtb %d kept; out %d bytes' % (ks, len(newk), rs, dsz, len(img)))
