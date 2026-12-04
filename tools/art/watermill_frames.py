"""Rasterize the restored concept's rotating wheel into small game sprites (Pillow)."""
from pathlib import Path
import argparse
from math import cos,sin,pi
from PIL import Image,ImageDraw

def write_frames(source,out):
    art=Image.open(source).convert('RGBA')
    if art.size!=(1536,1024):
        raise ValueError("Use the approved 1536 x 1024 transparent concept")
    crop=art.getchannel('A').point(lambda a:255 if a>=64 else 0).getbbox()
    # The wheel's near face is an ellipse. Rotate the inner spokes in wheel
    # coordinates and preserve the orange tread outline and the building.
    cx,cy,rx,ry=458,533,155,258
    mask=Image.new('L',art.size)
    ImageDraw.Draw(mask).ellipse((cx-rx,cy-ry,cx+rx,cy+ry),fill=255)
    out.mkdir(parents=True,exist_ok=True)
    for n in range(4):
        t=n*pi/8
        a,b,c,d=(cos(t),sin(t)*rx/ry,-sin(t)*ry/rx,cos(t))
        warp=art.transform(art.size,Image.Transform.AFFINE,(a,b,cx-a*cx-b*cy,c,d,cy-c*cx-d*cy),
                           resample=Image.Resampling.BICUBIC)
        im=Image.composite(warp,art,mask).crop(crop)
        for level,long in enumerate((236,118)):
            wh=(long,round(long*im.height/im.width))
            frame=im.resize(wh,Image.Resampling.LANCZOS).transpose(Image.Transpose.ROTATE_270)
            frame=frame.quantize(colors=208,method=Image.Quantize.FASTOCTREE,dither=Image.Dither.NONE)
            frame.save(out/f'gf3-watermill-{level}-{n}.png',optimize=True)

if __name__=='__main__':
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('concept',type=Path);p.add_argument('out',type=Path)
    a=p.parse_args();write_frames(a.concept,a.out)
