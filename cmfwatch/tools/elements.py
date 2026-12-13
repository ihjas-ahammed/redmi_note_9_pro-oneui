import sys, struct
def recs(b, off, end):
    while off+3<=end:
        t=b[off]; n=struct.unpack_from('<H',b,off+1)[0]; yield t, off, b[off+3:off+3+n]; off+=3+n
for f in sys.argv[1:]:
    b=open(f,'rb').read(); print('=====', f, len(b))
    rl=struct.unpack_from('<H',b,37)[0]
    for st,so,sd in recs(b,39,39+rl):
        print(f' section [{st:02x}]')
        for et,eo,ed in recs(b,so+3,so+3+len(sd)):
            if et==0x86: print('   name', ed.rstrip(b"\0").decode(errors="replace")); continue
            parts=[]
            for rt,ro,rd in recs(b,eo+3,eo+3+len(ed)):
                if rt==0x01:
                    x,y,w,h=struct.unpack_from('<HHHH',rd,0)
                    i=rd.find(b'\x61',14)
                    mid=rd[8:i].hex(' ') if i>0 else rd[8:].hex(' ')
                    img=''
                    if i>0:
                        c,o=struct.unpack_from('<HI',rd,i+1); img=f' img x{c}@{o:#x}'; tail=rd[i+7+2*c:]
                        if tail: img+=' tail:'+tail.hex(' ')
                    parts.append(f'pos({x},{y}) size({w},{h}) mid[{mid}]{img}')
                elif rt==0x08:
                    parts.append('bg08 '+rd.hex(' '))
                else: parts.append(f'{rt:02x}:{rd.hex(" ")}')
            print(f'   <{et:02x}> '+' | '.join(parts))
