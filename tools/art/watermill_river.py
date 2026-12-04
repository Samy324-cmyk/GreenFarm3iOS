"""Bake the shoreline contact and twelve animated phases for the restored mill.

Work in the landscape view. The actor moves toward the river; scenery already
under that position supplies the water color behind this translucent layer.
Keep the building foundation and worksite art unchanged.
"""
from math import cos, pi, sin
from pathlib import Path
from PIL import Image, ImageDraw

PHASES = 12
PERIOD = 6
SIZE = (246, 220)
ORIGIN = (7, 0)  # let droplets extend just past the old front wheel silhouette


def clean_restored(path):
    original = Image.open(path).convert('RGBA').transpose(Image.Transpose.ROTATE_90)
    px = original.load()
    for y in range(157, original.height):
        for x in range(130):
            r, g, b, a = px[x, y]
            # Strip previously printed grass, channel and bubble accents under
            # the wheel. Leave the orange paddles, wall and footing in place.
            if (x < 117 and g > r * 1.16 and b < g * .76) or (
                    y > 181 and (b > r * 1.2 or (y > 184 and x < 103 and min(r,g,b) > 150))):
                px[x, y] = (0, 0, 0, 0)
    return original


def contact_frame(original, step):
    art = Image.new('RGBA', SIZE)
    art.alpha_composite(original, ORIGIN)
    phase = step * 2 * pi / PERIOD
    # World's bank cuts across the wheel on a diagonal; the translucent
    # surface occludes the submerged rim without adding an opaque blue tile.
    line = [(10,152),(22,157),(36,163),(52,169),(72,176),(91,183),(110,192),(118,199)]
    line = [(x + ORIGIN[0],y + round(1.3*sin(phase+x*.075))) for x,y in line]
    for i in range(len(line)-1):
        xa,ya=line[i];xb,yb=line[i+1]
        for x in range(xa,xb):
            wy=round(ya+(yb-ya)*(x-xa)/(xb-xa))
            for y in range(wy,min(SIZE[1],212)):
                r,g,b,a=art.getpixel((x,y))
                if a and (x<104 or (r>g*1.17 and r>b*1.25)):
                    depth=min(1,(y-wy)/13)
                    opacity=.53+.31*depth
                    art.putpixel((x,y),(int(r*(1-opacity)+12*opacity),
                              int(g*(1-opacity)+150*opacity),
                              int(b*(1-opacity)+208*opacity),a))
    # Draw the surface at 3x and reduce once: small crescent foam lines look
    # hand-painted without a hard blue outline at either of the supported zooms.
    s=3
    water=Image.new('RGBA',(SIZE[0]*s,SIZE[1]*s)); d=ImageDraw.Draw(water)

    def stroke(pts, color, width=1):
        d.line([(int(x*s),int(y*s)) for x,y in pts],fill=color,width=max(1,round(width*s)),joint='curve')

    for band in range(3):
        p=((step+band*2)%PERIOD)/PERIOD
        x0=22-9*p+band*13
        y0=177+14*p+band*4
        length=48+20*p-band*5
        pts=[(x0+length*q,y0+length*q*.24+(2+3*p)*sin(pi*q)) for q in [i/15 for i in range(16)]]
        stroke(pts,(69,203,243,int(144*(1-p)+40)),2.4-band*.30)
        stroke(pts[2:12],(188,243,249,int(177*(1-p)+46)),1.20-band*.10)
    for k,(xx,yy,dx,hh,radius) in enumerate([
            (26,164,-13,13,2.1),(37,170,-16,18,2.7),(42,174,-11,10,1.4),
            (48,175,9,13,1.75),(61,179,17,11,2.2),(72,185,20,8,1.5),
            (31,171,-22,7,1.35),(55,177,13,5,1.3),(78,187,16,4,1.0)]):
        p=((step*2+(k%5)*2+(step//6)*(k%3))%(PERIOD*2))/(PERIOD*2)
        x=xx+ORIGIN[0]+dx*p;y=yy-4*p*(1-p)*hh+p*4
        ra=radius*(1-.43*p)
        strength=int(248*(1-p*.83))
        d.ellipse(((x-ra)*s,(y-ra*.78)*s,(x+ra)*s,(y+ra*.83)*s),
                  fill=(125,224,249,strength))
        d.ellipse(((x-ra*.55)*s,(y-ra*.62)*s,(x+ra*.34)*s,(y+ra*.13)*s),
                  fill=(226,252,255,strength))
        if k in (1,4) and p < .45:
            stroke([(xx+ORIGIN[0]+dx*min(p+.09,t), yy-4*t*(1-t)*hh+t*4)
                    for t in [i*p/11 for i in range(12)]],(197,245,252,122),1.05)
    art.alpha_composite(water.resize(SIZE, Image.Resampling.LANCZOS))
    return art


def generate(directory):
    directory=Path(directory)
    dry=[clean_restored(directory/f'gf3-watermill-0-{i}.png') for i in range(4)]
    for n in range(PHASES):
        im=contact_frame(dry[n//3],n)
        for level,div in enumerate((1,2)):
            sprite=im.resize((SIZE[0]//div,SIZE[1]//div),Image.Resampling.LANCZOS)
            sprite=sprite.transpose(Image.Transpose.ROTATE_270)
            # Keep the flow's semitransparent edge as well as the fixed wheel colors.
            sprite.save(directory/f'gf3-watermill-river-{level}-{n:02}.png',optimize=True)


if __name__=='__main__':
    generate(Path(__file__).resolve().parents[2]/'assets/watermill')
