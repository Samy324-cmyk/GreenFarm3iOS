"""Expand the original quest registry, completion array and journal navigation."""
from tools.timing.classfile import ClassFile, code_parts, pack_code, u2
from .hives import patch_code


def patch_retrieval_batches(data):
    """Only place the next journal search when the previous farm crates are gone."""
    cf = ClassFile(data)
    marker_type = cf.intern(b'\x0c' + u2(cf.utf('h')) + u2(cf.utf('S')))
    marker = b'\xb2' + u2(cf.intern(b'\x09' + u2(cf.cls('a')) + u2(marker_type)))
    name = 'gf3CanPlaceSearch'
    # Preserve the journal's per-quest marker. A deferred search must still be
    # eligible when the player opens that objective after collecting the old lot.
    before = marker + bytes.fromhex('1c04609f0015')
    after = b'\x1c\xb8' + u2(cf.ref('a',name,'(I)Z')) + bytes.fromhex('0000990015')
    patch_code(cf,'aB','()V',[(371,before,after)])
    # Android cGame.zB queries s1.n for any actor of type 22 before placement.
    # The native MIDP overload scans all actors in the equivalent farm layer.
    find = b'\xb8' + u2(cf.ref('f','a','(II[Lf;I)I'))
    code = (bytes.fromhex('1a0460') + marker + bytes.fromhex('9f001303101604bd') +
            u2(cf.cls('f')) + b'\x04' + find + bytes.fromhex('9a000504ac03ac'))
    stack_map = u2(1) + u2(25) + u2(1) + b'\x01' + u2(0)
    body = pack_code(u2(4)+u2(1),code,u2(0),[(cf.utf('StackMap'),stack_map)])
    cf.methods.append((0x000a,cf.utf(name),cf.utf('(I)Z'),[(cf.utf('Code'),body)]))
    return cf.bytes()


def patch_journal(data):
    sites = {
        'ei()V':[(14,297)], 'ej()V':[(15,297)], 'ek()V':[(17,296)], 'el()V':[(18,296)],
        'f(I)Ljava/lang/String;':[(8,297)], 'q(Z)V':[(1867,297),(1875,297),(1893,297)],
        '<clinit>()V':[(11771,297)]
    }
    cf = ClassFile(data)
    for _,n,d,attrs in cf.methods:
        key = cf.string(n)+cf.string(d)
        if key not in sites:
            continue
        for j,(tag,body) in enumerate(attrs):
            if cf.string(tag) != 'Code':
                continue
            header, code, exc, extra = code_parts(body)
            updated = bytearray(code)
            for pc,value in sites.pop(key):
                if updated[pc:pc+3] != b'\x11' + value.to_bytes(2,'big'):
                    raise ValueError(f'Unsupported journal {key} at {pc}')
                updated[pc+1:pc+3] = (value+7).to_bytes(2,'big')
            attrs[j] = tag,pack_code(header,updated,exc,extra)
    if sites:
        raise ValueError('Missing journal entry points')
    return patch_retrieval_batches(cf.bytes())

