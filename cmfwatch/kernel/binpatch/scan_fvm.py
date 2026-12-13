import sys,struct,re
from capstone import *
img=open('old_Image','rb').read()
syms=[]
for l in open('syms.txt'):
    p=l.split()
    if len(p)>=3: syms.append((int(p[0],16),p[2]))
syms.sort()
TEXT=0xffffff8010080000
def off(a): return a-(TEXT)
FV=0xffffff8010301880
import bisect
addrs=[a for a,_ in syms]
def name(a):
    i=bisect.bisect_right(addrs,a)-1; return syms[i][1],a-syms[i][0]
md=Cs(CS_ARCH_ARM64,CS_MODE_ARM)
# scan whole text of region of interest: find all `bl find_vm_area`
hits=[]
for a in range(0xffffff8010080000,0xffffff8010a00000,4):
    w=struct.unpack_from('<I',img,off(a))[0]
    if (w>>26)==0b100101:
        imm=w&0x3ffffff
        if imm&0x2000000: imm-=1<<26
        if a+imm*4==FV: hits.append(a)
print(len(hits),'calls to find_vm_area')
for a in hits:
    n,o=name(a); print(hex(a),n,'+',hex(o))
