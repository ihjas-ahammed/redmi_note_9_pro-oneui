import sys, struct
def tlv(b, off, end, depth, out):
    while off + 3 <= end:
        t = b[off]; n = struct.unpack_from('<H', b, off+1)[0]; d = b[off+3:off+3+n]
        if off+3+n > end: out.append('  '*depth + f'!! overflow tag {t:02x} len {n} at {off:#x}'); return
        # guess container: try parse children fully
        kids=[]
        if t < 0x80 and n >= 3 and try_parse(b, off+3, off+3+n):
            out.append('  '*depth + f'[{t:02x}] len={n} @ {off:#x}')
            tlv(b, off+3, off+3+n, depth+1, out)
        else:
            s = d.rstrip(b'\0')
            txt = s.decode() if s and all(32<=c<127 for c in s) else d[:24].hex(' ')
            out.append('  '*depth + f' {t:02x} len={n}: {txt}{" ..." if n>24 and not (s and all(32<=c<127 for c in s)) else ""}')
        off += 3+n
def try_parse(b, off, end):
    while off < end:
        if off+3 > end: return False
        n = struct.unpack_from('<H', b, off+1)[0]; off += 3+n
    return off == end
b = open(sys.argv[1],'rb').read()
out=[]; tlv(b, 36, 36+3+struct.unpack_from('<H',b,37)[0], 0, out); print('\n'.join(out))
h=struct.unpack_from('<IIII',b,0x14); print('hdr 0x14..:', [hex(x) for x in h], 'filelen', hex(len(b)))
