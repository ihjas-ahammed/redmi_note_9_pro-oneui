#!/usr/bin/env python3
"""Two fixes for the 4.14.357-SuperPotato+2 kernel, applied to the shipped Image. Nothing else is touched.

1. mm/vmalloc.c s_stop() never released vmap_purge_lock, so one full read of /proc/vmallocinfo leaked it until reboot.
   s_stop is rewritten to the exact sequence the compiler emits for the corrected source (it fills the 48-byte slot).
2. PF_PERF_CRITICAL shared bit 0x02000000 with PF_MEMSTALL, so every perf-critical kthread counted as stalled on memory.
   It moves to the unused bit 0x10000000. The sites come from compiling the affected files with both values.

usage: psi_vmap_fix.py Image kallsyms.txt sites.json out_Image
"""
import json, struct, sys
src, ksyms, sites, out = sys.argv[1:5]
img = bytearray(open(src, 'rb').read())
sym = {}
for l in open(ksyms):
    p = l.split()
    if len(p) >= 3 and int(p[0], 16): sym.setdefault(p[2], []).append(int(p[0], 16))
base = sym['_stext'][0] - 0x800
rd = lambda o: struct.unpack_from('<I', img, o)[0]
def wr(o, new): struct.pack_into('<I', img, o, new)
adrp_t = lambda pc, w: (pc & ~0xfff) + ((lambda v: v - (1 << 21) if v >> 20 else v)(((w >> 5 & 0x7ffff) << 2) | (w >> 29 & 3)) << 12)
def adrp(pc, target, r=0):
    d = ((target & ~0xfff) - (pc & ~0xfff)) >> 12; assert -(1 << 20) <= d < (1 << 20); d &= 0x1fffff
    return 0x90000000 | (d & 3) << 29 | (d >> 2) << 5 | r
def bl(pc, target):
    d = (target - pc) >> 2; assert -(1 << 25) <= d < (1 << 25); return 0x94000000 | d & 0x3ffffff

# --- 1. s_stop
cand = [a for a in sym['s_stop'] if rd(a - base + 20) == bl(a + 20, sym['_raw_spin_unlock'][0])]
assert len(cand) == 1, cand
stop = cand[0]; start = stop - 0x50
assert start in sym['s_start'] and rd(start - base + 28) == bl(start + 28, sym['mutex_lock'][0]), 's_start does not match'
lock = adrp_t(start + 8, rd(start - base + 8)) + (rd(start - base + 12) >> 10 & 0xfff)   # &vmap_purge_lock, as s_start loads it
o = stop - base; old = [rd(o + 4 * i) for i in range(12)]
assert old[6:] == [0xa8c17bfd, 0xf85f8e5e, 0xd65f03c0] + [0xd503201f] * 3, 's_stop tail does not match'
new = old[:6] + [adrp(stop + 24, lock), 0x91000000 | (lock & 0xfff) << 10, bl(stop + 32, sym['mutex_unlock'][0])] + old[6:9]
for i, w in enumerate(new): wr(o + 4 * i, w)
print('s_stop: vmap_purge_lock at Image+0x%x' % (lock - base))
# --- 2. flag bit
S = json.load(open(sites)); assert len(S) == 15
for fn, off, a, b in S:
    hit = [x - base + off for x in sym[fn] if rd(x - base + off) == a]
    assert len(hit) == 1, (fn, hex(off), hit)
    wr(hit[0], b)
print('flag bit: %d instructions' % len(S))
open(out, 'wb').write(img)
