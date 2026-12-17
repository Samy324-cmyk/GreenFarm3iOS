"""Three local mill products and their original 66 px inventory illustrations."""
from functools import lru_cache
from tools.catalog_ext import encode_table
from tools.media import read_groups, write_groups
from tools.world import table
from .watermill_menu import _png


PRODUCTS = (
    ('fabric', 'Tela refinada', 224, 194, 12),
    ('sweater', 'Suéter', 552, 480, 27),
    ('socks', 'Calcetines', 266, 230, 14),
)


def add_textiles(catalog, localized):
    rows = table(catalog)[1]
    if len(rows) != 141 or rows[3][1] != 4003:
        raise ValueError('Unexpected barn or wool ID')
    groups = read_groups(localized)
    for i, (_, name, order, sale, bills) in enumerate(PRODUCTS):
        label = (8 << 10) + len(groups[8])
        groups[8].append(name)
        rows.append((141+i, 4141+i, label, 10, 27+i, order, order, sale, sale,
                     0, 4, 18, 1, 1, 1, bills, 0, 0))
    return encode_table(catalog, rows), write_groups(groups)


class Illustration:
    """Layer facets on a supersampled grid with a transparent surround."""
    def __init__(self, size):
        self.side = size * 4
        self.pixels = [None] * (self.side ** 2)

    def put(self, color, *points):
        rgb = bytes.fromhex(color)
        xy = [(x*self.side/66, y*self.side/66) for x,y in zip(points[::2], points[1::2])]
        edges = list(zip(xy, xy[1:]+xy[:1]))
        for y in range(max(0,int(min(p[1] for p in xy))), min(self.side,1+int(max(p[1] for p in xy)))):
            scan = y + .5
            cuts = sorted(round(x+(scan-v)*(u-x)/(w-v)) for (x,v),(u,w) in edges
                          if (v<=scan<w) or (w<=scan<v))
            for start,end in zip(cuts[::2],cuts[1::2]):
                start=max(0,start)
                end=min(self.side,end)
                if end>start:
                    offset=y*self.side
                    self.pixels[offset+start:offset+end]=[rgb]*(end-start)

    def rgba(self):
        out=bytearray()
        for y in range(0,self.side,4):
            for x in range(0,self.side,4):
                block=[self.pixels[(y+j)*self.side+x+i] for j in range(4) for i in range(4)]
                ink=[c for c in block if c]
                if not ink:
                    out.extend(bytes(4))
                else:
                    out.extend(sum(channel)//len(ink) for channel in zip(*ink))
                    out.append((255*len(ink)+8)//16)
        return bytes(out)


def fabric(draw):
    p=draw.put
    # Three folds with a cut edge on the left and a continuous satin ribbon.
    for dx,dy,light,face,edge,crease in (
        (0,17,'6db5c2','358aab','205675','153851'),
        (2,9,'95dce2','5daebc','286c8e','204c6e'),
        (-1,0,'a3f2e7','62c8cf','2889a1','205375')):
        def fold(c,*coords):
            p(c,*(v+(dy if i%2 else dx) for i,v in enumerate(coords)))
        fold(crease,4,21,36,7,60,17,62,20,61,27,58,30,27,43,5,33,3,29,3,24)
        fold(edge,5,22,60,18,60,26,57,29,27,41,5,31)
        fold(face,5,22,26,31,27,41,6,31,4,28)
        fold(light,4,22,6,20,36,8,59,17,59,19,26,33)
        fold('d5fff7',5,22,35,9,37,9,8,22,26,30,58,18,26,33)
        fold(crease,5,25,24,34,24,36,5,27)
        fold(light,6,27,24,36,24,38,6,29)
    p('ac501b',22,12,32,9,54,19,53,48,44,52,43,24)
    p('ef9825',44,24,53,20,52,47,45,50)
    p('ffcf4a',22,13,31,10,53,20,44,25)
    p('fff395',23,13,26,12,47,22,46,48,44,50,43,24)
    p('f6b020',47,29,52,26,52,28,47,31)


def sweater(draw):
    p=draw.put
    p('752236',2,35,7,21,13,14,24,9,27,6,39,6,42,9,53,14,59,21,65,37,
      62,40,63,43,54,48,49,40,50,55,46,59,20,59,16,55,17,39,12,48,3,43,4,40,1,38)
    p('bd2d39',3,36,9,20,16,14,26,10,40,10,52,15,57,21,63,37,53,43,
      47,30,48,55,18,55,19,29,12,43)
    p('ed4533',4,34,10,20,16,15,27,10,39,10,53,16,59,32,52,37,45,23,
      45,46,41,51,20,51,20,21,12,38)
    p('ff7340',7,27,12,18,22,13,17,18,13,28,11,25)
    p('ff6037',21,19,28,15,38,15,44,20,42,44,24,48,21,43)
    p('9e233e',17,30,20,24,19,50,24,53,18,52)
    p('a52035',45,22,49,32,48,47,45,50,46,37)
    p('952238',22,10,26,7,40,7,44,11,40,18,35,20,29,19,25,16)
    p('fff2b3',24,10,27,7,39,7,42,10,39,15,34,17,29,16,26,14)
    p('962135',27,9,30,8,38,8,39,10,36,13,31,13)
    p('fffce3',18,17,26,21,34,22,41,21,49,17,49,20,42,24,34,25,26,24,18,20)
    p('ffedaa',19,28,29,32,38,32,48,28,48,31,38,35,28,35,19,31)
    for x,y in ((23,26),(30,28),(37,28),(44,26)):
        p('fffce2',x-3,y,x,y-3,x+3,y,x,y+3)
    for x,y in ((25,40),(33,44),(41,39)):
        p('d9372a',x-2,y-2,x,y,x+2,y-2,x+1,y+1,x,y+2,x-1,y+1)
    p('f6cc91',4,38,13,42,11,46,5,42)
    p('fff4bf',5,37,13,41,12,43,5,40)
    p('d59b77',53,42,61,38,61,42,55,46)
    p('fff1b9',53,41,61,37,62,39,54,44)
    p('f0b27a',18,51,47,51,48,55,45,57,21,57,18,55)
    p('ffefb6',19,51,46,51,45,55,21,55)
    for x in range(22,46,4):
        p('df995e',x,52,x+1,52,x+1,56,x,56)


def socks(draw):
    p=draw.put
    for dx,dy,edge,dark,main,light in (
        (-16,-5,'503056','8e244e','d63c42','ff7046'),
        (3,4,'18385e','21517d','2889ab','54c5d6')):
        def sock(c,*coords):
            p(c,*(v+(dy if i%2 else dx) for i,v in enumerate(coords)))
        sock(edge,35,9,39,7,58,10,59,14,57,22,55,23,52,39,48,45,30,57,
             24,58,19,56,16,52,16,47,19,43,32,34,35,20,33,18)
        sock(main,37,16,55,18,51,38,48,43,29,56,24,56,19,53,18,47,22,43,34,35)
        sock(dark,50,19,55,19,51,38,48,43,29,56,23,56,21,54,29,52,45,40)
        sock(light,39,20,44,21,40,36,24,47,22,45,35,35)
        sock('ecbe8a',35,11,39,8,57,11,58,13,56,21,34,18)
        sock('fff7cd',36,10,41,9,56,12,54,18,35,16)
        sock(dark,38,11,41,10,54,12,51,14,40,13)
        sock('ffedbd',36,22,54,25,53,28,36,25)
        sock('fff6cf',35,28,53,31,52,33,35,30)
        sock('eeb782',43,43,44,37,47,35,51,35,50,40,46,44)
        sock('fff1bf',44,41,45,37,48,36,50,36,49,39)
        sock('ecb27a',21,43,26,44,31,49,31,54,26,57,20,55,17,51,18,46)
        sock('fff4c9',21,43,26,45,29,49,28,53,23,54,19,51,18,48)
        sock('fffef1',21,45,24,45,21,50,19,49)


@lru_cache(maxsize=6)
def illustration(name,size):
    image=Illustration(size)
    {'fabric':fabric,'sweater':sweater,'socks':socks}[name](image)
    return image.rgba()


def textile_menu():
    return {'gf3-watermill-ui-'+name+'.png':_png(illustration(name,58),58,58)
            for name,*_ in PRODUCTS}
