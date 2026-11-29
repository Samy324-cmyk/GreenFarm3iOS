"""Render specific original Android ASprite frames to independent MIDP PNGs.

The wheel panel uses multi-page textures and per-pixel alpha. Direct PNGs
avoid the shared native sprite/animation cache, including the shop price sheet.
"""
import struct
import zlib
from tools.sprites import geometry, indices, shards
from tools.world import entries, table

def png(w,h,rgba):
    def chunk(name,data):
        return struct.pack('>I',len(data))+name+data+struct.pack('>I',zlib.crc32(name+data)&0xffffffff)
    scan=b''.join(b'\0'+rgba[y*w*4:(y+1)*w*4] for y in range(h))
    return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>2I5B',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(scan,9))+chunk(b'IEND',b'')

def rgba_frame(blob,frame):
    shape,locations,r,flags,extra=geometry(blob)
    pixel,mode,pages=r.num('H'),r.num('H'),r.num('B')
    if pixel not in (0x8808,0x8888):raise ValueError('Unexpected wheel palette')
    palettes=[]
    for _ in range(pages):
        variants,colors=r.num('B'),r.num('B') or 256
        stride=4 if pixel==0x8888 else 3
        raw=r.take(variants*colors*stride)
        palettes.append((colors,[tuple(raw[i:i+3][::-1]) for i in range(0,colors*stride,stride)]))
    atlases=[]
    for n,pal in palettes:
        w,h=r.num('H'),r.num('H');raw=r.take(r.num('I'))
        if pixel==0x8888:
            if mode!=0xa562 or len(raw)!=2*w*h:raise ValueError('Unknown alpha atlas')
            ix,alpha=raw[1::2],raw[::2]
        else:
            ix=indices(raw,mode,w*h,n);alpha=None
        atlases.append((w,h,pal,ix,alpha))
    count,first,_=shape[3][frame]
    parts=[]
    for m,x,y,pal,transform,custom in shape[1][first:first+count]:
        kind,w,h,color,params=shape[0][m]
        if pal or custom:raise ValueError('Unexpected original wheel palette transform')
        if kind==254:
            # APK panel 45 contains solid ARGB rectangles, including rotated
            # border segments. They have no texture coordinates.
            if transform&~7:raise ValueError('Unexpected rectangle transform')
            if transform&4:w,h=h,w
            rgba=bytes(((color>>16)&255,(color>>8)&255,color&255,(color>>24)&255))
            parts.append((x,y,w,h,rgba*(w*h)))
            continue
        if kind!=0 or transform&~3:raise ValueError('Unexpected original wheel frame transform')
        page,u,v=locations[m]
        aw,ah,colors,ix,alpha=atlases[page]
        if u+w>aw or v+h>ah:raise ValueError('Frame outside APK atlas')
        pixels=bytearray(w*h*4)
        for yy in range(h):
            for xx in range(w):
                index=(v+(h-1-yy if transform&2 else yy))*aw+u+(w-1-xx if transform&1 else xx)
                rgb=colors[ix[index]]
                a=alpha[index] if alpha is not None else (0 if rgb==(255,0,255) else 255)
                pos=(yy*w+xx)*4
                pixels[pos:pos+4]=bytes((*rgb,a))
        parts.append((x,y,w,h,pixels))
    return parts

