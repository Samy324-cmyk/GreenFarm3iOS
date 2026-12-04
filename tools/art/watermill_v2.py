"""Build companion art for the fan watermill from the existing restored frame."""
from pathlib import Path
from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parents[2] / 'assets/watermill'

def make(size, draw):
    factor=3
    im=Image.new('RGBA',(size[0]*factor,size[1]*factor))
    pencil=ImageDraw.Draw(im)
    def poly(coords, color):
        pencil.polygon([(x*factor,y*factor) for x,y in coords],color)
    def line(coords,color,width):
        pencil.line([(x*factor,y*factor) for x,y in coords],color,width*factor,joint='curve')
    draw(poly,line)
    return im.resize(size,Image.Resampling.LANCZOS)

def crate(p,l):
    p([(4,28),(19,21),(48,35),(33,43),(10,40)],(56,78,17,130))
    p([(4,13),(25,3),(48,14),(29,26)],'#e6a354')
    p([(4,13),(29,26),(29,42),(4,30)],'#a7632c')
    p([(29,26),(48,14),(48,31),(29,42)],'#784723')
    for step in (4,9,14): l([(5,13+step),(28,25+step),(47,14+step)],'#8b501f',1)
    l([(4,13),(25,3),(48,14),(29,26),(4,13),(4,30),(29,42),(48,31),(48,14)],'#643919',2)
    l([(12,17),(32,7),(39,10)],'#f8c275',2)
    l([(10,17),(10,32)],'#d89142',3)
    l([(24,23),(24,39)],'#d89142',3)
    l([(32,27),(45,19),(45,29),(32,37),(32,27)],'#a66a37',2)
    p([(15,18),(23,14),(32,18),(25,22)],'#fff4d1')
    l([(22,17),(25,19),(29,17)],'#bd6341',1)

def construction(p,l):
    p([(26,141),(105,94),(221,131),(202,178),(138,201),(31,180)],(57,76,17,130))
    p([(63,126),(130,93),(201,121),(131,158)],'#c7bda2')
    p([(63,126),(131,158),(131,187),(63,154)],'#9a8f79')
    p([(131,158),(201,121),(201,152),(131,187)],'#746b5d')
    for n in range(3):
        l([(64,130+n*9),(131,162+n*9),(200,125+n*9)],'#675e53',2)
    p([(82,107),(130,81),(182,106),(135,133)],'#d28237')
    p([(82,107),(135,133),(135,158),(82,132)],'#b5622b')
    p([(135,133),(182,106),(182,131),(135,158)],'#944a25')
    for x,top,bottom in [(43,58,154),(83,35,135),(140,74,187),(203,45,151)]:
        l([(x,top),(x,bottom)],'#714421',8)
        l([(x-2,top),(x-2,bottom-3)],'#cd8c46',3)
    for points in [[(43,93),(83,67),(203,76),(140,113),(43,93)],[(43,132),(82,108),(203,115),(140,153),(43,132)],[(44,141),(139,97)],[(142,170),(202,87)]]:
        l(points,'#764323',7)
        l([(x,y-2) for x,y in points],'#e5a758',3)
    p([(64,64),(106,45),(169,59),(151,86),(112,100),(70,89)],'#ba8338')
    p([(64,62),(105,42),(171,56),(152,81),(109,96),(67,85)],'#eac366')
    l([(64,62),(108,76),(170,56)],'#fff1b2',2)
    l([(108,76),(109,96)],'#d78938',2)
    l([(116,33),(118,66)],'#704823',4)
    p([(120,33),(152,28),(145,38),(153,46),(120,50)],'#f2961f')
    p([(121,34),(145,30),(137,39),(122,43)],'#ffcb51')
    p([(17,161),(48,145),(76,156),(48,174),(21,175)],'#cc9c5c')
    l([(18,162),(47,152),(70,159),(45,173)],'#824d25',3)

def save(im,name):
    im.transpose(Image.Transpose.ROTATE_270).save(OUT / ('gf3-watermill-'+name+'.png'), optimize=True)

for name,size,draw in [('crate',(52,45),crate),('site',(236,207),construction)]:
    im=make(size,draw)
    save(im,name+'-0')
    save(im.resize((size[0]//2,size[1]//2),Image.Resampling.LANCZOS),name+'-1')

house=Image.open(OUT/'gf3-watermill-0-0.png').convert('RGBA').transpose(Image.Transpose.ROTATE_90)
house.thumbnail((64,64),Image.Resampling.LANCZOS)
badge=Image.new('RGBA',(70,70))
badge.alpha_composite(house,((70-house.width)//2,(70-house.height)//2))
save(badge,'badge')
