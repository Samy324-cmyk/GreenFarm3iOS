"""Reuse retail Android UI pixels; compose one-pixel slices as the native renderer."""
import struct
import zlib
from tools.sprites import android_modules, geometry, shards
from tools.world import entries, table


def _png(pixels, width, height):
    # All of the game's HUD draws to a clockwise portrait framebuffer.
    # Keep original pixels (including alpha) rather than redrawing the frames.
    def chunk(kind, payload):
        return (struct.pack('>I',len(payload))+kind+payload+
                struct.pack('>I',zlib.crc32(kind+payload)&0xffffffff))
    scan=bytearray()
    for raw_y in range(width):
        scan.append(0)
        for raw_x in range(height):
            p=4*((height-1-raw_x)*width+raw_y)
            scan+=pixels[p:p+4]
    return (b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',height,width,8,6,0,0,0))+
            chunk(b'IDAT',zlib.compress(scan,9))+chunk(b'IEND',b''))


def _frame(source, number, slices=0, shrink=1, repeat=1):
    sig,loc,reader,_,extra=geometry(source)
    _,colors,palette,blocks=android_modules(sig,loc,reader,extra)
    length,start,_=sig[3][number]
    parts=sig[1][start:start+length]
    bounds=[(x,y,x+sig[0][i][1],y+sig[0][i][2]) for i,x,y,_,_,_ in parts]
    left=min(x for x,y,r,b in bounds)
    top=min(y for x,y,r,b in bounds)
    width=max(r for x,y,r,b in bounds)-left
    height=max(b for x,y,r,b in bounds)-top
    out=bytearray(4*width*height)
    for part,(i,x,y,pal,flags,_) in enumerate(parts):
        kind,w,h,_,_=sig[0][i]
        if kind!=0 or flags&~3:
            raise ValueError('Unknown Android watermill menu part')
        dw=w;dh=h
        if slices in (2,9) and part>= (2 if slices==2 else 4):
            if w==1:dw=width-2*(x-left)
            if h==1:dh=height-2*(y-top)
        for dy in range(dh):
            sy=0 if h==1 else h-1-dy if flags&2 else dy
            for dx in range(dw):
                sx=0 if w==1 else w-1-dx if flags&1 else dx
                index=blocks[i][sy*w+sx]+pal*colors
                b,g,r=palette[index*3:index*3+3]
                if (r,g,b)!=(255,0,255):
                    pos=4*((y-top+dy)*width+x-left+dx)
                    out[pos:pos+4]=bytes((r,g,b,255))
    if shrink>1:
        w,h=(width+shrink-1)//shrink,(height+shrink-1)//shrink
        out=bytearray().join(out[4*(y*width+x):4*(y*width+x)+4]
                   for y in range(0,height,shrink) for x in range(0,width,shrink))
        width,height=w,h
    if repeat>1:
        if width!=1 or height!=14:
            raise ValueError("Expected the original timer fill column")
        out=b"".join(out[4*y:4*y+4]*repeat for y in range(height))
        width=repeat
    return _png(out,width,height)


def watermill_menu(apk):
    banks=[b for v in shards(apk,'assets/800x480/11').values() for b in v]
    # The action and close buttons now use the live MIDlet control renderer.
    # 35: confirmation panel; 234: duration clock; 114: farm-bills icon.
    selections={
        'plate':(20,35,9,1),'clock':(20,234,0,1),'bills':(20,114,0,1),
        'recipe-info':(20,196,9,1),'check':(20,223,0,1),'next':(20,129,0,1),
    }
    # Product IDs shared with the APK. Resolve the artwork from Android's
    # catalog: the kitchen sprite banks are numbered differently in MIDP.
    products=table(entries(apk.read('assets/800x480/13'))[1])[1]
    for name,product in (('wheat',9),('flour',28),('wool',3)):
        bank,frame=products[product][3:5]
        selections[name]=(bank,frame,0,1 if product==3 else 2)
    art={'gf3-watermill-ui-'+k+'.png':_frame(banks[s],f,m,n)
         for k,(s,f,m,n) in selections.items()}
    # The ported atlas ends before Android's rounded clock surround.
    # Build the fill once and crop the running length in the MIDP framebuffer.
    for name,frame,repeat in (('track',288,1),('fill',160,147),('cap',161,1)):
        art['gf3-watermill-ui-'+name+'.png']=_frame(banks[20],frame,repeat=repeat)
    world=[b for v in shards(apk,'assets/800x480/9').values() for b in v]
    for index,frame in enumerate((4,6,8,10)):
        art['gf3-watermill-dust-'+str(index)+'.png']=_frame(world[13],frame,0,4)
    return art