def blit(dst,w,h,parts,x=0,y=0):
    for ox,oy,pw,ph,rgba in parts:
        for yy in range(ph):
            dy=y+oy+yy
            if not 0<=dy<h:continue
            for xx in range(pw):
                dx=x+ox+xx
                if not 0<=dx<w:continue
                si=(yy*pw+xx)*4;di=(dy*w+dx)*4
                a=rgba[si+3]
                if a==255:dst[di:di+4]=rgba[si:si+4]
                elif a:
                    old=dst[di+3];out=a+old*(255-a)//255
                    for k in range(3):dst[di+k]=(rgba[si+k]*a+dst[di+k]*old*(255-a)//255)//out
                    dst[di+3]=out

def portrait(w,h,pixels):
    result=bytearray(w*h*4)
    for y in range(h):
        for x in range(w):
            i=(y*w+x)*4;j=(x*h+h-1-y)*4
            result[j:j+4]=pixels[i:i+4]
    return png(h,w,result)

def single(parts,scale=1):
    left=min(p[0] for p in parts);top=min(p[1] for p in parts)
    w=max(x+a for x,y,a,b,p in parts)-left
    h=max(y+b for x,y,a,b,p in parts)-top
    data=bytearray(w*h*4);blit(data,w,h,parts,-left,-top)
    if scale!=1:
        data=bytearray(b''.join(bytes(data[(y*w+x)*4:(y*w+x)*4+4])*scale for y in range(h) for _ in range(scale) for x in range(w)))
    return portrait(w*scale,h*scale,data)

def shop_bill(apk):
    source=[b for group in shards(apk,'assets/800x480/11').values() for b in group]
    return single(rgba_frame(source[38],0))

def offer_clock(apk):
    source=[b for group in shards(apk,'assets/800x480/11').values() for b in group]
    return single(rgba_frame(source[48],14))

def stretched(parts,width,height):
    """Expand the original 1px fill strips to the next module origin.
    The Android ASprite renderer does this at runtime for frame 166,198,12,13,167.
    """
    result=[]
    for x,y,w,h,pixels in parts:
        ww,hh=w,h
        if w==1:
            stops=[xx for xx,yy,aw,ah,_ in parts if xx>x and yy<y+h and yy+ah>y]
            ww=(min(stops) if stops else width)-x
        if h==1:
            stops=[yy for xx,yy,aw,ah,_ in parts if yy>y and xx<x+max(ww,1) and xx+aw>x]
            hh=(min(stops) if stops else height)-y
        if ww<=0 or hh<=0:raise ValueError('Invalid original fill bounds')
        if (ww,hh)!=(w,h):
            pixels=bytes().join(pixels[(min(yy,h-1)*w+min(xx,w-1))*4:(min(yy,h-1)*w+min(xx,w-1))*4+4] for yy in range(hh) for xx in range(ww))
        result.append((x,y,ww,hh,pixels))
    return result

# Exact positions of the six cards, images and purchase buttons in native
# MIDP panel 8 (rows 114..149), not the larger Android IAP layout.
RESOURCE_CARDS=((213,113,289,175,226,221),(381,113,464,175,395,221),
                (550,113,627,175,563,221),(214,273,288,335,226,381),
                (383,273,466,335,395,381),(550,273,629,335,563,381))

def resize_parts(parts,width,height):
    left=min(q[0] for q in parts);top=min(q[1] for q in parts)
    right=max(q[0]+q[2] for q in parts);bottom=max(q[1]+q[3] for q in parts)
    w,h=right-left,bottom-top
    data=bytearray(w*h*4);blit(data,w,h,parts,-left,-top)
    dst=bytes().join(data[((y*h//height)*w+x*w//width)*4:((y*h//height)*w+x*w//width)*4+4]
                     for y in range(height) for x in range(width))
    return [(0,0,width,height,dst)]

def cash_shop_images(apk):
    source=[b for group in shards(apk,'assets/800x480/11').values() for b in group]
    images={}
    card=stretched(rgba_frame(source[20],166),164,150)
    # Frame 167 is the native 139x32 purchase button; frame 198 is
    # the taller Android-only button used by the previous reconstruction.
    green=stretched(rgba_frame(source[20],167),139,32)
    for cash in (True,False):
        canvas=bytearray(bytes((245,227,188,255))*(800*480))
        for sheet,frame,x,y in [(22,2,0,0),(22,0,5,114),(20,12,334,50),(20,120,287,39),(20,13,555,50),(20,121,521,36)]:
            parts=rgba_frame(source[sheet],frame)
            if sheet==20 and frame in (12,13):
                parts=stretched(parts,176 if frame==12 else 138,42)
            blit(canvas,800,480,parts,x,y)
        # Panel 8 uses the original resource illustrations, not package
        # thumbnails or purchase buttons. Highlight only the active resource.
        blit(canvas,800,480,rgba_frame(source[43],5 if cash else 4),51,142)
        selector=bytearray(155*152*4)
        blit(selector,155,152,rgba_frame(source[43],0 if cash else 1),14,9)
        blit(canvas,800,480,[(0,0,155,152,selector)],35,285)
        for i,(x,y,ax,ay,bx,by) in enumerate(RESOURCE_CARDS):
            blit(canvas,800,480,card,x,y)
            blit(canvas,800,480,rgba_frame(source[38 if cash else 37],i),ax,ay)
            blit(canvas,800,480,green,bx,by)
            # Currency icon at the same position as the native amount icon.
            icon=resize_parts(rgba_frame(source[41],1 if cash else 0),23,23)
            blit(canvas,800,480,icon,x+10,y+4)
            # Price icon belongs to the payment resource, not the product.
            if cash:blit(canvas,800,480,resize_parts(rgba_frame(source[41],0),20,20),bx+10,by+6)
        blit(canvas,800,480,rgba_frame(source[33],0),0,0)
        blit(canvas,800,480,rgba_frame(source[20],122),715,10)
        images['gf3-cash-shop.png' if cash else 'gf3-coin-shop.png']=portrait(800,480,canvas)
        if not cash:images['gf3-cash-selector.png']=portrait(155,152,selector)
    return images

HOUSE_FRAMES=(12,13,62,206,246,247,248,251)
def house_images(apk):
    source=[b for group in shards(apk,'assets/800x480/11').values() for b in group]
    images={}
    for frame in HOUSE_FRAMES:
        parts=rgba_frame(source[20],frame)
        width=max(x+w for x,y,w,h,p in parts)
        height=max(y+h for x,y,w,h,p in parts)
        parts=stretched(parts,width,height)
        canvas=bytearray(width*height*4)
        blit(canvas,width,height,parts)
        images['gf3-house-%d.png'%frame]=portrait(width,height,canvas)
    return images

def wheel_images(apk):
    source=[b for group in shards(apk,'assets/800x480/11').values() for b in group]
    # APK panel 45: original background, decorative border, close control.
    canvas=bytearray(bytes((245,227,188,255))*(800*480))
    for sheet,frame,x,y in [(22,2,8,2),(22,0,2,115),(33,0,-2,0),(20,122,716,9)]:
        blit(canvas,800,480,rgba_frame(source[sheet],frame),x,y)
    # Original gold button halves, without the embedded advertisement icon.
    blit(canvas,800,480,rgba_frame(source[41],18)[:2],374,224)
    blit(canvas,800,480,rgba_frame(source[41],1),394,230)
    rim=rgba_frame(source[41],34)
    # Keep the original one-pixel origin; its center is at (157,182).
    data=bytearray(316*412*4);blit(data,316,412,rim)
    tables=entries(apk.read('assets/800x480/13'))
    animal=table(tables[0])[1][4];fertilizer=table(tables[1])[1][5]
    world=[b for group in shards(apk,'assets/800x480/9').values() for b in group]
    # The catalog's shop image is a world atlas ID plus 1000; row[5] is its frame.
    pet=resize_parts(rgba_frame(world[animal[4]-1000],animal[5]),38,38)
    feed=resize_parts(rgba_frame(source[fertilizer[3]],fertilizer[4]),38,38)
    return {'gf3-wheel-animal.png':single(pet),'gf3-wheel-fertilizer.png':single(feed),'gf3-wheel-bg.png':portrait(800,480,canvas),
            'gf3-wheel-rim.png':portrait(316,412,data),
            'gf3-wheel-coin.png':single(rgba_frame(source[41],0)),
            'gf3-wheel-bill.png':single(rgba_frame(source[41],1))}
