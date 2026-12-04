"""Normalize the isolated construction sprite to the restored actor's anchors.

Pillow is needed only to regenerate artwork, not to build the game.
"""
import argparse
from pathlib import Path
from PIL import Image


def export(source, destination):
    art = Image.open(source).convert('RGBA')
    alpha = art.getchannel('A')
    if alpha.getextrema() != (0, 255):
        raise ValueError('Use an isolated sprite with transparency')
    painted = alpha.point(lambda p: 255 if p >= 38 else 0).getbbox()
    if not painted:
        raise ValueError('Empty construction sprite')
    art = art.crop(painted)
    room = Image.new('RGBA', (236, 207))
    art.thumbnail((232, 203), Image.Resampling.LANCZOS)
    # Match the restored mill. Keep the ground contact at the bottom and
    # center it in the same cell so the hit box does not jump with the clock.
    room.alpha_composite(art, ((room.width-art.width)//2,room.height-art.height-1))
    for size, layout in enumerate((room,room.resize((118,103),Image.Resampling.LANCZOS))):
        stored = layout.transpose(Image.Transpose.ROTATE_270)
        indexed = stored.quantize(224, method=Image.Quantize.FASTOCTREE, dither=Image.Dither.NONE)
        indexed.save(destination/f'gf3-watermill-work-{size}.png',optimize=True)


if __name__=='__main__':
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('transparent_art',type=Path)
    p.add_argument('--out',type=Path,default=Path(__file__).resolve().parents[2]/'assets/watermill')
    arg=p.parse_args()
    export(arg.transparent_art,arg.out)
