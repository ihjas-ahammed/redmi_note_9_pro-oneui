import sys, struct, os, lz4.block
from PIL import Image
def walk(b, off, end, acc):
    while off+3 <= end:
        t=b[off]; n=struct.unpack_from('<H',b,off+1)[0]; d=b[off+3:off+3+n]
        i=d.find(b'\x61')
        # scan for image list 61 <count u16> <off u32> then count-1 more u32? collect any absolute offsets that hit valid image headers
        for j in range(len(d)-7):
            if d[j]==0x61:
                c=struct.unpack_from('<H',d,j+1)[0]
                if 0<c<64 and j+7<=len(d):
                    o=struct.unpack_from('<I',d,j+3)[0]
                    if 0x24<o<len(b): acc.add((o,c))
        off+=3+n
def decode(b,o):
    hdr=struct.unpack_from('<I',b,o)[0]; cf=hdr&0x1f; w=(hdr>>10)&0x7ff; h=hdr>>21; dl=struct.unpack_from('<I',b,o+4)[0]
    bpp={4:2,5:3}.get(cf,2)
    px=lz4.block.decompress(b[o+8:o+8+dl],uncompressed_size=w*h*bpp)
    img=Image.new('RGBA',(w,h))
    out=[]
    for k in range(w*h):
        v=px[k*bpp]|(px[k*bpp+1]<<8); r=(v>>11)&31; g=(v>>5)&63; bl=v&31
        a=px[k*bpp+2] if bpp==3 else 255
        out.append((r*255//31,g*255//63,bl*255//31,a))
    img.putdata(out); return img,cf,w,h,8+dl
b=open(sys.argv[1],'rb').read(); od=sys.argv[2]; os.makedirs(od,exist_ok=True)
# images are stored back to back from tree end to footer
o=36+3+struct.unpack_from('<H',b,37)[0]; end=len(b)-36; i=0
while o<end:
    try: img,cf,w,h,sz=decode(b,o)
    except Exception as e: print('stop at',hex(o),e); break
    img.save(f'{od}/{i:02d}_{o:x}_cf{cf}_{w}x{h}.png'); print(i,hex(o),cf,w,h,sz); o+=sz; i+=1