# The stage logic is in GF3Watermill; the rows are projected into the
# regular diary without occupying new positions in the native save ledger.
MILL_QUESTS = (
    ("La carta del tío Hal", "Cindy: ¡Llegó una carta de Harold! Encontró los planos del molino.",
     "Abre la carta de Harold en el buzón.", 1),
    ("Materiales para el molino", "Cindy: Harold dejó unas cajas con repuestos cerca de la mansión, el buzón y el molino.",
     "Encuentra las tres cajas de materiales.", 3),
    ("Manos a la obra", "Walt: Ya tenemos las piezas. Ve al molino y empezaré a repararlo.",
     "Toca las ruinas para empezar la construcción.", 1),
    ("Que vuelva a correr el agua", "Hal: La compuerta era caprichosa. Cuando termine la obra, el agua moverá la rueda.",
     "Toca la obra para ver cuánto le falta.", 1),
    ("La primera molienda", "Hal: ¡Mi vieja rueda vuelve a girar! Te enseño a moler tus primeros trigos.",
     "Abre el molino y recoge tu primera harina.", 1),
    ("Pan para el vecino", "Humphrey: Usa la harina en la cocina. Harold se merece un buen pan recién horneado.",
     "Hornea un pan y entrégaselo a Harold en el buzón.", 1),
    ("Un frasco para Harold", "Cindy: Harold extraña el pan con miel que compartía con Hal después de moler.",
     "Lleva un frasco de miel al buzón.", 1),
    ("El cuaderno de Hal", "Hal: Humphrey cuenta contigo para el restaurante. ¡Volvamos a llenar la mesa!",
     "Habla con Hal en el molino y recoge otra tanda de harina.", 1),
    ("Harina para la mansión", "Cindy: Humphrey necesita harina para el restaurante. Harold se ofreció a llevársela.",
     "Deja dos sacos de harina en el buzón.", 2),
    ("El telar de Hal", "Hal: ¡La rueda también mueve mi telar! Con tres ovillos de lana podrás tejer dos piezas de tela.",
     "Recoge una tanda de tela refinada en el molino.", 1),
    ("Un suéter para Walt", "Cindy: Walt revisa la rueda al amanecer. Usa dos piezas de tela para hacerle un suéter.",
     "Deja un suéter en el buzón para Walt.", 1),
    ("Pies calientitos", "Cindy: ¡Harold se mojó los pies! Con una pieza de tela puedes tejerle calcetines.",
     "Deja un par de calcetines en el buzón para Harold.", 1),
)


def watermill_quest_data(catalog, localized):
    """Add our native cards at the end; never reassign an existing quest ID."""
    import struct
    from tools.world import table
    from tools.media import read_groups, write_groups
    fmt, rows=table(catalog)
    if len(rows)!=304 or any(9310<=r[1]<9310+len(MILL_QUESTS) for r in rows):
        raise ValueError('New watermill quest IDs conflict with source catalog')
    groups=read_groups(localized)
    group=2
    strings=groups[group]
    def add(s):
        value=(group<<10)+len(strings)
        if len(strings)>=1024:raise ValueError('No free watermill journal text IDs')
        strings.append(s)
        return value
    for i,(title,body,objective,quantity) in enumerate(MILL_QUESTS):
        t,b,o=add(title),add(body),add(objective)
        # This objective's deliberately unused event/actor pair never fires.
        # Counters and card transitions are supplied by GF3WatermillJournal.
        speaker=(1,1,2,4,4,3,1,4,1,4,1,1)[i]
        rows.append((304+i,9310+i,0,t,speaker,b,b,1,0,0,0,0,18,b,18,-1,-1,-1,
                     o,32000,quantity,126,0,0,0,0,0,0,0,0,0,0,0))
    header=bytearray(catalog[:9+len(rows[0])])
    struct.pack_into('<i',header,1,len(rows))
    return bytes(header)+b''.join(fmt.pack(*row) for row in rows),write_groups(groups)


def patch_watermill_diary_save(data):
    """Keep every byte offset in legacy save_gameplay, with no phantom quests."""
    cf=ClassFile(data)
    edits=[]
    for pc,field,desc,getter in (
        (267,'bE','[I','nativeRow'),(278,'cb','[I','nativeStatus'),
        (289,'bI','[I','nativeFirst'),(300,'j','[Z','nativeDone1'),
        (320,'bN','[I','nativeSecond'),(331,'k','[Z','nativeDone2'),
        (351,'bS','[I','nativeThird'),(362,'l','[Z','nativeDone3')):
        typ=cf.intern(b'\x0c'+u2(cf.utf(field))+u2(cf.utf(desc)))
        fieldref=cf.intern(b'\x09'+u2(cf.cls('a'))+u2(typ))
        read=b'\xb2'+u2(fieldref)+b'\x1c'+(b'\x2e' if desc=='[I' else b'\x33')
        call=b'\x1c\xb8'+u2(cf.ref('GF3WatermillJournal',getter,'(I)'+desc[-1]))
        edits.append((pc,read,call))
    patch_code(cf,'c','(Z)V',edits)
    return cf.bytes()


