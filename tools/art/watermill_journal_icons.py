"""Recompose original Android sprites into nine unique MIDP diary illustrations.

The figures use the native 66 px journal scale, the game's own contours and
shadows, and no invented badge background. Only the diary icons are new.
The packaged .rgba.z assets mean the normal build does not need Pillow.
"""
import argparse
from functools import lru_cache
from pathlib import Path
import sys
from zipfile import ZipFile
import zlib

from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageOps

ROOT=Path(__file__).resolve().parents[2]
sys.path.insert(0,str(ROOT))
from tools.expansion.wheel_art import rgba_frame
from tools.sprites import shards

SIZE=66
SCALE=3
NAMES=('letter','crate','tools','wheel','flour','bread','honey-letter','notebook','basket')


class Illustrations:
    def __init__(self,apk):
        self.apk=apk

    @lru_cache(maxsize=2)
    def pack(self,group):
        return [b for shard in shards(self.apk,f'assets/800x480/{group}').values() for b in shard]

    def motif(self,group,sheet,frame):
        parts=rgba_frame(self.pack(group)[sheet],frame)
        x0=min(x for x,y,w,h,p in parts);y0=min(y for x,y,w,h,p in parts)
        x1=max(x+w for x,y,w,h,p in parts);y1=max(y+h for x,y,w,h,p in parts)
        im=Image.new('RGBA',(x1-x0,y1-y0))
        for x,y,w,h,pixels in parts:
            im.alpha_composite(Image.frombytes('RGBA',(w,h),bytes(pixels)),(x-x0,y-y0))
        return im.crop(im.getbbox())

    @staticmethod
    def put(dst,source,box,angle=0,mirror=False,fill=False):
        x,y,w,h=(int(v*SCALE) for v in box)
        if mirror:source=ImageOps.mirror(source)
        if angle:source=source.rotate(angle,Image.Resampling.BICUBIC,expand=True)
        if fill:
            tile=source.resize((w,h),Image.Resampling.LANCZOS)
        else:
            ratio=min(w/source.width,h/source.height)
            tile=source.resize((round(source.width*ratio),round(source.height*ratio)),Image.Resampling.LANCZOS)
        dst.alpha_composite(tile,(x+(w-tile.width)//2,y+(h-tile.height)//2))

    def wheel(self):
        # Front flywheel from the actual extractor: leave out its orange
        # housing and keep the bevels, spokes, hub and perspective.
        ring=self.motif(9,183,0).crop((0,4,29,47))
        mask=Image.new('L',ring.size)
        ImageDraw.Draw(mask).ellipse((0,0,28,42),fill=255)
        alpha=ImageChops.multiply(ring.getchannel('A'),mask)
        warm=ImageOps.colorize(ImageOps.grayscale(ring),'#3b2522','#fff0b8',mid='#975625',midpoint=126)
        warm=Image.blend(warm,ImageEnhance.Color(ring.convert('RGB')).enhance(.8),.21).convert('RGBA')
        warm.putalpha(alpha)
        return warm

    def badge(self,name):
        art=Image.new('RGBA',(SIZE*SCALE,SIZE*SCALE))
        sprite=self.motif; put=self.put
        if name=='letter':
            # The native envelope, plus the postage corner of Harold's mail.
            put(art,sprite(11,1,12),(2,2,61,64))
            letter=sprite(9,97,0)
            put(art,letter.crop((558,5,723,95)),(37,14,15,10),angle=15)
            # Wax seal: a recolored, embossed 3D star from the original HUD.
            stamp=sprite(11,1,37)
            wax=ImageOps.colorize(ImageOps.grayscale(stamp),'#632b25','#ffcf87',mid='#bd5632').convert('RGBA')
            wax.putalpha(stamp.getchannel('A'))
            put(art,wax,(28,35,17,17),angle=16)
        elif name=='crate':
            # Actual wooden box; planks and a cobble announce repair materials.
            put(art,sprite(11,35,11),(2,9,63,57))
            board=sprite(11,20,141)
            brown=ImageOps.colorize(ImageOps.grayscale(board),'#512704','#f4ab53',mid='#a65b26').convert('RGBA')
            brown.putalpha(board.getchannel('A'))
            put(art,brown,(7,7,51,24),angle=17)
            put(art,sprite(9,9,0),(36,1,27,25))
        elif name=='tools':
            # The two original farm tools, crossed over the native plank.
            board=sprite(11,20,141)
            brown=ImageOps.colorize(ImageOps.grayscale(board),'#5e331a','#edb45c',mid='#ab6834').convert('RGBA')
            brown.putalpha(board.getchannel('A'))
            put(art,brown,(4,35,58,26),angle=-11)
            put(art,sprite(11,1,9),(1,1,59,62),mirror=True,angle=-12)
            put(art,sprite(11,1,10),(7,1,57,63),angle=-10)
        elif name=='wheel':
            put(art,self.wheel(),(0,1,56,64),angle=-12,fill=True)
            put(art,sprite(11,20,234),(36,35,29,29),angle=-10)
        elif name=='flour':
            # The exact flour from the recipe catalog, flanked by wheat.
            put(art,sprite(11,9,4),(0,1,34,49),angle=12)
            put(art,sprite(11,53,0),(8,6,57,58))
        elif name=='bread':
            # Bread from the original inventory, laid beside the delivery letter.
            put(art,sprite(11,1,12),(31,0,33,35),angle=-9)
            put(art,sprite(11,87,0),(1,4,62,62))
        elif name=='honey-letter':
            put(art,sprite(11,1,12),(1,0,55,54),angle=9)
            put(art,sprite(11,2,7),(27,23,38,44))
        elif name=='notebook':
            put(art,sprite(11,1,14),(1,1,61,64),angle=-7)
            put(art,sprite(11,9,4),(33,30,30,34),angle=26)
        elif name=='basket':
            put(art,sprite(9,35,0),(0,18,66,46))
            put(art,sprite(11,53,0),(4,-1,39,41))
            put(art,sprite(11,53,0),(29,6,38,44),mirror=True)
        else:raise ValueError(name)
        return art.resize((SIZE,SIZE),Image.Resampling.LANCZOS)


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--apk',type=Path,default=ROOT/'assets/provenance/original.apk')
    p.add_argument('--out',type=Path,default=ROOT/'assets/watermill')
    p.add_argument('--preview',type=Path,help='optional PNG raster strip of the icons')
    args=p.parse_args()
    args.out.mkdir(parents=True,exist_ok=True)
    with ZipFile(args.apk) as apk:
        src=Illustrations(apk)
        preview=Image.new('RGB',(SIZE*len(NAMES),SIZE),'#3185c7')
        for i,name in enumerate(NAMES):
            art=src.badge(name)
            (args.out/f'journal-{name}.rgba.z').write_bytes(zlib.compress(art.tobytes(),9))
            preview.paste(art,(i*SIZE,0),art)
        if args.preview:preview.save(args.preview)


if __name__=='__main__':
    main()
