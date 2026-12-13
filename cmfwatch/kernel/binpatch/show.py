import sys,struct,bisect
from capstone import *
img=open('old_Image','rb').read()
syms=sorted((int(l.split()[0],16),l.split()[2]) for l in open('syms.txt') if len(l.split())>=3)
addrs=[a for a,_ in syms]
def nm(a):
    i=bisect.bisect_right(addrs,a)-1; return syms[i][1]+'+'+hex(a-syms[i][0])
md=Cs(CS_ARCH_ARM64,CS_MODE_ARM)
a=int(sys.argv[1],16); before=int(sys.argv[2]); after=int(sys.argv[3])
s=a-before*4; o=s-0xffffff8010080000
for i in md.disasm(img[o:o+(before+after)*4],s):
    ops=i.op_str
    if i.mnemonic in('bl','b') or i.mnemonic.startswith('b.') or i.mnemonic in('cbz','cbnz','tbz','tbnz'):
        try:
            t=int(ops.split('#')[-1],16); ops+='   <'+nm(t)+'>'
        except: pass
    print('%x %s  %-6s %s%s'%(i.address,'*' if i.address==a else ' ',i.mnemonic,ops,''))