def watermill_journal_icons(jar, updated):
    """Append mill and textile frames to native atlas 10 using its existing palette."""
    from .textiles import PRODUCTS, illustration
    import struct
    from pathlib import Path
    import zlib
    from tools.hud_art import _hud_frames
    from tools.sprites import midp_pixels, rebuild_shard, shards
    class Overlay:
        def read(self,key):
            return updated[key] if key in updated else jar.read(key)
    overlay=Overlay()
    offset=10
    for name,blocks in shards(overlay,'7').items():
        if offset>=len(blocks):
            offset-=len(blocks)
            continue
        blob=blocks[offset]
        shape,frames,anim,pixels,flags=_hud_frames(blob)
        modules,parts=list(shape[0]),list(shape[1])
        count,plen,colors,images=pixels
        if len(frames)!=18 or flags!=0x1018591 or count!=1 or plen>256 or colors[:3]!=b'\xff\0\xff':
            raise ValueError('Unexpected native journal atlas')
        pal=[tuple(colors[i:i+3][::-1]) for i in range(0,len(colors),3)]
        cache={}
        root=Path(__file__).resolve().parents[2]/'assets/watermill'
        stock=('letter','crate','tools','wheel','flour','bread','honey-letter','notebook','basket')
        for icon in stock+tuple(p[0] for p in PRODUCTS):
            sz=66
            pix=(zlib.decompress((root/('journal-'+icon+'.rgba.z')).read_bytes()) if icon in stock
                 else illustration(icon,sz))
            if len(pix)!=sz*sz*4:raise ValueError('Incorrect watermill journal badge dimensions')
            indexes=[]
            for r,g,b,a in struct.iter_unpack('4B',pix):
                if a<130:
                    indexes.append(0)
                    continue
                key=(r,g,b)
                if key not in cache:
                    cache[key]=min(range(1,plen),
                        key=lambda j:2*(pal[j][0]-r)**2+3*(pal[j][1]-g)**2+(pal[j][2]-b)**2)
                indexes.append(cache[key])
            frames.append((1,len(parts),[(-33,-33,sz,sz)],struct.pack('<4h',-33,-33,sz,sz)))
            parts.append((len(modules),-33,-33,0,0,b''))
            modules.append((0,sz,sz,0,b''))
            images.append(bytes(indexes))
        prefix=bytearray(blob[:7])+struct.pack('<H',len(modules))
        for kind,w,h,_,_ in modules:
            prefix.extend(struct.pack('<BHH',kind,w,h))
        prefix.extend(struct.pack('<H',len(parts)))
        for module,x,y,_,transform,_ in parts:
            prefix.extend(struct.pack('<BhhB',module,x,y,transform))
        rects=[r for _,_,rr,_ in frames for r in rr]
        prefix.extend(struct.pack('<H',len(rects)))
        for r in rects:
            prefix.extend(struct.pack('<4h',*r))
        prefix.extend(struct.pack('<H',len(frames)))
        for length,first,rectangles,_ in frames:
            prefix.extend(struct.pack('<BHB',length,first,len(rectangles)))
        prefix.extend(b''.join(box for *_,box in frames)+anim)
        blocks[offset]=midp_pixels((count,plen,colors,images),flags,prefix)
        raw=overlay.read(name)
        header=0 if '.' in name else 4+2*struct.unpack_from('<H',raw,2)[0]
        return {name:rebuild_shard(blocks,raw[:header])}
    raise ValueError('Native journal atlas not found')
