#!/bin/bash
# Builds Call Toggles 2.x from smali. Only Fast.java is compiled from source; Dark, Redirect and the rest are edited
# in smali/, since the version on the phone (1.7) was newer than the Java files next door.
# usage: build.sh OLDCODE NEWCODE OLDNAME NEWNAME    e.g. build.sh 19 20 2.4 2.5
# Needs apktool, ../android.jar, ../../../sdk/android-16 and ../key.p12 with ../key.pass (never in git).
set -e
here=$(cd "$(dirname "$0")" && pwd); T=$(realpath "$here/../../../sdk/android-16"); J=$here/../android.jar
w=$(mktemp -d); trap 'rm -rf "$w"' EXIT; mkdir "$w/c" "$w/d"
javac --release 11 -cp "$J" -d "$w/c" "$here"/../*.java
"$T/d8" --min-api 34 --lib "$J" --output "$w/d" "$w"/c/dev/local/hotspot/Fast*.class
python3 -I - "$here" "$w" <<'PY'
import sys, zipfile
o = zipfile.ZipFile(sys.argv[2] + '/fast.apk', 'w')
o.write(sys.argv[1] + '/AndroidManifest.xml', 'AndroidManifest.xml'); o.write(sys.argv[2] + '/d/classes.dex', 'classes.dex'); o.close()
PY
apktool d -r -f -o "$w/fast" "$w/fast.apk" >/dev/null
rm -f "$here"/smali/dev/local/hotspot/Fast*.smali; cp "$w"/fast/smali/dev/local/hotspot/Fast*.smali "$here/smali/dev/local/hotspot/"
[ $# = 0 ] || python3 -I - "$here/AndroidManifest.xml" "$@" <<'PY'
import sys, struct
f, oc, nc, on, nn = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4], sys.argv[5]
m = bytearray(open(f, 'rb').read())
a, b = on.encode('utf-16le'), nn.encode('utf-16le')
if m.count(a) == 0: a, b = on.encode() + b'\0', nn.encode() + b'\0'
assert m.count(a) == 1 and len(a) == len(b); m = m.replace(a, b); pos = 8
while pos < len(m):
    kind, head, size = struct.unpack_from('<HHI', m, pos)
    if kind == 0x180: ids = struct.unpack_from('<%dI' % ((size - head) // 4), m, pos + head)
    if kind == 0x102:
        st, az, cn = struct.unpack_from('<HHH', m, pos + 24)
        for i in range(cn):
            q = pos + 16 + st + i * az; n = struct.unpack_from('<I', m, q + 4)[0]
            if n < len(ids) and ids[n] == 0x0101021b:
                assert struct.unpack_from('<I', m, q + 16)[0] == oc; struct.pack_into('<I', m, q + 16, nc)
        break
    pos += size
open(f, 'wb').write(m)
PY
apktool b -o "$w/unsigned.apk" "$here" >/dev/null; rm -rf "$here/build"
"$T/zipalign" -f 4 "$w/unsigned.apk" "$w/aligned.apk"
"$T/apksigner" sign --ks "$here/../key.p12" --ks-pass "file:$here/../key.pass" --out "$here/CallToggles.apk" "$w/aligned.apk"
"$T/aapt2" dump badging "$here/CallToggles.apk" | head -n 1
