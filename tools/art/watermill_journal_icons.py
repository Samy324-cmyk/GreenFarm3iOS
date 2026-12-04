"""Generate the five journal badge overlays (build does not need Pillow)."""
from pathlib import Path
from PIL import Image, ImageDraw
import zlib

SIZE=66
S=3
ROOT=Path(__file__).resolve().parents[2]/'assets/watermill'
outline='#593215'
gold='#f6c45a'
wood='#ad662e'
dark='#703d21'
cream='#fff0c8'
shadow='#624322'

def badge(tile):
    art=Image.new('RGBA',(SIZE*S,SIZE*S))
    d=ImageDraw.Draw(art)
    def pts(values):
        return [(x*S,y*S) for x,y in values]
    def box(values):
        return tuple(v*S for v in values)
    def ellipse(bounds,c,edge=None,w=1):
        d.ellipse(box(bounds),fill=c,outline=edge,width=w*S)
    def poly(p,c,e=None):
        d.polygon(pts(p),fill=c)
        if e:line(p+[p[0]],e,2)
    def line(p,c,w=2):
        d.line(pts(p),fill=c,width=w*S,joint='curve')
    def roundrect(bounds,radius,c,edge,w=1):
        d.rounded_rectangle(box(bounds),radius*S,fill=c,outline=edge,width=w*S)

    # Blue rim echoes the dog and bee journal badges. The gold rim catches
    # light at the top; the object silhouette remains distinct at HUD scale.
    ellipse((2,4,63,64),'#152d43','#112b40',2)
    ellipse((3,1,62,61),'#134972','#133958',2)
    ellipse((6,4,59,58),'#2baad5','#93ebf1',2)
    ellipse((9,7,56,55),'#2692bf',None)
    ellipse((13,10,43,26),'#6ed7e8',None)
    if tile=='letter':
        roundrect((11,19,54,47),4,'#f4ce82',outline,3)
        poly([(13,42),(26,31),(39,31),(52,43),(52,45),(13,45)],'#fbe2a0')
        poly([(13,21),(52,21),(34,37),(30,37)],cream)
        line([(13,22),(30,37),(34,37),(52,22)],wood,2)
        ellipse((28,31,38,41),'#cf4c3a','#7b352d',1)
        ellipse((30,32,34,36),'#fb7a51',None)
    elif tile=='crate':
        poly([(10,25),(29,17),(56,23),(36,31)],gold,outline)
        poly([(10,25),(36,31),(36,50),(10,45)],wood,outline)
        poly([(36,31),(56,23),(56,43),(36,50)],'#8c4d28',outline)
        line([(13,31),(34,36),(53,29)],'#d98942',2)
        line([(13,34),(34,39),(53,32)],dark,1)
        line([(13,39),(34,44),(53,37)],dark,1)
        line([(15,26),(14,44)],gold,3)
        line([(32,30),(32,47)],gold,3)
        line([(40,33),(51,43)],'#b87542',3)
        for x,y in [(15,29),(14,42),(32,33),(32,45),(50,27),(51,40)]:
            ellipse((x-1,y-1,x+1,y+1),outline)
    elif tile=='wheel':
        ellipse((11,11,55,55),dark,outline,3)
        ellipse((14,13,52,52),gold)
        ellipse((18,17,48,48),'#1b789d',outline,2)
        for pair in [((19,20),(47,45)),((20,45),(46,20)),((18,33),(48,33)),((33,18),(33,48))]:
            line(list(pair),dark,6)
            line([(x,y-1) for x,y in pair],wood,3)
        ellipse((26,26,40,40),gold,outline,2)
        ellipse((30,30,36,36),dark,outline)
        line([(16,24),(21,18),(28,15)],'#fff2b6',3)
        line([(44,48),(49,43),(51,38)],'#d68b40',3)
    elif tile=='flour':
        poly([(23,18),(41,18),(39,24),(44,29),(50,44),(47,50),(40,53),(22,53),(15,49),(14,43),(22,29),(27,24)],cream,outline)
        poly([(24,19),(41,19),(38,22),(27,22)],gold)
        poly([(38,26),(44,31),(49,43),(46,49),(41,51),(42,37)],'#d99d57')
        line([(25,25),(40,25)],wood,3)
        line([(26,26),(22,31)],'#ffdf8d')
        line([(31,46),(38,33)],wood,2)
        for x,y in [(33,41),(37,37),(36,41),(39,34)]:
            ellipse((x-2,y-3,x+1,y+1),gold,dark,1)
    elif tile=='bread':
        poly([(11,43),(16,30),(29,22),(42,17),(50,20),(55,26),(55,35),(49,44),(34,52),(23,53),(16,50)],'#d3873c',outline)
        poly([(14,41),(18,31),(30,23),(42,18),(49,21),(53,27),(53,33),(49,37),(39,41),(29,47),(20,49)],gold)
        for x,y in [(22,39),(30,32),(38,26)]:
            line([(x,y-3),(x+6,y),(x+7,y+3)],wood,3)
            line([(x-1,y-3),(x+4,y),(x+5,y+2)],cream,2)
        line([(21,50),(29,49),(42,43),(49,39)],'#a95526',2)
    return art.resize((SIZE,SIZE),Image.Resampling.LANCZOS)

if __name__=='__main__':
    for key in ('letter','crate','wheel','flour','bread'):
        icon=badge(key)
        (ROOT/f'journal-{key}.rgba.z').write_bytes(zlib.compress(icon.tobytes(),9))
