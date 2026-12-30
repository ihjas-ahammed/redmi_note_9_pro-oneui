#!/usr/bin/env python3
"""camera-tables.py BLOBS OUT: makes cam-<sensor>.bin for files/camera/miatoll_camera.c from the phone's
/vendor/lib64/camera/com.qti.sensormodule.sunny_<sensor>.bin. The results hold Xiaomi's register lists, so they are not in git."""
import struct, sys
# which of the vendor's modes; the front's first is slower and needs 1249 registers more
SENSORS = {'ov32a1q': (1, 2), 'gc8034': (0,), 's5kgw1': (1, 3)}
CPHY = {'s5kgw1'}  # its lanes have three wires, where 7 symbols carry 16 bits

def u(x): return struct.unpack(f'<{len(x) // 8}Q', x)
def load(path):
    b = open(path, 'rb').read(); names, size, off = struct.unpack_from('<QQ8xQ', b, 0xa8)
    d = b[off:]; s = {}
    for i in range(names, names + size, 0x48):
        o, n = struct.unpack_from('<QQ', b, i + 56); s[struct.unpack_from('<Q', b, i)[0]] = (b[i + 8:i + 40].split(b'\0')[0].decode(), d[o:o + n])
    return s
def regs(s, k):
    x = u(s[k][1]); return [(x[i + 2], u(s[x[i + 4]][1])[0]) for i in range(0, len(x), 10)]
def after(s, k): return next(i for i in sorted(s) if i > k and s[i][0] == 'regSetting')

for name, wanted in SENSORS.items():
    s = load(f'{sys.argv[1]}/com.qti.sensormodule.sunny_{name}.bin')
    head = u(next(v for n, v in s.values() if n == 'sensorDriverData')); reg, chip = head[8], head[9]
    res = u(next(v for n, v in s.values() if n == 'resolutionData')); modes, lists = [], []
    for m in wanted:
        r = res[m * 32:m * 32 + 32]; w, h = u(s[r[2]][1])[4:6]; hts, vts, clock, lanes = r[3], r[4], r[7], r[11]
        fps = struct.unpack('<d', struct.pack('<Q', r[10]))[0]; order = r[0]
        if vts < h: vts = h + 56  # GalaxyCore counts only part of the frame here
        while fps > 31: fps /= 2; vts *= 2
        hts *= -(-(w + 16) // hts)  # sensors with several readouts per clock: a line must be longer than the picture
        rl = regs(s, r[19]); lists.append(rl)
        symbols = clock * 10 // lanes * 7 // 16 if name in CPHY else clock * 10 // lanes
        modes.append(struct.pack('<5I2Q', w, h, hts, vts, len(rl), symbols // 2, round(hts * vts * fps)))
        print(name, f'{w}x{h}', f'{fps:g} fps', lanes, 'lanes', f'{clock * 10 / lanes / 1e6:g} Mbit/s', len(rl), 'registers')
    last = max(k for k in s if s[k][0] == 'resolutionData'); after_modes = [k for k in sorted(s) if s[k][0] == 'regSetting']
    count = len(res) // 32; on, off = after_modes[count], after_modes[count + 1]
    init = after(s, next(k for k in s if s[k][0] == 'initSettings'))
    # The slave header describes the ID read. The OV32A1Q has a 16-bit
    # chip ID but uses 8-bit register writes, including stream enable.
    addr, val = u(s[init][1])[5:7]
    if addr not in (1, 2) or val not in (1, 2):
        raise ValueError(f'{name}: unsupported register width {addr}/{val}')
    a = [regs(s, init), regs(s, on), regs(s, off)]
    out = struct.pack('<4s10H', b'MCAM', reg, chip, addr, val, lanes, order, len(modes), *map(len, a)) + b''.join(modes)
    out += b''.join(struct.pack('<HH', *x) for l in a + lists for x in l)
    open(f'{sys.argv[2]}/cam-{name}.bin', 'wb').write(out); print(name, hex(chip), 'on', a[1], 'off', a[2], len(out), 'bytes')
