"""Build a small, version-locked software A2DP adapter for curtana."""
from hashlib import sha256
from pathlib import Path
import struct
import sys

src, out = map(Path, sys.argv[1:])
data = bytearray(src.read_bytes())
if sha256(data).hexdigest() != "1145fa72b8fc09b238da116f92f6eb4eb7034c79928b816f502dbd15f3467c3b":
    sys.exit("Expected the S911USQU8GZIF Bluetooth library with bt-bonds applied")

writes = []
def replace(offset, new):
    data[offset:offset+len(new)] = new
    encoded = "".join("\\%03o" % b for b in new)
    writes.append(f"printf '{encoded}' | dd of=\"$tmp\" bs=1 seek={offset} conv=notrunc 2>/dev/null")

for name, count in [(b"ProvidersFactory", 2), (b"Provider", 1), (b"Port", 1)]:
    old = b"vendor.samsung.hardware.bluetooth.audio@2.0::ISehBluetoothAudio" + name + b"\0"
    new = b"android.hardware.bluetooth.audio@2.0::IBluetoothAudio" + name + b"\0"
    assert data.count(old) == count
    for _ in range(count):
        replace(data.index(old), new.ljust(len(old), b"\0"))

# BtifAvSource::Init hardcodes true even with the developer toggle disabled.
# Select software before capability discovery, keeping the source enabled.
replace(0x69300c, struct.pack("<I", 0x3900469f))  # strb wzr,[x20,#17]
# Android 2.0 AudioCapabilities occupies 24 bytes, Samsung's union 28.
# Read and step through 24-byte wire records. Keep 28-byte local objects.
replace(0x883130, struct.pack("<I", 0xcb080d21))  # sub x1,x9,x8,lsl #3 (32n - 8n)
replace(0x8b275c, struct.pack("<I", 0xcb080d38))  # sub x24,x9,x8,lsl #3
replace(0x8b277c, struct.pack("<II", 0xf1006318, 0x91006294))  # subs x24,#24 / add x20,#24
# Only PCM (discriminator 0) has the compatible fields. The constructor
# at 0x891e38 already zeroes all 28 bytes, so use two redundant stores
# to check the incoming tag before copying, exiting the loop on other types.
replace(0x8b2790, struct.pack("<II", 0x39400029, 0x35000169))  # ldrb w9,[x1] / cbnz w9,0x8b27c0

out.mkdir(parents=True, exist_ok=True)
(out / "bt-audio.patch").write_text("\n".join(writes) + "\n")
(out / "bt-audio.so").write_bytes(data)
print(sha256(data).hexdigest())
